package com.example.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import com.example.data.model.BookCategory
import com.example.data.model.BookItem
import com.example.data.model.UserProfile
import com.example.data.repository.BookshelfRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class SyncHealth {
    IDLE,
    SYNCING,
    SYNCED,
    PENDING_OFFLINE,
    ERROR
}

data class ReadingSyncUiState(
    val health: SyncHealth = SyncHealth.IDLE,
    val lastSyncedAtMillis: Long? = null,
    val lastSyncedDevice: String? = null,
    val pendingChangesCount: Int = 0,
    val activeDeviceName: String = "",
    val message: String? = null
)

class ReadingProgressSyncService(
    context: Context,
    private val repository: BookshelfRepository,
    private val userId: String,
    private val scope: CoroutineScope,
    private val queueStore: SyncQueueStore = SyncQueueStore(context.applicationContext)
) {
    private val appContext = context.applicationContext
    private val deviceLabel = resolveDeviceName()
    private val syncMutex = Mutex()

    private val _syncState = MutableStateFlow(
        ReadingSyncUiState(
            health = SyncHealth.IDLE,
            activeDeviceName = deviceLabel
        )
    )
    val syncState: StateFlow<ReadingSyncUiState> = _syncState.asStateFlow()

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    fun start() {
        scope.launch {
            val pending = queueStore.readPayload(userId)
            val (lastMillis, lastDev) = queueStore.readLastSyncedMetadata(userId)
            _syncState.update { cur ->
                cur.copy(
                    lastSyncedAtMillis = lastMillis ?: cur.lastSyncedAtMillis,
                    lastSyncedDevice = lastDev ?: cur.lastSyncedDevice,
                    pendingChangesCount = pending.totalPendingCount,
                    health = if (pending.totalPendingCount > 0) SyncHealth.PENDING_OFFLINE else cur.health
                )
            }
            if (!pending.isEmpty || lastMillis == null) {
                syncNow(reason = "startup")
            }
        }
        registerNetworkObserver()
    }

    fun stop() {
        unregisterNetworkObserver()
    }

    fun applyRemoteProfileHint(profile: UserProfile?) {
        if (profile == null) return
        val remoteSyncMillis = profile.lastSyncedAt?.toDate()?.time
        val remoteDevice = profile.lastSyncedDevice?.takeIf { it.isNotBlank() }
        _syncState.update { cur ->
            val bestMillis = listOfNotNull(cur.lastSyncedAtMillis, remoteSyncMillis).maxOrNull()
            val bestDevice = if (remoteSyncMillis != null && (cur.lastSyncedAtMillis == null || remoteSyncMillis >= cur.lastSyncedAtMillis)) {
                remoteDevice ?: cur.lastSyncedDevice
            } else {
                cur.lastSyncedDevice ?: remoteDevice
            }
            val nextHealth = if (cur.health == SyncHealth.IDLE && cur.pendingChangesCount == 0 && bestMillis != null) {
                SyncHealth.SYNCED
            } else {
                cur.health
            }
            cur.copy(
                health = nextHealth,
                lastSyncedAtMillis = bestMillis,
                lastSyncedDevice = bestDevice
            )
        }
    }

    suspend fun recordAndSyncBookProgress(
        book: BookItem,
        newPageIndex: Int,
        pagesTurnedDelta: Int
    ): Result<ReadingSyncUiState> {
        val nowMillis = System.currentTimeMillis()
        val todayKey = BookshelfRepository.todayDateKey()
        val queued = queueStore.updatePayload(userId) { payload ->
            SyncQueueStore.enqueueBookProgress(
                current = payload,
                bookId = book.id,
                totalPages = book.totalPagesInt,
                currentPage = newPageIndex,
                resolvedCategory = book.resolvedCategory,
                pagesTurnedDelta = pagesTurnedDelta,
                dateKey = todayKey,
                recordedAtMillis = nowMillis
            )
        }
        _syncState.update { it.copy(pendingChangesCount = queued.totalPendingCount) }
        return syncNow(reason = "book_progress")
    }

    suspend fun recordAndSyncReadingMinutes(minutesDelta: Int): Result<ReadingSyncUiState> {
        if (minutesDelta <= 0) return Result.success(_syncState.value)
        val todayKey = BookshelfRepository.todayDateKey()
        val queued = queueStore.updatePayload(userId) { payload ->
            SyncQueueStore.enqueueReadingMinutes(
                current = payload,
                minutesDelta = minutesDelta,
                dateKey = todayKey
            )
        }
        _syncState.update { it.copy(pendingChangesCount = queued.totalPendingCount) }
        return syncNow(reason = "reading_minutes")
    }

    suspend fun syncNow(reason: String = "manual"): Result<ReadingSyncUiState> {
        if (userId.isBlank()) {
            return Result.failure(IllegalStateException("Missing reader profile."))
        }

        return syncMutex.withLock {
            val initialPending = queueStore.readPayload(userId)
            _syncState.update {
                it.copy(
                    health = SyncHealth.SYNCING,
                    pendingChangesCount = initialPending.totalPendingCount,
                    message = null
                )
            }

            try {
                // 1. Flush queued per-book progress updates atomically (with LWW timestamp check for delayed offline updates)
                val nowMillis = System.currentTimeMillis()
                for (bookUpdate in initialPending.bookUpdates.values) {
                    val isDelayedOffline = (nowMillis - bookUpdate.recordedAtMillis) > DELAYED_OFFLINE_THRESHOLD_MS
                    val parsedCategory = BookCategory.fromRaw(bookUpdate.resolvedCategoryName) ?: BookCategory.READING
                    val bookRes = repository.syncBookProgressTransaction(
                        userId = userId,
                        bookId = bookUpdate.bookId,
                        totalPagesFallback = bookUpdate.totalPages,
                        newPageIndex = bookUpdate.currentPage,
                        fallbackCategory = parsedCategory,
                        recordedAtMillis = bookUpdate.recordedAtMillis,
                        respectNewerRemoteTimestamp = isDelayedOffline
                    )
                    if (bookRes.isSuccess) {
                        queueStore.updatePayload(userId) { latest ->
                            SyncQueueStore.markBookSynced(latest, bookUpdate.bookId, bookUpdate.recordedAtMillis)
                        }
                    } else {
                        throw bookRes.exceptionOrNull() ?: IllegalStateException("Book sync failed")
                    }
                }

                // 2. Flush queued daily reading deltas (pages + minutes) atomically via transactions
                for (dailyDelta in initialPending.dailyDeltas.values) {
                    val deltaRes = repository.syncDailyReadingLogTransaction(
                        userId = userId,
                        dateKey = dailyDelta.dateKey,
                        pagesDelta = dailyDelta.pagesDelta,
                        minutesDelta = dailyDelta.minutesDelta
                    )
                    if (deltaRes.isSuccess) {
                        queueStore.updatePayload(userId) { latest ->
                            SyncQueueStore.markDailyDeltaSynced(
                                current = latest,
                                dateKey = dailyDelta.dateKey,
                                syncedPagesDelta = dailyDelta.pagesDelta,
                                syncedMinutesDelta = dailyDelta.minutesDelta
                            )
                        }
                    } else {
                        throw deltaRes.exceptionOrNull() ?: IllegalStateException("Reading log sync failed")
                    }
                }

                // 3. Reconcile authoritative streak & metrics across all logs and devices
                val reconcileRes = repository.reconcileAndSyncUserMetrics(
                    userId = userId,
                    deviceName = deviceLabel
                )
                if (reconcileRes.isFailure) {
                    throw reconcileRes.exceptionOrNull() ?: IllegalStateException("Streak sync failed")
                }

                val remaining = queueStore.updatePayload(userId) { latest ->
                    latest.copy(needsStreakSync = false)
                }
                val syncedAt = System.currentTimeMillis()
                queueStore.recordLastSyncedMetadata(
                    userId = userId,
                    syncedAtMillis = syncedAt,
                    deviceName = deviceLabel
                )

                val syncedState = _syncState.value.copy(
                    health = if (remaining.totalPendingCount > 0) SyncHealth.PENDING_OFFLINE else SyncHealth.SYNCED,
                    lastSyncedAtMillis = syncedAt,
                    lastSyncedDevice = deviceLabel,
                    pendingChangesCount = remaining.totalPendingCount,
                    message = if (reason == "manual") "Synced across devices" else null
                )
                _syncState.value = syncedState
                Result.success(syncedState)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val latestPending = queueStore.readPayload(userId)
                val nextHealth = if (latestPending.totalPendingCount > 0 && !isNetworkConnected()) {
                    SyncHealth.PENDING_OFFLINE
                } else {
                    SyncHealth.ERROR
                }
                val errState = _syncState.value.copy(
                    health = nextHealth,
                    pendingChangesCount = latestPending.totalPendingCount,
                    message = e.localizedMessage ?: "Cloud sync paused"
                )
                _syncState.value = errState
                Result.failure(e)
            }
        }
    }

    private fun registerNetworkObserver() {
        val cm = runCatching {
            appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        }.getOrNull() ?: return

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scope.launch {
                    val pending = queueStore.readPayload(userId)
                    if (!pending.isEmpty || _syncState.value.health == SyncHealth.ERROR) {
                        syncNow(reason = "network_restored")
                    }
                }
            }
        }
        networkCallback = callback
        runCatching { cm.registerDefaultNetworkCallback(callback) }
    }

    private fun unregisterNetworkObserver() {
        val cb = networkCallback ?: return
        networkCallback = null
        val cm = runCatching {
            appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        }.getOrNull() ?: return
        runCatching { cm.unregisterNetworkCallback(cb) }
    }

    private fun isNetworkConnected(): Boolean {
        val cm = runCatching {
            appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        }.getOrNull() ?: return true
        return runCatching {
            val active = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(active) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)
    }

    companion object {
        private const val DELAYED_OFFLINE_THRESHOLD_MS = 8_000L

        fun resolveDeviceName(): String {
            val manufacturer = Build.MANUFACTURER.orEmpty().trim()
            val model = Build.MODEL.orEmpty().trim()
            val raw = when {
                model.isBlank() && manufacturer.isBlank() -> "Android Device"
                model.startsWith(manufacturer, ignoreCase = true) -> model
                manufacturer.isBlank() -> model
                else -> "$manufacturer $model"
            }
            return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                .take(80)
                .ifBlank { "Android Device" }
        }
    }
}
