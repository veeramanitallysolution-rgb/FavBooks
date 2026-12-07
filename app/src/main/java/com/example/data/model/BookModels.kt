package com.example.data.model

import androidx.annotation.Keep
import java.util.Date

@Keep
data class AppTimestamp(
    val seconds: Long = 0L,
    val nanoseconds: Int = 0
) {
    fun toDate(): Date = Date(seconds * 1000L + nanoseconds / 1_000_000L)

    companion object {
        fun now(): AppTimestamp {
            val millis = System.currentTimeMillis()
            val secs = millis / 1000L
            val nanos = ((millis % 1000L) * 1_000_000L).toInt()
            return AppTimestamp(seconds = secs, nanoseconds = nanos)
        }

        fun fromMillis(millis: Long?): AppTimestamp? {
            if (millis == null || millis <= 0L) return null
            val secs = millis / 1000L
            val nanos = ((millis % 1000L) * 1_000_000L).toInt()
            return AppTimestamp(seconds = secs, nanoseconds = nanos)
        }
    }
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class ReaderThemeMode(val label: String) {
    LIGHT("Paper"),
    SEPIA("Sepia"),
    DARK("Night");

    companion object {
        fun fromRaw(raw: String?): ReaderThemeMode =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class ReaderViewMode(val label: String) {
    PAGE_SCROLL("Page Scroll"),
    BOOK_FLIP("3D Flip");

    companion object {
        fun fromRaw(raw: String?): ReaderViewMode =
            entries.firstOrNull { it.name == raw } ?: PAGE_SCROLL
    }
}

enum class AppFontStyle(val label: String, val subtitle: String) {
    DEFAULT("Default", "Normal system font"),
    CALIBRI("Calibri", "Calibri Sans"),
    MINIMAL("Minimal", "Poppins"),
    GEOMETRIC("Geometric", "Space Grotesk & Outfit"),
    LITERARY("Literary", "Merriweather & Outfit"),
    EDITORIAL("Editorial", "Playfair & Sans"),
    MODERN("Modern", "Inter"),
    CLASSIC("Classic", "Lora Serif"),
    MONO("Typewriter", "JetBrains Mono");

    companion object {
        fun fromRaw(raw: String?): AppFontStyle =
            entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}

enum class BookCategory(val label: String) {
    READING("Reading"),
    FINISHED("Finished"),
    WISHLIST("Wishlist");

    companion object {
        fun fromRaw(raw: String?): BookCategory? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class BookshelfFilter(val label: String) {
    ALL("All"),
    READING("Reading"),
    COMPLETED("Finished"),
    WISHLIST("Wishlist"),
    FAVORITES("Favorites"),
    UNREAD("Unread"),
    ARCHIVED("Archived")
}

enum class BookshelfSort(val label: String) {
    RECENT("Recent"),
    TITLE("Alphabetical"),
    PROGRESS("Progress")
}

@Keep
data class UserProfile(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "Reader",
    val dailyGoalPages: Long = 20L,
    val dailyGoalMinutes: Long = 30L,
    val totalPagesRead: Long = 0L,
    val streakDays: Long = 0L,
    val bestStreakDays: Long = 0L,
    val lastReadDate: String? = null,
    val lastSyncedDevice: String? = null,
    val lastSyncedAt: AppTimestamp? = null,
    val reminderEnabled: Boolean = false,
    val reminderHour: Long = 20L,
    val reminderMinute: Long = 0L,
    val appTheme: String = AppThemeMode.SYSTEM.name,
    val readerTheme: String = ReaderThemeMode.LIGHT.name,
    val preferredLanguageTag: String = "en",
    val readerViewMode: String = ReaderViewMode.PAGE_SCROLL.name,
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
) {
    val parsedAppTheme: AppThemeMode get() = AppThemeMode.fromRaw(appTheme)
    val parsedReaderTheme: ReaderThemeMode get() = ReaderThemeMode.fromRaw(readerTheme)
    val parsedReaderViewMode: ReaderViewMode get() = ReaderViewMode.fromRaw(readerViewMode)
}

@Keep
data class BookItem(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val author: String = "Unknown Author",
    val pageCount: Long = 1L,
    val currentPage: Long = 0L,
    val coverColorHex: String = "#1D2D44",
    val fileName: String = "book.pdf",
    val fileSizeBytes: Long = 0L,
    val favorite: Boolean = false,
    val completed: Boolean = false,
    val archived: Boolean = false,
    val category: String? = null,
    val summary: String? = null,
    val summaryLanguage: String? = null,
    val lastReadAt: AppTimestamp? = null,
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
) {
    val resolvedCategory: BookCategory
        get() = BookCategory.fromRaw(category) ?: when {
            completed -> BookCategory.FINISHED
            else -> BookCategory.READING
        }

    val totalPagesInt: Int get() = pageCount.toInt().coerceAtLeast(1)
    val currentPageInt: Int get() = currentPage.toInt().coerceIn(0, (totalPagesInt - 1).coerceAtLeast(0))

    val progressFraction: Float
        get() = when {
            completed -> 1f
            totalPagesInt <= 1 -> if (currentPageInt > 0) 1f else 0f
            else -> ((currentPageInt + 1).toFloat() / totalPagesInt.toFloat()).coerceIn(0f, 1f)
        }

    val progressPercent: Int
        get() = if (currentPageInt == 0 && !completed && lastReadAt == null) 0
        else (progressFraction * 100).toInt().coerceIn(0, 100)
}

@Keep
data class BookmarkItem(
    val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val pageIndex: Long = 0L,
    val note: String? = null,
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
) {
    val pageNumberDisplay: Int get() = pageIndex.toInt().coerceAtLeast(0) + 1
}

@Keep
data class ReadingLogItem(
    val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val pagesRead: Long = 0L,
    val minutesRead: Long = 0L,
    val createdAt: AppTimestamp? = null,
    val updatedAt: AppTimestamp? = null
)

data class DailyGoalProgress(
    val targetMinutes: Int,
    val completedMinutes: Int,
    val remainingMinutes: Int,
    val progressFraction: Float,
    val percentComplete: Int,
    val isGoalReached: Boolean
) {
    companion object {
        fun calculate(completedMinutes: Int, targetMinutes: Int): DailyGoalProgress {
            val safeTarget = targetMinutes.coerceIn(1, 600)
            val safeCompleted = completedMinutes.coerceAtLeast(0)
            val fraction = (safeCompleted.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
            return DailyGoalProgress(
                targetMinutes = safeTarget,
                completedMinutes = safeCompleted,
                remainingMinutes = (safeTarget - safeCompleted).coerceAtLeast(0),
                progressFraction = fraction,
                percentComplete = ((safeCompleted.toFloat() / safeTarget.toFloat()) * 100f)
                    .toInt()
                    .coerceIn(0, 999),
                isGoalReached = safeCompleted >= safeTarget
            )
        }
    }
}

data class StreakDayStatus(
    val dateKey: String,
    val dayLabel: String,
    val minutesRead: Int,
    val hitGoal: Boolean,
    val isToday: Boolean
)

data class ReadingStreakSummary(
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val hitToday: Boolean = false,
    val lastGoalHitDateKey: String? = null,
    val last7Days: List<StreakDayStatus> = emptyList()
) {
    companion object {
        fun calculate(
            logs: List<ReadingLogItem>,
            targetMinutes: Int,
            storedBestStreak: Int = 0,
            now: java.util.Calendar = java.util.Calendar.getInstance()
        ): ReadingStreakSummary {
            val safeTarget = targetMinutes.coerceIn(1, 600)
            val dateFmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val dayFmt = java.text.SimpleDateFormat("EEE", java.util.Locale.US)
            val logMap = logs.associateBy { it.dateKey }
            val goalHitDates = logs
                .filter { it.minutesRead >= safeTarget }
                .map { it.dateKey }
                .toSet()

            val todayCal = (now.clone() as java.util.Calendar)
            val todayKey = dateFmt.format(todayCal.time)
            val hitToday = todayKey in goalHitDates

            val cursor = (todayCal.clone() as java.util.Calendar)
            if (!hitToday) {
                cursor.add(java.util.Calendar.DAY_OF_YEAR, -1)
            }

            var currentStreak = 0
            while (currentStreak < 3650) {
                val key = dateFmt.format(cursor.time)
                if (key in goalHitDates) {
                    currentStreak += 1
                    cursor.add(java.util.Calendar.DAY_OF_YEAR, -1)
                } else {
                    break
                }
            }

            var bestStreak = maxOf(currentStreak, storedBestStreak.coerceAtLeast(0))
            if (goalHitDates.isNotEmpty()) {
                val sortedDates = goalHitDates.sorted()
                var run = 0
                var expectedNextKey: String? = null
                for (dateKey in sortedDates) {
                    run = if (dateKey == expectedNextKey) run + 1 else 1
                    if (run > bestStreak) bestStreak = run
                    val parsed = runCatching { dateFmt.parse(dateKey) }.getOrNull()
                    expectedNextKey = if (parsed != null) {
                        val nextCal = java.util.Calendar.getInstance().apply {
                            time = parsed
                            add(java.util.Calendar.DAY_OF_YEAR, 1)
                        }
                        dateFmt.format(nextCal.time)
                    } else {
                        null
                    }
                }
            }

            val lastGoalHitDateKey = goalHitDates.maxOrNull()

            val last7 = (-6..0).map { offset ->
                val dayCal = (todayCal.clone() as java.util.Calendar).apply {
                    add(java.util.Calendar.DAY_OF_YEAR, offset)
                }
                val key = dateFmt.format(dayCal.time)
                val minutes = logMap[key]?.minutesRead?.toInt() ?: 0
                StreakDayStatus(
                    dateKey = key,
                    dayLabel = if (offset == 0) "Today" else dayFmt.format(dayCal.time).take(2),
                    minutesRead = minutes,
                    hitGoal = minutes >= safeTarget,
                    isToday = offset == 0
                )
            }

            return ReadingStreakSummary(
                currentStreakDays = currentStreak,
                bestStreakDays = bestStreak,
                hitToday = hitToday,
                lastGoalHitDateKey = lastGoalHitDateKey,
                last7Days = last7
            )
        }
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
