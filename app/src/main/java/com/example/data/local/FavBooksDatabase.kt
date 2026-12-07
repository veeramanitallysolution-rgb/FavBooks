package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AppThemeMode
import com.example.data.model.AppTimestamp
import com.example.data.model.BookItem
import com.example.data.model.BookmarkItem
import com.example.data.model.ReaderThemeMode
import com.example.data.model.ReaderViewMode
import com.example.data.model.ReadingLogItem
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val userId: String,
    val displayName: String,
    val dailyGoalPages: Long,
    val dailyGoalMinutes: Long,
    val totalPagesRead: Long,
    val streakDays: Long,
    val bestStreakDays: Long,
    val lastReadDate: String?,
    val lastSyncedDevice: String?,
    val lastSyncedAtMillis: Long?,
    val reminderEnabled: Boolean,
    val reminderHour: Long,
    val reminderMinute: Long,
    val appTheme: String,
    val readerTheme: String,
    val preferredLanguageTag: String,
    val readerViewMode: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): UserProfile = UserProfile(
        id = userId,
        userId = userId,
        displayName = displayName,
        dailyGoalPages = dailyGoalPages,
        dailyGoalMinutes = dailyGoalMinutes,
        totalPagesRead = totalPagesRead,
        streakDays = streakDays,
        bestStreakDays = bestStreakDays,
        lastReadDate = lastReadDate,
        lastSyncedDevice = lastSyncedDevice,
        lastSyncedAt = AppTimestamp.fromMillis(lastSyncedAtMillis),
        reminderEnabled = reminderEnabled,
        reminderHour = reminderHour,
        reminderMinute = reminderMinute,
        appTheme = appTheme,
        readerTheme = readerTheme,
        preferredLanguageTag = preferredLanguageTag,
        readerViewMode = readerViewMode,
        createdAt = AppTimestamp.fromMillis(createdAtMillis),
        updatedAt = AppTimestamp.fromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val author: String,
    val pageCount: Long,
    val currentPage: Long,
    val coverColorHex: String,
    val fileName: String,
    val fileSizeBytes: Long,
    val favorite: Boolean,
    val completed: Boolean,
    val archived: Boolean,
    val category: String?,
    val summary: String?,
    val summaryLanguage: String?,
    val lastReadAtMillis: Long?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): BookItem = BookItem(
        id = id,
        userId = userId,
        title = title,
        author = author,
        pageCount = pageCount,
        currentPage = currentPage,
        coverColorHex = coverColorHex,
        fileName = fileName,
        fileSizeBytes = fileSizeBytes,
        favorite = favorite,
        completed = completed,
        archived = archived,
        category = category,
        summary = summary,
        summaryLanguage = summaryLanguage,
        lastReadAt = AppTimestamp.fromMillis(lastReadAtMillis),
        createdAt = AppTimestamp.fromMillis(createdAtMillis),
        updatedAt = AppTimestamp.fromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val bookId: String,
    val bookTitle: String,
    val pageIndex: Long,
    val note: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): BookmarkItem = BookmarkItem(
        id = id,
        userId = userId,
        bookId = bookId,
        bookTitle = bookTitle,
        pageIndex = pageIndex,
        note = note,
        createdAt = AppTimestamp.fromMillis(createdAtMillis),
        updatedAt = AppTimestamp.fromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "reading_logs", primaryKeys = ["userId", "dateKey"])
data class ReadingLogEntity(
    val userId: String,
    val dateKey: String,
    val pagesRead: Long,
    val minutesRead: Long,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): ReadingLogItem = ReadingLogItem(
        id = dateKey,
        userId = userId,
        dateKey = dateKey,
        pagesRead = pagesRead,
        minutesRead = minutesRead,
        createdAt = AppTimestamp.fromMillis(createdAtMillis),
        updatedAt = AppTimestamp.fromMillis(updatedAtMillis)
    )
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getProfile(userId: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)

    @Query("UPDATE user_profiles SET displayName = :displayName, updatedAtMillis = :updatedAt WHERE userId = :userId")
    suspend fun updateDisplayName(userId: String, displayName: String, updatedAt: Long)

    @Query("UPDATE user_profiles SET dailyGoalMinutes = :minutes, updatedAtMillis = :updatedAt WHERE userId = :userId")
    suspend fun updateDailyGoalMinutes(userId: String, minutes: Long, updatedAt: Long)

    @Query("UPDATE user_profiles SET totalPagesRead = totalPagesRead + :addedPages, updatedAtMillis = :updatedAt WHERE userId = :userId")
    suspend fun incrementTotalPagesRead(userId: String, addedPages: Long, updatedAt: Long)

    @Query(
        "UPDATE user_profiles SET streakDays = :streakDays, bestStreakDays = :bestStreakDays, " +
            "lastReadDate = COALESCE(:lastReadDate, lastReadDate), lastSyncedDevice = :deviceName, " +
            "lastSyncedAtMillis = :syncedAtMillis, updatedAtMillis = :syncedAtMillis WHERE userId = :userId"
    )
    suspend fun updateStreakMetrics(
        userId: String,
        streakDays: Long,
        bestStreakDays: Long,
        lastReadDate: String?,
        deviceName: String,
        syncedAtMillis: Long
    )

    @Query(
        "UPDATE user_profiles SET dailyGoalPages = :dailyGoalPages, dailyGoalMinutes = :dailyGoalMinutes, " +
            "reminderEnabled = :reminderEnabled, reminderHour = :reminderHour, reminderMinute = :reminderMinute, " +
            "appTheme = :appTheme, readerTheme = :readerTheme, preferredLanguageTag = :preferredLanguageTag, " +
            "readerViewMode = :readerViewMode, updatedAtMillis = :updatedAt WHERE userId = :userId"
    )
    suspend fun updatePreferences(
        userId: String,
        dailyGoalPages: Long,
        dailyGoalMinutes: Long,
        reminderEnabled: Boolean,
        reminderHour: Long,
        reminderMinute: Long,
        appTheme: String,
        readerTheme: String,
        preferredLanguageTag: String,
        readerViewMode: String,
        updatedAt: Long
    )
}

@Dao
interface BookDao {
    @Query("SELECT * FROM books WHERE userId = :userId")
    fun observeBooks(userId: String): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE userId = :userId AND id = :bookId LIMIT 1")
    suspend fun getBook(userId: String, bookId: String): BookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(book: BookEntity)

    @Query("UPDATE books SET summary = :summary, summaryLanguage = :summaryLanguage, updatedAtMillis = :updatedAt WHERE userId = :userId AND id = :bookId")
    suspend fun updateSummary(userId: String, bookId: String, summary: String, summaryLanguage: String, updatedAt: Long)

    @Query("UPDATE books SET currentPage = :currentPage, completed = :completed, category = :category, lastReadAtMillis = :nowMillis, updatedAtMillis = :nowMillis WHERE userId = :userId AND id = :bookId")
    suspend fun updateProgress(userId: String, bookId: String, currentPage: Long, completed: Boolean, category: String, nowMillis: Long)

    @Query("UPDATE books SET favorite = :favorite, updatedAtMillis = :updatedAt WHERE userId = :userId AND id = :bookId")
    suspend fun updateFavorite(userId: String, bookId: String, favorite: Boolean, updatedAt: Long)

    @Query("UPDATE books SET archived = :archived, updatedAtMillis = :updatedAt WHERE userId = :userId AND id = :bookId")
    suspend fun updateArchived(userId: String, bookId: String, archived: Boolean, updatedAt: Long)

    @Query("UPDATE books SET category = :category, completed = :completed, updatedAtMillis = :updatedAt WHERE userId = :userId AND id = :bookId")
    suspend fun updateCategory(userId: String, bookId: String, category: String, completed: Boolean, updatedAt: Long)

    @Query("UPDATE books SET title = :title, author = :author, updatedAtMillis = :updatedAt WHERE userId = :userId AND id = :bookId")
    suspend fun updateDetails(userId: String, bookId: String, title: String, author: String, updatedAt: Long)

    @Query("UPDATE books SET pageCount = :pageCount, fileName = :fileName, fileSizeBytes = :fileSizeBytes, updatedAtMillis = :updatedAt WHERE userId = :userId AND id = :bookId")
    suspend fun updateFileMetadata(userId: String, bookId: String, pageCount: Long, fileName: String, fileSizeBytes: Long, updatedAt: Long)

    @Query("DELETE FROM books WHERE userId = :userId AND id = :bookId")
    suspend fun deleteBook(userId: String, bookId: String)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE userId = :userId")
    fun observeBookmarks(userId: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE userId = :userId AND id = :bookmarkId")
    suspend fun deleteBookmark(userId: String, bookmarkId: String)

    @Query("DELETE FROM bookmarks WHERE userId = :userId AND bookId = :bookId")
    suspend fun deleteBookmarksForBook(userId: String, bookId: String)
}

@Dao
interface ReadingLogDao {
    @Query("SELECT * FROM reading_logs WHERE userId = :userId ORDER BY dateKey ASC")
    fun observeLogs(userId: String): Flow<List<ReadingLogEntity>>

    @Query("SELECT * FROM reading_logs WHERE userId = :userId ORDER BY dateKey ASC")
    suspend fun getAllLogs(userId: String): List<ReadingLogEntity>

    @Query("SELECT * FROM reading_logs WHERE userId = :userId AND dateKey = :dateKey LIMIT 1")
    suspend fun getLog(userId: String, dateKey: String): ReadingLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: ReadingLogEntity)
}

@Database(
    entities = [
        UserProfileEntity::class,
        BookEntity::class,
        BookmarkEntity::class,
        ReadingLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FavBooksDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun bookDao(): BookDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun readingLogDao(): ReadingLogDao

    companion object {
        @Volatile
        private var instance: FavBooksDatabase? = null

        fun getInstance(context: Context): FavBooksDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FavBooksDatabase::class.java,
                    "favbooks_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

internal fun defaultUserProfileEntity(
    userId: String,
    defaultLanguageTag: String,
    nowMillis: Long
): UserProfileEntity = UserProfileEntity(
    userId = userId,
    displayName = "Reader",
    dailyGoalPages = 20L,
    dailyGoalMinutes = 30L,
    totalPagesRead = 0L,
    streakDays = 0L,
    bestStreakDays = 0L,
    lastReadDate = null,
    lastSyncedDevice = null,
    lastSyncedAtMillis = nowMillis,
    reminderEnabled = false,
    reminderHour = 20L,
    reminderMinute = 0L,
    appTheme = AppThemeMode.SYSTEM.name,
    readerTheme = ReaderThemeMode.LIGHT.name,
    preferredLanguageTag = defaultLanguageTag.trim().take(24).ifBlank { "en" },
    readerViewMode = ReaderViewMode.PAGE_SCROLL.name,
    createdAtMillis = nowMillis,
    updatedAtMillis = nowMillis
)
