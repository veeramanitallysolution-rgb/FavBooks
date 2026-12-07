package com.example.data.sync

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BookCategory
import kotlinx.coroutines.flow.first

private val Context.syncQueueDataStore by preferencesDataStore(name = "favbooks_sync_queue")

data class PendingBookProgress(
    val bookId: String,
    val totalPages: Int,
    val currentPage: Int,
    val resolvedCategoryName: String,
    val recordedAtMillis: Long
)

data class PendingDailyDelta(
    val dateKey: String,
    val pagesDelta: Int = 0,
    val minutesDelta: Int = 0
)

data class PendingSyncPayload(
    val bookUpdates: Map<String, PendingBookProgress> = emptyMap(),
    val dailyDeltas: Map<String, PendingDailyDelta> = emptyMap(),
    val needsStreakSync: Boolean = false
) {
    val totalPendingCount: Int
        get() = bookUpdates.size + dailyDeltas.size + if (needsStreakSync) 1 else 0

    val isEmpty: Boolean
        get() = bookUpdates.isEmpty() && dailyDeltas.isEmpty() && !needsStreakSync
}

class SyncQueueStore(private val context: Context) {

    private fun pendingKey(userId: String) = stringPreferencesKey("pending_sync_json_$userId")
    private fun lastSyncedAtKey(userId: String) = longPreferencesKey("last_synced_at_$userId")
    private fun lastSyncedDeviceKey(userId: String) = stringPreferencesKey("last_synced_device_$userId")

    suspend fun readPayload(userId: String): PendingSyncPayload {
        if (userId.isBlank()) return PendingSyncPayload()
        return runCatching {
            val prefs = context.syncQueueDataStore.data.first()
            decodePayload(prefs[pendingKey(userId)])
        }.getOrDefault(PendingSyncPayload())
    }

    suspend fun updatePayload(
        userId: String,
        transform: (PendingSyncPayload) -> PendingSyncPayload
    ): PendingSyncPayload {
        if (userId.isBlank()) return PendingSyncPayload()
        var updated = PendingSyncPayload()
        context.syncQueueDataStore.edit { prefs ->
            val current = decodePayload(prefs[pendingKey(userId)])
            updated = transform(current)
            if (updated.isEmpty) {
                prefs.remove(pendingKey(userId))
            } else {
                prefs[pendingKey(userId)] = encodePayload(updated)
            }
        }
        return updated
    }

    suspend fun recordLastSyncedMetadata(
        userId: String,
        syncedAtMillis: Long,
        deviceName: String
    ) {
        if (userId.isBlank()) return
        runCatching {
            context.syncQueueDataStore.edit { prefs ->
                prefs[lastSyncedAtKey(userId)] = syncedAtMillis
                if (deviceName.isNotBlank()) {
                    prefs[lastSyncedDeviceKey(userId)] = deviceName.take(80)
                }
            }
        }
    }

    suspend fun readLastSyncedMetadata(userId: String): Pair<Long?, String?> {
        if (userId.isBlank()) return null to null
        return runCatching {
            val prefs = context.syncQueueDataStore.data.first()
            prefs[lastSyncedAtKey(userId)] to prefs[lastSyncedDeviceKey(userId)]
        }.getOrDefault(null to null)
    }

    companion object {
        fun enqueueBookProgress(
            current: PendingSyncPayload,
            bookId: String,
            totalPages: Int,
            currentPage: Int,
            resolvedCategory: BookCategory,
            pagesTurnedDelta: Int,
            dateKey: String,
            recordedAtMillis: Long
        ): PendingSyncPayload {
            if (bookId.isBlank()) return current
            val nextBooks = current.bookUpdates.toMutableMap()
            val existingBook = nextBooks[bookId]
            val mergedTime = maxOf(existingBook?.recordedAtMillis ?: 0L, recordedAtMillis)
            val safePages = totalPages.coerceAtLeast(1)
            val clampedPage = currentPage.coerceIn(0, safePages - 1)
            nextBooks[bookId] = PendingBookProgress(
                bookId = bookId,
                totalPages = safePages,
                currentPage = clampedPage,
                resolvedCategoryName = resolvedCategory.name,
                recordedAtMillis = mergedTime
            )

            val nextDaily = current.dailyDeltas.toMutableMap()
            if (pagesTurnedDelta > 0 && dateKey.isNotBlank()) {
                val prev = nextDaily[dateKey] ?: PendingDailyDelta(dateKey = dateKey)
                nextDaily[dateKey] = prev.copy(
                    pagesDelta = (prev.pagesDelta + pagesTurnedDelta).coerceIn(0, 10000)
                )
            }

            return current.copy(
                bookUpdates = nextBooks,
                dailyDeltas = nextDaily,
                needsStreakSync = true
            )
        }

        fun enqueueReadingMinutes(
            current: PendingSyncPayload,
            minutesDelta: Int,
            dateKey: String
        ): PendingSyncPayload {
            if (minutesDelta <= 0 || dateKey.isBlank()) return current
            val nextDaily = current.dailyDeltas.toMutableMap()
            val prev = nextDaily[dateKey] ?: PendingDailyDelta(dateKey = dateKey)
            nextDaily[dateKey] = prev.copy(
                minutesDelta = (prev.minutesDelta + minutesDelta).coerceIn(0, 1440)
            )
            return current.copy(
                dailyDeltas = nextDaily,
                needsStreakSync = true
            )
        }

        fun markBookSynced(current: PendingSyncPayload, bookId: String, syncedRecordedAtMillis: Long): PendingSyncPayload {
            val existing = current.bookUpdates[bookId] ?: return current
            if (existing.recordedAtMillis > syncedRecordedAtMillis) {
                return current
            }
            val nextBooks = current.bookUpdates.toMutableMap()
            nextBooks.remove(bookId)
            return current.copy(bookUpdates = nextBooks)
        }

        fun markDailyDeltaSynced(
            current: PendingSyncPayload,
            dateKey: String,
            syncedPagesDelta: Int,
            syncedMinutesDelta: Int
        ): PendingSyncPayload {
            val existing = current.dailyDeltas[dateKey] ?: return current
            val remainingPages = (existing.pagesDelta - syncedPagesDelta).coerceAtLeast(0)
            val remainingMinutes = (existing.minutesDelta - syncedMinutesDelta).coerceAtLeast(0)
            val nextDaily = current.dailyDeltas.toMutableMap()
            if (remainingPages == 0 && remainingMinutes == 0) {
                nextDaily.remove(dateKey)
            } else {
                nextDaily[dateKey] = existing.copy(
                    pagesDelta = remainingPages,
                    minutesDelta = remainingMinutes
                )
            }
            return current.copy(dailyDeltas = nextDaily)
        }

        fun encodePayload(payload: PendingSyncPayload): String {
            val sb = StringBuilder()
            sb.append("S|").append(if (payload.needsStreakSync) "1" else "0").append('\n')
            payload.bookUpdates.values.forEach { item ->
                sb.append("B|")
                    .append(escapeField(item.bookId)).append('|')
                    .append(item.totalPages).append('|')
                    .append(item.currentPage).append('|')
                    .append(escapeField(item.resolvedCategoryName)).append('|')
                    .append(item.recordedAtMillis)
                    .append('\n')
            }
            payload.dailyDeltas.values.forEach { delta ->
                sb.append("D|")
                    .append(escapeField(delta.dateKey)).append('|')
                    .append(delta.pagesDelta).append('|')
                    .append(delta.minutesDelta)
                    .append('\n')
            }
            return sb.toString()
        }

        fun decodePayload(raw: String?): PendingSyncPayload {
            if (raw.isNullOrBlank()) return PendingSyncPayload()
            return runCatching {
                var needsStreak = false
                val booksMap = mutableMapOf<String, PendingBookProgress>()
                val dailyMap = mutableMapOf<String, PendingDailyDelta>()

                for (line in raw.lineSequence()) {
                    if (line.isBlank()) continue
                    val parts = line.split('|')
                    when (parts.firstOrNull()) {
                        "S" -> if (parts.size >= 2) {
                            needsStreak = parts[1] == "1"
                        }
                        "B" -> if (parts.size >= 6) {
                            val bookId = unescapeField(parts[1]).takeIf { it.isNotBlank() } ?: continue
                            val totalPages = (parts[2].toIntOrNull() ?: 1).coerceAtLeast(1)
                            val currentPage = (parts[3].toIntOrNull() ?: 0).coerceIn(0, totalPages - 1)
                            val categoryName = unescapeField(parts[4]).ifBlank { BookCategory.READING.name }
                            val recordedAt = parts[5].toLongOrNull() ?: 0L
                            booksMap[bookId] = PendingBookProgress(
                                bookId = bookId,
                                totalPages = totalPages,
                                currentPage = currentPage,
                                resolvedCategoryName = categoryName,
                                recordedAtMillis = recordedAt
                            )
                        }
                        "D" -> if (parts.size >= 4) {
                            val dateKey = unescapeField(parts[1]).takeIf { it.isNotBlank() } ?: continue
                            val pagesDelta = (parts[2].toIntOrNull() ?: 0).coerceAtLeast(0)
                            val minutesDelta = (parts[3].toIntOrNull() ?: 0).coerceAtLeast(0)
                            if (pagesDelta > 0 || minutesDelta > 0) {
                                dailyMap[dateKey] = PendingDailyDelta(
                                    dateKey = dateKey,
                                    pagesDelta = pagesDelta,
                                    minutesDelta = minutesDelta
                                )
                            }
                        }
                    }
                }

                PendingSyncPayload(
                    bookUpdates = booksMap,
                    dailyDeltas = dailyMap,
                    needsStreakSync = needsStreak
                )
            }.getOrDefault(PendingSyncPayload())
        }

        private fun escapeField(value: String): String =
            value.replace("%", "%25")
                .replace("|", "%7C")
                .replace("\n", "%0A")
                .replace("\r", "%0D")

        private fun unescapeField(value: String): String =
            value.replace("%0D", "\r")
                .replace("%0A", "\n")
                .replace("%7C", "|")
                .replace("%25", "%")
    }
}
