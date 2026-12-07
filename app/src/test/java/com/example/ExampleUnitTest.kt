package com.example

import com.example.audio.BookAudioPlayer
import com.example.data.model.BookItem
import com.example.data.model.BookshelfFilter
import com.example.data.model.BookshelfSort
import com.example.data.model.WorldwideLanguages
import com.example.data.pdf.PdfMetadataExtractor
import com.example.data.repository.BookshelfRepository
import com.example.ui.viewmodel.BookshelfViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class ExampleUnitTest {

    @Test
    fun `pdf metadata extractor parses Info dictionary and XMP fallback`() {
        val rawPdf = """
            %PDF-1.4
            1 0 obj
            << /Title (The Pragmatic Programmer) /Author (David Thomas & Andrew Hunt) >>
            endobj
        """.trimIndent().toByteArray()

        val extracted = PdfMetadataExtractor.extractFromBytes(rawPdf, "pragmatic_book.pdf")
        assertEquals("The Pragmatic Programmer", extracted.title)
        assertEquals("David Thomas & Andrew Hunt", extracted.author)

        val xmpPdf = """
            %PDF-1.6
            <x:xmpmeta><rdf:RDF>
              <dc:title><rdf:Alt><rdf:li xml:lang="x-default">Designing Data-Intensive Applications</rdf:li></rdf:Alt></dc:title>
              <dc:creator><rdf:Seq><rdf:li>Martin Kleppmann</rdf:li></rdf:Seq></dc:creator>
            </rdf:RDF></x:xmpmeta>
        """.trimIndent().toByteArray()

        val xmpExtracted = PdfMetadataExtractor.extractFromBytes(xmpPdf, "ddia.pdf")
        assertEquals("Designing Data-Intensive Applications", xmpExtracted.title)
        assertEquals("Martin Kleppmann", xmpExtracted.author)

        val fallback = PdfMetadataExtractor.extractFromBytes("%PDF-1.4".toByteArray(), "clean_code_guide.pdf")
        assertEquals("clean code guide", fallback.title)
        assertEquals("Unknown Author", fallback.author)
    }

    @Test
    fun `bookshelf filter, search, and sort return expected books`() {
        val books = listOf(
            BookItem(id = "1", title = "Dune", author = "Frank Herbert", pageCount = 100, currentPage = 40, favorite = true),
            BookItem(id = "2", title = "Clean Code", author = "Robert Martin", pageCount = 50, currentPage = 49, completed = true),
            BookItem(id = "3", title = "Unread Essay", author = "Ada Lovelace", pageCount = 20, currentPage = 0),
            BookItem(id = "4", title = "Archived Classic", author = "Leo Tolstoy", pageCount = 300, currentPage = 299, completed = true, archived = true)
        )

        val favs = BookshelfViewModel.applyFilterAndSort(books, "", BookshelfFilter.FAVORITES, BookshelfSort.TITLE)
        assertEquals(listOf("1"), favs.map { it.id })

        val searchAuthor = BookshelfViewModel.applyFilterAndSort(books, "herbert", BookshelfFilter.ALL, BookshelfSort.RECENT)
        assertEquals(listOf("1"), searchAuthor.map { it.id })

        val searchTitle = BookshelfViewModel.applyFilterAndSort(books, "Clean", BookshelfFilter.ALL, BookshelfSort.RECENT)
        assertEquals(listOf("2"), searchTitle.map { it.id })

        val searchTitleAndAuthor = BookshelfViewModel.applyFilterAndSort(books, "dune frank", BookshelfFilter.ALL, BookshelfSort.RECENT)
        assertEquals(listOf("1"), searchTitleAndAuthor.map { it.id })

        val completed = BookshelfViewModel.applyFilterAndSort(books, "", BookshelfFilter.COMPLETED, BookshelfSort.RECENT)
        assertEquals(listOf("2"), completed.map { it.id })

        val unread = BookshelfViewModel.applyFilterAndSort(books, "", BookshelfFilter.UNREAD, BookshelfSort.TITLE)
        assertEquals(listOf("3"), unread.map { it.id })

        val archived = BookshelfViewModel.applyFilterAndSort(books, "", BookshelfFilter.ARCHIVED, BookshelfSort.TITLE)
        assertEquals(listOf("4"), archived.map { it.id })

        val byTitle = BookshelfViewModel.applyFilterAndSort(books, "", BookshelfFilter.ALL, BookshelfSort.TITLE)
        assertEquals(listOf("2", "1", "3"), byTitle.map { it.id })
    }

    @Test
    fun `book progress fraction and percent clamp accurately`() {
        val reading = BookItem(pageCount = 100, currentPage = 49)
        assertEquals(50, reading.progressPercent)

        val finished = BookItem(pageCount = 100, currentPage = 99, completed = true)
        assertEquals(100, finished.progressPercent)

        val unread = BookItem(pageCount = 100, currentPage = 0, completed = false, lastReadAt = null)
        assertEquals(0, unread.progressPercent)
    }

    @Test
    fun `reading streak increments on consecutive day and resets after gap`() {
        val now = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 22) }
        val today = BookshelfRepository.todayDateKey(now)
        val yesterdayCal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterday = BookshelfRepository.todayDateKey(yesterdayCal)

        assertEquals(4L, BookshelfRepository.computeUpdatedStreak(yesterday, 3L, today, now))
        assertEquals(3L, BookshelfRepository.computeUpdatedStreak(today, 3L, today, now))
        assertEquals(1L, BookshelfRepository.computeUpdatedStreak("2026-11-10", 5L, today, now))
    }

    @Test
    fun `worldwide languages search and lookup support global locales`() {
        assertTrue(WorldwideLanguages.allLanguages.size >= 36)
        val tamil = WorldwideLanguages.findByTag("ta")
        assertEquals("Tamil", tamil.displayName)
        assertEquals("தமிழ்", tamil.nativeName)

        val arabicMatches = WorldwideLanguages.search("العربية")
        assertTrue(arabicMatches.any { it.tag == "ar" })

        val japaneseMatches = WorldwideLanguages.search("japanese")
        assertTrue(japaneseMatches.any { it.tag == "ja" })
    }

    @Test
    fun `audio player splits prose into crisp sentences`() {
        val sentences = BookAudioPlayer.splitIntoSentences(
            "Welcome to Favbooks. Enjoy reading or listening! Ready to start?",
            Locale.ENGLISH
        )
        assertEquals(3, sentences.size)
        assertEquals("Welcome to Favbooks.", sentences[0])
        assertEquals("Enjoy reading or listening!", sentences[1])
        assertEquals("Ready to start?", sentences[2])
    }

    @Test
    fun `daily reading goal progress calculates percentage, remaining minutes, and completion accurately`() {
        val partial = com.example.data.model.DailyGoalProgress.calculate(completedMinutes = 15, targetMinutes = 30)
        assertEquals(30, partial.targetMinutes)
        assertEquals(15, partial.completedMinutes)
        assertEquals(15, partial.remainingMinutes)
        assertEquals(50, partial.percentComplete)
        assertEquals(0.5f, partial.progressFraction, 0.001f)
        assertEquals(false, partial.isGoalReached)

        val exceeded = com.example.data.model.DailyGoalProgress.calculate(completedMinutes = 45, targetMinutes = 30)
        assertEquals(0, exceeded.remainingMinutes)
        assertEquals(150, exceeded.percentComplete)
        assertEquals(1f, exceeded.progressFraction, 0.001f)
        assertTrue(exceeded.isGoalReached)

        val zeroTargetClamped = com.example.data.model.DailyGoalProgress.calculate(completedMinutes = -5, targetMinutes = 0)
        assertEquals(1, zeroTargetClamped.targetMinutes)
        assertEquals(0, zeroTargetClamped.completedMinutes)
        assertEquals(1, zeroTargetClamped.remainingMinutes)
        assertEquals(false, zeroTargetClamped.isGoalReached)
    }

    @Test
    fun `reading streak counter tracks consecutive days hitting daily goal`() {
        val now = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 24) }
        fun dayKey(offset: Int): String {
            val cal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            return BookshelfRepository.todayDateKey(cal)
        }

        val logsHittingToday = listOf(
            com.example.data.model.ReadingLogItem(dateKey = dayKey(-4), minutesRead = 35),
            // -3 missed
            com.example.data.model.ReadingLogItem(dateKey = dayKey(-2), minutesRead = 30),
            com.example.data.model.ReadingLogItem(dateKey = dayKey(-1), minutesRead = 42),
            com.example.data.model.ReadingLogItem(dateKey = dayKey(0), minutesRead = 31)
        )
        val streakToday = com.example.data.model.ReadingStreakSummary.calculate(
            logs = logsHittingToday,
            targetMinutes = 30,
            now = now
        )
        assertEquals(3, streakToday.currentStreakDays)
        assertEquals(3, streakToday.bestStreakDays)
        assertTrue(streakToday.hitToday)
        assertEquals(7, streakToday.last7Days.size)

        // Today still in progress (10m < 30m), yesterday & day before hit goal -> 2-day active streak
        val logsInProgressToday = listOf(
            com.example.data.model.ReadingLogItem(dateKey = dayKey(-5), minutesRead = 40),
            com.example.data.model.ReadingLogItem(dateKey = dayKey(-4), minutesRead = 40),
            com.example.data.model.ReadingLogItem(dateKey = dayKey(-3), minutesRead = 40),
            com.example.data.model.ReadingLogItem(dateKey = dayKey(-2), minutesRead = 30),
            com.example.data.model.ReadingLogItem(dateKey = dayKey(-1), minutesRead = 30),
            com.example.data.model.ReadingLogItem(dateKey = dayKey(0), minutesRead = 10)
        )
        val streakPending = com.example.data.model.ReadingStreakSummary.calculate(
            logs = logsInProgressToday,
            targetMinutes = 30,
            now = now
        )
        assertEquals(5, streakPending.currentStreakDays)
        assertEquals(5, streakPending.bestStreakDays)
        assertEquals(false, streakPending.hitToday)

        // Raising target to 45m updates streak dynamically to 0
        val streakHigherGoal = com.example.data.model.ReadingStreakSummary.calculate(
            logs = logsInProgressToday,
            targetMinutes = 45,
            now = now
        )
        assertEquals(0, streakHigherGoal.currentStreakDays)

        // Gap yesterday resets current streak while preserving best streak
        val logsWithGap = listOf(
            com.example.data.model.ReadingLogItem(dateKey = dayKey(-4), minutesRead = 30),
            com.example.data.model.ReadingLogItem(dateKey = dayKey(-3), minutesRead = 30),
            com.example.data.model.ReadingLogItem(dateKey = dayKey(-1), minutesRead = 15),
            com.example.data.model.ReadingLogItem(dateKey = dayKey(0), minutesRead = 10)
        )
        val resetStreak = com.example.data.model.ReadingStreakSummary.calculate(
            logs = logsWithGap,
            targetMinutes = 30,
            now = now
        )
        assertEquals(0, resetStreak.currentStreakDays)
        assertEquals(2, resetStreak.bestStreakDays)
    }

    @Test
    fun `bookshelf categorization tags and filters Reading, Finished, and Wishlist accurately`() {
        val books = listOf(
            BookItem(
                id = "r1",
                title = "Atomic Habits",
                author = "James Clear",
                pageCount = 240,
                currentPage = 40,
                category = com.example.data.model.BookCategory.READING.name
            ),
            BookItem(
                id = "f1",
                title = "Deep Work",
                author = "Cal Newport",
                pageCount = 200,
                currentPage = 199,
                completed = true,
                category = com.example.data.model.BookCategory.FINISHED.name
            ),
            BookItem(
                id = "w1",
                title = "Meditations",
                author = "Marcus Aurelius",
                pageCount = 1,
                currentPage = 0,
                category = com.example.data.model.BookCategory.WISHLIST.name
            ),
            BookItem(
                id = "legacy_done",
                title = "Clean Code",
                author = "Robert Martin",
                pageCount = 120,
                currentPage = 119,
                completed = true,
                category = null
            )
        )

        assertEquals(com.example.data.model.BookCategory.FINISHED, books[3].resolvedCategory)

        val reading = BookshelfViewModel.applyFilterAndSort(books, "", BookshelfFilter.READING, BookshelfSort.TITLE)
        assertEquals(listOf("r1"), reading.map { it.id })

        val finished = BookshelfViewModel.applyFilterAndSort(books, "", BookshelfFilter.COMPLETED, BookshelfSort.TITLE)
        assertEquals(listOf("legacy_done", "f1"), finished.map { it.id })

        val wishlist = BookshelfViewModel.applyFilterAndSort(books, "", BookshelfFilter.WISHLIST, BookshelfSort.TITLE)
        assertEquals(listOf("w1"), wishlist.map { it.id })
    }

    @Test
    fun `sync queue coalesces multi-device deltas and roundtrips cleanly`() {
        var queue = com.example.data.sync.PendingSyncPayload()
        queue = com.example.data.sync.SyncQueueStore.enqueueBookProgress(
            current = queue,
            bookId = "bk_1",
            totalPages = 120,
            currentPage = 14,
            resolvedCategory = com.example.data.model.BookCategory.READING,
            pagesTurnedDelta = 3,
            dateKey = "2026-11-24",
            recordedAtMillis = 1_000L
        )
        queue = com.example.data.sync.SyncQueueStore.enqueueBookProgress(
            current = queue,
            bookId = "bk_1",
            totalPages = 120,
            currentPage = 18,
            resolvedCategory = com.example.data.model.BookCategory.READING,
            pagesTurnedDelta = 4,
            dateKey = "2026-11-24",
            recordedAtMillis = 2_000L
        )
        queue = com.example.data.sync.SyncQueueStore.enqueueReadingMinutes(
            current = queue,
            minutesDelta = 12,
            dateKey = "2026-11-24"
        )
        queue = com.example.data.sync.SyncQueueStore.enqueueReadingMinutes(
            current = queue,
            minutesDelta = 8,
            dateKey = "2026-11-24"
        )

        val encoded = com.example.data.sync.SyncQueueStore.encodePayload(queue)
        val decoded = com.example.data.sync.SyncQueueStore.decodePayload(encoded)

        assertEquals(18, decoded.bookUpdates["bk_1"]?.currentPage)
        assertEquals(2_000L, decoded.bookUpdates["bk_1"]?.recordedAtMillis)
        assertEquals(7, decoded.dailyDeltas["2026-11-24"]?.pagesDelta)
        assertEquals(20, decoded.dailyDeltas["2026-11-24"]?.minutesDelta)
        assertTrue(decoded.needsStreakSync)

        // Mark older timestamp synced while newer edit arrived -> newer edit must stay queued
        val newerLocal = com.example.data.sync.SyncQueueStore.enqueueBookProgress(
            current = decoded,
            bookId = "bk_1",
            totalPages = 120,
            currentPage = 25,
            resolvedCategory = com.example.data.model.BookCategory.READING,
            pagesTurnedDelta = 1,
            dateKey = "2026-11-24",
            recordedAtMillis = 5_000L
        )
        val afterPartialBookSync = com.example.data.sync.SyncQueueStore.markBookSynced(
            current = newerLocal,
            bookId = "bk_1",
            syncedRecordedAtMillis = 2_000L
        )
        assertEquals(25, afterPartialBookSync.bookUpdates["bk_1"]?.currentPage)

        val afterFullSync = com.example.data.sync.SyncQueueStore.markBookSynced(
            current = afterPartialBookSync,
            bookId = "bk_1",
            syncedRecordedAtMillis = 5_000L
        ).let {
            com.example.data.sync.SyncQueueStore.markDailyDeltaSynced(
                current = it,
                dateKey = "2026-11-24",
                syncedPagesDelta = 8,
                syncedMinutesDelta = 20
            )
        }.copy(needsStreakSync = false)
        assertTrue(afterFullSync.isEmpty)
    }

    @Test
    fun `streak summary preserves stored best streak across devices`() {
        val now = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 24) }
        val today = BookshelfRepository.todayDateKey(now)
        val summary = com.example.data.model.ReadingStreakSummary.calculate(
            logs = listOf(com.example.data.model.ReadingLogItem(dateKey = today, minutesRead = 35)),
            targetMinutes = 30,
            storedBestStreak = 14,
            now = now
        )
        assertEquals(1, summary.currentStreakDays)
        assertEquals(14, summary.bestStreakDays)
        assertEquals(today, summary.lastGoalHitDateKey)
    }

    @Test
    fun `page focus stopwatch formats mm_ss and hh_mm_ss accurately`() {
        assertEquals("00:00", com.example.ui.screens.formatStopwatchTime(-5))
        assertEquals("00:00", com.example.ui.screens.formatStopwatchTime(0))
        assertEquals("01:15", com.example.ui.screens.formatStopwatchTime(75))
        assertEquals("01:01:01", com.example.ui.screens.formatStopwatchTime(3661))
    }

    @Test
    fun `double back exit helper respects 2 second window`() {
        assertEquals(false, com.example.ui.screens.shouldExitOnDoubleBack(0L, 1000L))
        assertTrue(com.example.ui.screens.shouldExitOnDoubleBack(1000L, 2500L))
        assertTrue(com.example.ui.screens.shouldExitOnDoubleBack(1000L, 3000L))
        assertEquals(false, com.example.ui.screens.shouldExitOnDoubleBack(1000L, 3001L))
    }

    @Test
    fun `offline library store roundtrips cached books and preserves special characters`() {
        val sample = com.example.data.offline.OfflineCachedBook(
            bookId = "book_off_1",
            userId = "user_1",
            title = "Clean | Architecture\nGuide %1",
            author = "Robert C. Martin",
            pageCount = 320,
            currentPage = 45,
            coverColorHex = "#1E3A5F",
            fileName = "clean_arch.pdf",
            fileSizeBytes = 2_048_576L,
            favorite = true,
            completed = false,
            archived = false,
            categoryName = "READING",
            summary = "Key principles|with pipes",
            summaryLanguage = "en",
            cachedAtMillis = 123_456_789L,
            cachedPagesTextCount = 250,
            offlineBundleBytes = 2_100_000L
        )
        val state = com.example.data.offline.OfflineLibraryState(
            books = mapOf(sample.bookId to sample)
        )

        val encoded = com.example.data.offline.OfflineLibraryStore.encodeState(state)
        val decoded = com.example.data.offline.OfflineLibraryStore.decodeState(encoded)

        val restored = decoded.books["book_off_1"]
        assertEquals(sample, restored)
        val asBookItem = restored?.toBookItem()
        assertEquals("Clean | Architecture\nGuide %1", asBookItem?.title)
        assertEquals(320L, asBookItem?.pageCount)
        assertEquals(45L, asBookItem?.currentPage)
        assertEquals(true, asBookItem?.favorite)
    }

    @Test
    fun `offline access gate and cache merge enforce per-book offline availability`() {
        val canOpen = com.example.data.offline.OfflineLibraryStore::canOpenBook
        assertTrue(canOpen(true, false, true))
        assertTrue(canOpen(false, true, true))
        assertEquals(false, canOpen(false, false, true))
        assertEquals(false, canOpen(true, true, false))
        assertEquals(false, canOpen(false, true, false))

        val remote = listOf(
            BookItem(id = "b1", title = "Remote One", pageCount = 100, currentPage = 20),
            BookItem(id = "b2", title = "Remote Two", pageCount = 50, currentPage = 5)
        )
        val offlineOnly = listOf(
            BookItem(id = "b2", title = "Stale Two", pageCount = 50, currentPage = 1),
            BookItem(id = "b3", title = "Offline Three", pageCount = 80, currentPage = 12)
        )

        val mergedWithNullRemote = com.example.data.offline.OfflineLibraryStore.mergeBooksWithOfflineCache(
            remoteBooks = null,
            offlineBooks = offlineOnly
        )
        assertEquals(listOf("b2", "b3"), mergedWithNullRemote.map { it.id })

        val mergedWithRemote = com.example.data.offline.OfflineLibraryStore.mergeBooksWithOfflineCache(
            remoteBooks = remote,
            offlineBooks = offlineOnly
        )
        assertEquals(listOf("b1", "b2", "b3"), mergedWithRemote.map { it.id })
        assertEquals("Remote Two", mergedWithRemote.first { it.id == "b2" }.title)

        assertEquals("Cached", com.example.data.offline.OfflineLibraryStore.formatOfflineSize(0L))
        assertEquals("512 KB", com.example.data.offline.OfflineLibraryStore.formatOfflineSize(512 * 1024L))
        assertEquals("1.5 MB", com.example.data.offline.OfflineLibraryStore.formatOfflineSize((1.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun `shelf categories sort by Recent, Alphabetical, and Progress`() {
        assertEquals(listOf("Recent", "Alphabetical", "Progress"), BookshelfSort.entries.map { it.label })

        val categoryFilters = listOf(
            BookshelfFilter.ALL,
            BookshelfFilter.READING,
            BookshelfFilter.COMPLETED,
            BookshelfFilter.WISHLIST,
            BookshelfFilter.FAVORITES,
            BookshelfFilter.UNREAD
        )

        val books = listOf(
            BookItem(
                id = "r1",
                title = "Active Novel",
                pageCount = 100,
                currentPage = 29,
                category = "READING",
                lastReadAt = com.example.data.model.AppTimestamp(seconds = 3000L)
            ),
            BookItem(
                id = "w1",
                title = "Next Read",
                pageCount = 100,
                currentPage = 5,
                category = "WISHLIST",
                favorite = true,
                lastReadAt = com.example.data.model.AppTimestamp(seconds = 5000L)
            ),
            BookItem(
                id = "c1",
                title = "Done Book",
                pageCount = 100,
                currentPage = 99,
                completed = true,
                category = "FINISHED",
                lastReadAt = com.example.data.model.AppTimestamp(seconds = 1000L)
            ),
            BookItem(
                id = "u1",
                title = "Fresh Book",
                pageCount = 100,
                currentPage = 0,
                category = "READING",
                createdAt = com.example.data.model.AppTimestamp(seconds = 500L)
            )
        )

        val alphabetical = BookshelfViewModel.sortCategoryFilters(categoryFilters, books, BookshelfSort.TITLE)
        assertEquals(
            listOf(
                BookshelfFilter.ALL,
                BookshelfFilter.FAVORITES,
                BookshelfFilter.COMPLETED,
                BookshelfFilter.READING,
                BookshelfFilter.UNREAD,
                BookshelfFilter.WISHLIST
            ),
            alphabetical
        )

        val byProgress = BookshelfViewModel.sortCategoryFilters(categoryFilters, books, BookshelfSort.PROGRESS)
        assertEquals(BookshelfFilter.ALL, byProgress.first())
        assertEquals(BookshelfFilter.COMPLETED, byProgress[1])
        assertEquals(BookshelfFilter.READING, byProgress[2])

        val byRecent = BookshelfViewModel.sortCategoryFilters(categoryFilters, books, BookshelfSort.RECENT)
        assertEquals(BookshelfFilter.ALL, byRecent.first())
        assertEquals(BookshelfFilter.WISHLIST, byRecent[1])
        assertEquals(BookshelfFilter.FAVORITES, byRecent[2])
        assertEquals(BookshelfFilter.READING, byRecent[3])
        assertEquals(BookshelfFilter.COMPLETED, byRecent[4])
        assertEquals(BookshelfFilter.UNREAD, byRecent[5])
    }

    @Test
    fun `app font style defaults to normal system default font`() {
        assertEquals(com.example.data.model.AppFontStyle.DEFAULT, com.example.data.model.AppFontStyle.fromRaw(null))
        assertEquals(com.example.data.model.AppFontStyle.DEFAULT, com.example.data.model.AppFontStyle.fromRaw("UNKNOWN"))
        assertEquals(com.example.data.model.AppFontStyle.MODERN, com.example.data.model.AppFontStyle.fromRaw("MODERN"))
    }
}
