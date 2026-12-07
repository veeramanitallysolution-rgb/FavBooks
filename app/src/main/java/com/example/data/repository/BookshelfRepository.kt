package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.BookEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.FavBooksDatabase
import com.example.data.local.ReadingLogEntity
import com.example.data.local.defaultUserProfileEntity
import com.example.data.model.AppThemeMode
import com.example.data.model.BookCategory
import com.example.data.model.BookItem
import com.example.data.model.BookmarkItem
import com.example.data.model.ReaderThemeMode
import com.example.data.model.ReaderViewMode
import com.example.data.model.ReadingLogItem
import com.example.data.model.ReadingStreakSummary
import com.example.data.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class BookshelfRepository(
    private val db: FavBooksDatabase
) {
    constructor(context: Context) : this(FavBooksDatabase.getInstance(context))

    private val profileDao = db.userProfileDao()
    private val bookDao = db.bookDao()
    private val bookmarkDao = db.bookmarkDao()
    private val logDao = db.readingLogDao()

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        profileDao.observeProfile(userId).map { it?.toDomain() }

    fun observeBooks(userId: String): Flow<List<BookItem>> =
        bookDao.observeBooks(userId).map { list -> list.map { it.toDomain() } }

    fun observeBookmarks(userId: String): Flow<List<BookmarkItem>> =
        bookmarkDao.observeBookmarks(userId).map { list -> list.map { it.toDomain() } }

    fun observeReadingLogs(userId: String): Flow<List<ReadingLogItem>> =
        logDao.observeLogs(userId).map { list -> list.map { it.toDomain() } }

    suspend fun ensureUserProfile(
        userId: String,
        defaultLanguageTag: String = "en"
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val existing = profileDao.getProfile(userId)
            if (existing == null) {
                profileDao.upsert(
                    defaultUserProfileEntity(
                        userId = userId,
                        defaultLanguageTag = defaultLanguageTag,
                        nowMillis = now
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProfileName(userId: String, displayName: String): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val cleanName = displayName.trim().take(80).ifBlank { "Reader" }
            if (profileDao.getProfile(userId) == null) {
                profileDao.upsert(defaultUserProfileEntity(userId, "en", now))
                profileDao.updateDisplayName(userId, cleanName, now)
            } else {
                profileDao.updateDisplayName(userId, cleanName, now)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addBook(
        userId: String,
        bookId: String,
        title: String,
        author: String,
        pageCount: Int,
        coverColorHex: String,
        fileName: String,
        fileSizeBytes: Long,
        category: BookCategory = BookCategory.READING
    ): Result<Unit> {
        return try {
            require(bookId.isNotBlank()) { "Book ID required." }
            val now = System.currentTimeMillis()
            val safePages = pageCount.coerceIn(1, 20000).toLong()
            val isFinished = category == BookCategory.FINISHED
            bookDao.upsert(
                BookEntity(
                    id = bookId,
                    userId = userId,
                    title = title.trim().take(200).ifBlank { "Untitled Book" },
                    author = author.trim().take(120).ifBlank { "Unknown Author" },
                    pageCount = safePages,
                    currentPage = 0L,
                    coverColorHex = coverColorHex.take(16).ifBlank { "#1D2D44" },
                    fileName = fileName.trim().take(255).ifBlank { "book.pdf" },
                    fileSizeBytes = fileSizeBytes.coerceIn(0L, 2_000_000_000L),
                    favorite = false,
                    completed = isFinished,
                    archived = false,
                    category = category.name,
                    summary = null,
                    summaryLanguage = null,
                    lastReadAtMillis = now,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveBookSummary(
        userId: String,
        bookId: String,
        summary: String,
        summaryLanguage: String
    ): Result<Unit> {
        return try {
            bookDao.updateSummary(
                userId = userId,
                bookId = bookId,
                summary = summary.trim().take(4000),
                summaryLanguage = summaryLanguage.trim().take(24).ifBlank { "en" },
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncBookProgressTransaction(
        userId: String,
        bookId: String,
        totalPagesFallback: Int,
        newPageIndex: Int,
        fallbackCategory: BookCategory,
        recordedAtMillis: Long,
        respectNewerRemoteTimestamp: Boolean
    ): Result<Unit> {
        return try {
            require(bookId.isNotBlank()) { "Book ID required." }
            db.withTransaction {
                val existing = bookDao.getBook(userId, bookId) ?: return@withTransaction
                val remoteLastReadMillis = existing.lastReadAtMillis ?: 0L
                if (respectNewerRemoteTimestamp &&
                    recordedAtMillis > 0L &&
                    remoteLastReadMillis > recordedAtMillis
                ) {
                    return@withTransaction
                }

                val safePageCount = existing.pageCount.toInt().coerceIn(1, 20000)
                val maxPageIdx = (safePageCount - 1).coerceAtLeast(0)
                val safePage = newPageIndex.coerceIn(0, maxPageIdx)
                val existingCategory = BookCategory.fromRaw(existing.category)
                    ?: if (existing.completed) BookCategory.FINISHED else fallbackCategory
                val isCompleted = safePage >= maxPageIdx
                val nextCategory = when {
                    isCompleted -> BookCategory.FINISHED
                    existingCategory == BookCategory.WISHLIST && safePage > 0 -> BookCategory.READING
                    else -> existingCategory
                }

                bookDao.updateProgress(
                    userId = userId,
                    bookId = bookId,
                    currentPage = safePage.toLong(),
                    completed = isCompleted,
                    category = nextCategory.name,
                    nowMillis = System.currentTimeMillis()
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncDailyReadingLogTransaction(
        userId: String,
        dateKey: String,
        pagesDelta: Int,
        minutesDelta: Int
    ): Result<Long> {
        return try {
            require(dateKey.matches(Regex("^[0-9\\-]{8,16}$"))) { "Invalid dateKey format." }
            val addedPages = pagesDelta.coerceIn(0, 10000).toLong()
            val addedMinutes = minutesDelta.coerceIn(0, 1440).toLong()
            if (addedPages == 0L && addedMinutes == 0L) {
                return Result.success(0L)
            }

            val newMinutesToday = db.withTransaction {
                val now = System.currentTimeMillis()
                val existing = logDao.getLog(userId, dateKey)
                val resultMinutes = if (existing != null) {
                    val nextPages = (existing.pagesRead + addedPages).coerceIn(0L, 10000L)
                    val nextMinutes = (existing.minutesRead + addedMinutes).coerceIn(0L, 1440L)
                    logDao.upsert(
                        existing.copy(
                            pagesRead = nextPages,
                            minutesRead = nextMinutes,
                            updatedAtMillis = now
                        )
                    )
                    nextMinutes
                } else {
                    logDao.upsert(
                        ReadingLogEntity(
                            userId = userId,
                            dateKey = dateKey,
                            pagesRead = addedPages,
                            minutesRead = addedMinutes,
                            createdAtMillis = now,
                            updatedAtMillis = now
                        )
                    )
                    addedMinutes
                }

                if (addedPages > 0L) {
                    if (profileDao.getProfile(userId) == null) {
                        profileDao.upsert(defaultUserProfileEntity(userId, "en", now))
                    }
                    profileDao.incrementTotalPagesRead(userId, addedPages, now)
                }
                resultMinutes
            }

            Result.success(newMinutesToday)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reconcileAndSyncUserMetrics(
        userId: String,
        deviceName: String
    ): Result<ReadingStreakSummary> {
        return try {
            val now = System.currentTimeMillis()
            val profile = profileDao.getProfile(userId)
            val logs = logDao.getAllLogs(userId).map { it.toDomain() }

            val goalMinutes = (profile?.dailyGoalMinutes?.toInt() ?: 30).coerceIn(1, 600)
            val storedBest = (profile?.bestStreakDays?.toInt() ?: 0).coerceAtLeast(
                profile?.streakDays?.toInt() ?: 0
            )
            val summary = ReadingStreakSummary.calculate(
                logs = logs,
                targetMinutes = goalMinutes,
                storedBestStreak = storedBest
            )

            if (profile != null) {
                val safeDevice = deviceName.trim().take(80).ifBlank { "Android Device" }
                profileDao.updateStreakMetrics(
                    userId = userId,
                    streakDays = summary.currentStreakDays.toLong().coerceIn(0L, 50000L),
                    bestStreakDays = summary.bestStreakDays.toLong().coerceIn(0L, 50000L),
                    lastReadDate = summary.lastGoalHitDateKey?.take(16),
                    deviceName = safeDevice,
                    syncedAtMillis = now
                )
            }

            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateDailyGoalMinutes(
        userId: String,
        dailyGoalMinutes: Int
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val safe = dailyGoalMinutes.coerceIn(1, 600).toLong()
            if (profileDao.getProfile(userId) == null) {
                profileDao.upsert(defaultUserProfileEntity(userId, "en", now))
            }
            profileDao.updateDailyGoalMinutes(userId, safe, now)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(userId: String, bookId: String, favorite: Boolean): Result<Unit> {
        return try {
            bookDao.updateFavorite(userId, bookId, favorite, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleArchive(userId: String, bookId: String, archived: Boolean): Result<Unit> {
        return try {
            bookDao.updateArchived(userId, bookId, archived, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateBookCategory(
        userId: String,
        bookId: String,
        category: BookCategory
    ): Result<Unit> {
        return try {
            bookDao.updateCategory(
                userId = userId,
                bookId = bookId,
                category = category.name,
                completed = category == BookCategory.FINISHED,
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateBookDetails(
        userId: String,
        bookId: String,
        title: String,
        author: String
    ): Result<Unit> {
        return try {
            bookDao.updateDetails(
                userId = userId,
                bookId = bookId,
                title = title.trim().take(200).ifBlank { "Untitled Book" },
                author = author.trim().take(120).ifBlank { "Unknown Author" },
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateBookFileMetadata(
        userId: String,
        bookId: String,
        pageCount: Int,
        fileName: String,
        fileSizeBytes: Long
    ): Result<Unit> {
        return try {
            bookDao.updateFileMetadata(
                userId = userId,
                bookId = bookId,
                pageCount = pageCount.coerceIn(1, 20000).toLong(),
                fileName = fileName.trim().take(255).ifBlank { "book.pdf" },
                fileSizeBytes = fileSizeBytes.coerceIn(0L, 2_000_000_000L),
                updatedAt = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteBook(userId: String, bookId: String): Result<Unit> {
        return try {
            db.withTransaction {
                bookmarkDao.deleteBookmarksForBook(userId, bookId)
                bookDao.deleteBook(userId, bookId)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addBookmark(
        userId: String,
        bookId: String,
        bookTitle: String,
        pageIndex: Int,
        note: String?
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val cleanNote = note?.trim()?.take(300)?.takeIf { it.isNotEmpty() }
            val bookmarkId = "bm_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            bookmarkDao.upsert(
                BookmarkEntity(
                    id = bookmarkId,
                    userId = userId,
                    bookId = bookId,
                    bookTitle = bookTitle.trim().take(200).ifBlank { "Untitled Book" },
                    pageIndex = pageIndex.coerceIn(0, 19999).toLong(),
                    note = cleanNote,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteBookmark(userId: String, bookmarkId: String): Result<Unit> {
        return try {
            bookmarkDao.deleteBookmark(userId, bookmarkId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        userId: String,
        dailyGoalPages: Int,
        dailyGoalMinutes: Int,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        appTheme: AppThemeMode,
        readerTheme: ReaderThemeMode,
        preferredLanguageTag: String,
        readerViewMode: ReaderViewMode
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            if (profileDao.getProfile(userId) == null) {
                profileDao.upsert(defaultUserProfileEntity(userId, preferredLanguageTag, now))
            }
            profileDao.updatePreferences(
                userId = userId,
                dailyGoalPages = dailyGoalPages.coerceIn(1, 500).toLong(),
                dailyGoalMinutes = dailyGoalMinutes.coerceIn(1, 600).toLong(),
                reminderEnabled = reminderEnabled,
                reminderHour = reminderHour.coerceIn(0, 23).toLong(),
                reminderMinute = reminderMinute.coerceIn(0, 59).toLong(),
                appTheme = appTheme.name,
                readerTheme = readerTheme.name,
                preferredLanguageTag = preferredLanguageTag.trim().take(24).ifBlank { "en" },
                readerViewMode = readerViewMode.name,
                updatedAt = now
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        const val LOCAL_USER_ID = "local_reader"

        fun todayDateKey(calendar: Calendar = Calendar.getInstance()): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return fmt.format(calendar.time)
        }

        fun computeUpdatedStreak(
            previousDateKey: String?,
            previousStreak: Long,
            todayKey: String,
            now: Calendar = Calendar.getInstance()
        ): Long {
            if (previousDateKey == todayKey) {
                return previousStreak.coerceAtLeast(1L)
            }
            val yesterdayCal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
            val yesterdayKey = todayDateKey(yesterdayCal)
            return if (previousDateKey == yesterdayKey) {
                (previousStreak + 1L).coerceAtLeast(1L)
            } else {
                1L
            }
        }
    }
}
