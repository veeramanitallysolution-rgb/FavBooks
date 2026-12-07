package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.BookAiService
import com.example.data.model.AppFontStyle
import com.example.data.model.AppThemeMode
import com.example.data.model.BookCategory
import com.example.data.model.BookItem
import com.example.data.model.BookmarkItem
import com.example.data.model.BookshelfFilter
import com.example.data.model.BookshelfSort
import com.example.data.model.ReaderThemeMode
import com.example.data.model.ReaderViewMode
import com.example.data.model.ReadingLogItem
import com.example.data.model.ReadingStreakSummary
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WorldwideLanguages
import com.example.data.offline.NetworkConnectivityObserver
import com.example.data.offline.OfflineLibraryState
import com.example.data.offline.OfflineLibraryStore
import com.example.data.pdf.LocalPdfTextExtractor
import com.example.data.pdf.PageWordToken
import com.example.data.pdf.PdfPageSession
import com.example.data.pdf.PdfStorageManager
import com.example.data.repository.BookshelfRepository
import com.example.data.repository.ThemePreferencesStore
import com.example.data.sync.ReadingProgressSyncService
import com.example.data.sync.ReadingSyncUiState
import com.example.ui.theme.BookSpinePalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

sealed interface SummaryUiState {
    data object Idle : SummaryUiState
    data object Loading : SummaryUiState
    data class Success(val text: String, val languageTag: String) : SummaryUiState
    data class Error(val message: String) : SummaryUiState
}

sealed interface AudioPrepUiState {
    data object Idle : AudioPrepUiState
    data object Loading : AudioPrepUiState
    data class Ready(val pageIndex: Int, val text: String, val languageTag: String) : AudioPrepUiState
    data class Error(val message: String) : AudioPrepUiState
}

sealed interface PageLinesUiState {
    data object Idle : PageLinesUiState
    data object Loading : PageLinesUiState
    data class Success(
        val pageIndex: Int,
        val lines: List<String>,
        val lineYBounds: List<Pair<Float, Float>> = emptyList()
    ) : PageLinesUiState
    data class Error(val message: String) : PageLinesUiState
}

sealed interface LineTranslationUiState {
    data object Idle : LineTranslationUiState
    data object Loading : LineTranslationUiState
    data class Success(val translatedText: String, val languageTag: String) : LineTranslationUiState
    data class Error(val message: String) : LineTranslationUiState
}

class BookshelfViewModel(
    appContext: Context,
    private val repository: BookshelfRepository,
    private val pdfStorage: PdfStorageManager,
    private val themeStore: ThemePreferencesStore,
    val currentUserId: String,
    private val aiService: BookAiService = BookAiService()
) : ViewModel() {

    private val offlineStore = OfflineLibraryStore(appContext.applicationContext)
    private val networkObserver = NetworkConnectivityObserver(appContext.applicationContext)

    private val syncService = ReadingProgressSyncService(
        context = appContext,
        repository = repository,
        userId = currentUserId,
        scope = viewModelScope
    )

    val syncState: StateFlow<ReadingSyncUiState> = syncService.syncState
    val isOnline: StateFlow<Boolean> = networkObserver.isOnline

    val offlineLibraryState: StateFlow<OfflineLibraryState> = offlineStore.observeOfflineState(currentUserId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = OfflineLibraryState()
        )

    val offlineBookIds: StateFlow<Set<String>> = offlineLibraryState
        .map { it.offlineBookIds }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    private val _offlinePreparingIds = MutableStateFlow<Set<String>>(emptySet())
    val offlinePreparingIds: StateFlow<Set<String>> = _offlinePreparingIds.asStateFlow()

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            unwrapRepositoryErrorOrRethrow(error, "observeUserProfile")
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    private val remoteBooksFlow = repository.observeBooks(currentUserId)
        .map<List<BookItem>, UiState<List<BookItem>>> { books ->
            UiState.Success(books)
        }
        .catch { error ->
            val msg = unwrapRepositoryErrorOrRethrow(error, "observeBooks")
            emit(UiState.Error(msg))
        }

    val booksState: StateFlow<UiState<List<BookItem>>> = combine(
        remoteBooksFlow,
        offlineLibraryState
    ) { remoteState, offlineState ->
        val offlineBooks = offlineState.books.values.map { it.toBookItem() }
        when (remoteState) {
            is UiState.Loading -> {
                if (offlineBooks.isNotEmpty()) UiState.Success(offlineBooks) else UiState.Loading
            }
            is UiState.Error -> {
                if (offlineBooks.isNotEmpty()) UiState.Success(offlineBooks) else remoteState
            }
            is UiState.Success -> {
                val merged = OfflineLibraryStore.mergeBooksWithOfflineCache(
                    remoteBooks = remoteState.data,
                    offlineBooks = offlineBooks
                )
                UiState.Success(merged)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    val bookmarksState: StateFlow<UiState<List<BookmarkItem>>> = repository.observeBookmarks(currentUserId)
        .map<List<BookmarkItem>, UiState<List<BookmarkItem>>> { list ->
            UiState.Success(list.sortedByDescending { it.createdAt?.seconds ?: 0L })
        }
        .catch { error ->
            val msg = unwrapRepositoryErrorOrRethrow(error, "observeBookmarks")
            emit(UiState.Error(msg))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val readingLogsState: StateFlow<UiState<List<ReadingLogItem>>> = repository.observeReadingLogs(currentUserId)
        .map<List<ReadingLogItem>, UiState<List<ReadingLogItem>>> { list ->
            UiState.Success(list.sortedBy { it.dateKey })
        }
        .catch { error ->
            val msg = unwrapRepositoryErrorOrRethrow(error, "observeReadingLogs")
            emit(UiState.Error(msg))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val readingStreakState: StateFlow<ReadingStreakSummary> = combine(
        readingLogsState,
        userProfile
    ) { logsState, profile ->
        val logs = (logsState as? UiState.Success)?.data ?: emptyList()
        val goalMinutes = (profile?.dailyGoalMinutes?.toInt() ?: 30).coerceIn(1, 600)
        val storedBest = (profile?.bestStreakDays?.toInt() ?: 0).coerceAtLeast(
            profile?.streakDays?.toInt() ?: 0
        )
        ReadingStreakSummary.calculate(
            logs = logs,
            targetMinutes = goalMinutes,
            storedBestStreak = storedBest
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ReadingStreakSummary()
    )

    val preferredLanguageTag: StateFlow<String> = themeStore.languageTagFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = "en"
        )

    val readerViewMode: StateFlow<ReaderViewMode> = themeStore.readerViewModeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ReaderViewMode.PAGE_SCROLL
        )

    val readerTheme: StateFlow<ReaderThemeMode> = themeStore.readerThemeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ReaderThemeMode.LIGHT
        )

    val appFontStyle: StateFlow<AppFontStyle> = themeStore.appFontStyleFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AppFontStyle.DEFAULT
        )

    val fontScale: StateFlow<Float> = themeStore.fontScaleFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 1.0f
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(BookshelfFilter.ALL)
    val selectedFilter: StateFlow<BookshelfFilter> = _selectedFilter.asStateFlow()

    private val _selectedSort = MutableStateFlow(BookshelfSort.RECENT)
    val selectedSort: StateFlow<BookshelfSort> = _selectedSort.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _summaryState = MutableStateFlow<SummaryUiState>(SummaryUiState.Idle)
    val summaryState: StateFlow<SummaryUiState> = _summaryState.asStateFlow()

    private val _audioPrepState = MutableStateFlow<AudioPrepUiState>(AudioPrepUiState.Idle)
    val audioPrepState: StateFlow<AudioPrepUiState> = _audioPrepState.asStateFlow()

    private val _pageLinesState = MutableStateFlow<PageLinesUiState>(PageLinesUiState.Idle)
    val pageLinesState: StateFlow<PageLinesUiState> = _pageLinesState.asStateFlow()

    private val _lineTranslationState = MutableStateFlow<LineTranslationUiState>(LineTranslationUiState.Idle)
    val lineTranslationState: StateFlow<LineTranslationUiState> = _lineTranslationState.asStateFlow()

    private val audioTextCache = mutableMapOf<String, String>()
    private val pageLinesCache = mutableMapOf<String, List<String>>()
    private val pageLineBoundsCache = mutableMapOf<String, List<Pair<Float, Float>>>()
    private val pageWordsCache = mutableMapOf<String, List<PageWordToken>>()
    private var audioPrepJob: Job? = null
    private var loadLinesJob: Job? = null

    private val _uiMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val uiMessages = _uiMessages.asSharedFlow()

    val filteredBooksState: StateFlow<UiState<List<BookItem>>> = combine(
        booksState,
        searchQuery,
        selectedFilter,
        selectedSort
    ) { state, query, filter, sort ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val filtered = applyFilterAndSort(state.data, query, filter, sort)
                UiState.Success(filtered)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    val archivedBooksState: StateFlow<UiState<List<BookItem>>> = booksState.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(
                state.data.filter { it.archived }
                    .sortedByDescending { it.updatedAt?.seconds ?: it.lastReadAt?.seconds ?: 0L }
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    val continueReadingBook: StateFlow<BookItem?> = booksState.map { state ->
        val books = ((state as? UiState.Success)?.data ?: return@map null).filter { !it.archived }
        val activeUnfinished = books
            .filter { !it.completed && it.currentPageInt > 0 }
            .maxByOrNull { it.lastReadAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
        activeUnfinished ?: books.maxByOrNull { it.lastReadAt?.seconds ?: it.createdAt?.seconds ?: 0L }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null
    )

    init {
        networkObserver.start()
        syncService.start()
        viewModelScope.launch {
            val savedLang = runCatching { themeStore.languageTagFlow.first() }.getOrDefault("en")
            repository.ensureUserProfile(
                userId = currentUserId,
                defaultLanguageTag = savedLang
            )
            syncService.syncNow("profile_ready")
        }
        viewModelScope.launch {
            userProfile.collect { profile ->
                if (profile != null) {
                    themeStore.setAppTheme(profile.parsedAppTheme)
                    themeStore.setReaderTheme(profile.parsedReaderTheme)
                    themeStore.setPreferredLanguageTag(profile.preferredLanguageTag)
                    themeStore.setReaderViewMode(profile.parsedReaderViewMode)
                    syncService.applyRemoteProfileHint(profile)
                }
            }
        }
        viewModelScope.launch {
            remoteBooksFlow.collect { state ->
                if (state is UiState.Success && state.data.isNotEmpty()) {
                    offlineStore.syncCachedBookMetadata(currentUserId, state.data)
                }
            }
        }
    }

    override fun onCleared() {
        syncService.stop()
        networkObserver.stop()
        super.onCleared()
    }

    fun updateDisplayName(newName: String) {
        val clean = newName.trim().take(80)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.updateProfileName(currentUserId, clean).fold(
                onSuccess = { _uiMessages.tryEmit("Profile name updated to $clean") },
                onFailure = { err -> _uiMessages.tryEmit(err.localizedMessage ?: "Could not update profile name") }
            )
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: BookshelfFilter) {
        _selectedFilter.value = filter
    }

    fun setSort(sort: BookshelfSort) {
        _selectedSort.value = sort
    }

    fun hasLocalPdf(bookId: String): Boolean =
        pdfStorage.hasLocalPdf(currentUserId, bookId) || offlineStore.hasOfflinePdf(currentUserId, bookId)

    fun hasOfflinePdfOnDisk(bookId: String): Boolean =
        offlineStore.hasOfflinePdf(currentUserId, bookId)

    fun isBookCachedOffline(bookId: String): Boolean =
        bookId in offlineBookIds.value && offlineStore.hasOfflinePdf(currentUserId, bookId)

    fun getLocalPdfFile(bookId: String): File {
        val primary = pdfStorage.getPdfFile(currentUserId, bookId)
        if (primary.exists() && primary.length() > 0L) return primary
        val offline = offlineStore.getOfflinePdfFile(currentUserId, bookId)
        return if (offline.exists() && offline.length() > 0L) offline else primary
    }

    fun getCoverFile(bookId: String): File? {
        val primary = pdfStorage.getCoverFile(currentUserId, bookId)
        if (primary.exists() && primary.length() > 0L) return primary
        val offline = offlineStore.getOfflineCoverFile(currentUserId, bookId)
        return if (offline.exists() && offline.length() > 0L) offline else null
    }

    fun canOpenBookOfflineOrOnline(bookId: String): Boolean =
        OfflineLibraryStore.canOpenBook(
            isOnline = isOnline.value,
            isMarkedOffline = bookId in offlineBookIds.value,
            hasLocalOrOfflinePdf = hasLocalPdf(bookId)
        )

    fun setOfflineAccess(book: BookItem, enabled: Boolean) {
        if (book.id in _offlinePreparingIds.value) return
        viewModelScope.launch {
            if (enabled) {
                _offlinePreparingIds.update { it + book.id }
                try {
                    offlineStore.prepareOfflineBook(currentUserId, book, pdfStorage).fold(
                        onSuccess = { cached ->
                            val sizeLabel = OfflineLibraryStore.formatOfflineSize(cached.offlineBundleBytes)
                            _uiMessages.tryEmit("\"${book.title}\" ready for offline reading ($sizeLabel)")
                        },
                        onFailure = { err ->
                            _uiMessages.tryEmit(err.localizedMessage ?: "Could not save book for offline access")
                        }
                    )
                } finally {
                    _offlinePreparingIds.update { it - book.id }
                }
            } else {
                offlineStore.removeOfflineBook(currentUserId, book.id)
                _uiMessages.tryEmit("Removed offline copy for \"${book.title}\"")
            }
        }
    }

    fun resetBookMediaStates() {
        _summaryState.value = SummaryUiState.Idle
        _audioPrepState.value = AudioPrepUiState.Idle
        _pageLinesState.value = PageLinesUiState.Idle
        _lineTranslationState.value = LineTranslationUiState.Idle
    }

    fun generateBookSummary(
        book: BookItem,
        languageTag: String = preferredLanguageTag.value,
        forceRefresh: Boolean = false
    ) {
        val existing = book.summary?.trim()
        val existingLang = book.summaryLanguage
        if (!forceRefresh && !existing.isNullOrBlank() && existingLang.equals(languageTag, ignoreCase = true)) {
            _summaryState.value = SummaryUiState.Success(existing, languageTag)
            return
        }
        if (_summaryState.value is SummaryUiState.Loading) return

        viewModelScope.launch {
            _summaryState.value = SummaryUiState.Loading
            val pdfFile = getLocalPdfFile(book.id).takeIf { it.exists() }
            val fallbackBitmaps = mutableListOf<Bitmap>()
            if (pdfFile != null) {
                val session = PdfPageSession(pdfFile)
                runCatching {
                    val count = session.open()
                    for (idx in 0 until count.coerceAtMost(3)) {
                        session.renderPage(idx, 900)?.let { fallbackBitmaps.add(it) }
                    }
                }
                session.close()
            }

            val languageOption = WorldwideLanguages.findByTag(languageTag)
            aiService.generateSmallSummary(
                pdfFile = pdfFile,
                bookTitle = book.title,
                author = book.author,
                targetLanguage = languageOption,
                fallbackPageBitmaps = fallbackBitmaps,
                isOnline = isOnline.value
            ).fold(
                onSuccess = { summaryText ->
                    _summaryState.value = SummaryUiState.Success(summaryText, languageOption.tag)
                    repository.saveBookSummary(
                        userId = currentUserId,
                        bookId = book.id,
                        summary = summaryText,
                        summaryLanguage = languageOption.tag
                    )
                },
                onFailure = { err ->
                    _summaryState.value = SummaryUiState.Error(
                        err.localizedMessage ?: "Unable to generate book summary right now."
                    )
                }
            )
        }
    }

    fun preparePageAudio(
        book: BookItem,
        pageIndex: Int,
        pageBitmap: Bitmap,
        languageTag: String = preferredLanguageTag.value
    ) {
        val cacheKey = "${book.id}:$pageIndex:${languageTag.lowercase()}"
        val cached = audioTextCache[cacheKey]
        if (cached != null) {
            _audioPrepState.value = AudioPrepUiState.Ready(
                pageIndex = pageIndex,
                text = cached,
                languageTag = languageTag
            )
            return
        }
        audioPrepJob?.cancel()
        audioPrepJob = viewModelScope.launch {
            _audioPrepState.value = AudioPrepUiState.Loading
            val languageOption = WorldwideLanguages.findByTag(languageTag)
            val pdfFile = getLocalPdfFile(book.id).takeIf { it.exists() }
            val offlineText = offlineStore.readCachedPageText(currentUserId, book.id, pageIndex)
            aiService.extractPageTextForAudio(
                pdfFile = pdfFile,
                pageIndex = pageIndex,
                pageBitmap = pageBitmap,
                targetLanguage = languageOption,
                cachedPageText = offlineText,
                isOnline = isOnline.value
            ).fold(
                onSuccess = { spokenText ->
                    audioTextCache[cacheKey] = spokenText
                    _audioPrepState.value = AudioPrepUiState.Ready(
                        pageIndex = pageIndex,
                        text = spokenText,
                        languageTag = languageOption.tag
                    )
                },
                onFailure = { err ->
                    _audioPrepState.value = AudioPrepUiState.Error(
                        err.localizedMessage ?: "Could not prepare audio for page ${pageIndex + 1}."
                    )
                }
            )
        }
    }

    fun prewarmPageAudio(
        bookId: String,
        pageIndex: Int,
        pageBitmap: Bitmap,
        languageTag: String = preferredLanguageTag.value
    ) {
        val cacheKey = "$bookId:$pageIndex:${languageTag.lowercase()}"
        if (audioTextCache.containsKey(cacheKey)) return
        // Only prewarm locally for default language to preserve cloud AI quota
        if (!languageTag.equals("en", ignoreCase = true)) return
        viewModelScope.launch {
            val languageOption = WorldwideLanguages.findByTag(languageTag)
            val pdfFile = getLocalPdfFile(bookId).takeIf { it.exists() }
            val offlineText = offlineStore.readCachedPageText(currentUserId, bookId, pageIndex)
            aiService.extractPageTextForAudio(
                pdfFile = pdfFile,
                pageIndex = pageIndex,
                pageBitmap = pageBitmap,
                targetLanguage = languageOption,
                cachedPageText = offlineText,
                isOnline = isOnline.value
            ).onSuccess { spokenText ->
                audioTextCache[cacheKey] = spokenText
            }
        }
    }

    suspend fun getOrExtractPageWords(
        bookId: String,
        pageIndex: Int,
        pageBitmap: Bitmap
    ): List<PageWordToken> {
        val cacheKey = "$bookId:$pageIndex"
        pageWordsCache[cacheKey]?.let { return it }
        val extracted = LocalPdfTextExtractor.extractWordTokens(pageBitmap)
        if (extracted.isNotEmpty()) {
            pageWordsCache[cacheKey] = extracted
        }
        return extracted
    }

    fun loadPageLines(
        bookId: String,
        pageIndex: Int,
        pageBitmap: Bitmap,
        forceRefresh: Boolean = false
    ) {
        val cacheKey = "$bookId:$pageIndex"
        if (!forceRefresh) {
            val cached = pageLinesCache[cacheKey]
            val cachedBounds = pageLineBoundsCache[cacheKey].orEmpty()
            if (cached != null) {
                _pageLinesState.value = PageLinesUiState.Success(pageIndex, cached, cachedBounds)
                return
            }
        }
        loadLinesJob?.cancel()
        loadLinesJob = viewModelScope.launch {
            _pageLinesState.value = PageLinesUiState.Loading
            _lineTranslationState.value = LineTranslationUiState.Idle
            val pdfFile = getLocalPdfFile(bookId).takeIf { it.exists() }
            aiService.extractPageLines(
                pdfFile = pdfFile,
                pageIndex = pageIndex,
                pageBitmap = pageBitmap,
                isOnline = isOnline.value
            ).fold(
                onSuccess = { extracted ->
                    val lines = extracted.map { it.text }
                    val bounds = extracted.map { it.topFraction to it.bottomFraction }
                    pageLinesCache[cacheKey] = lines
                    pageLineBoundsCache[cacheKey] = bounds
                    _pageLinesState.value = PageLinesUiState.Success(pageIndex, lines, bounds)
                },
                onFailure = { err ->
                    _pageLinesState.value = PageLinesUiState.Error(
                        err.localizedMessage ?: "Could not extract lines on page ${pageIndex + 1}."
                    )
                }
            )
        }
    }

    fun translateSelectedLines(
        lines: List<String>,
        languageTag: String = preferredLanguageTag.value
    ) {
        if (lines.isEmpty()) return
        viewModelScope.launch {
            _lineTranslationState.value = LineTranslationUiState.Loading
            val targetLanguage = WorldwideLanguages.findByTag(languageTag)
            aiService.translateLines(
                lines = lines,
                targetLanguage = targetLanguage,
                isOnline = isOnline.value
            ).fold(
                onSuccess = { translated ->
                    _lineTranslationState.value = LineTranslationUiState.Success(
                        translatedText = translated,
                        languageTag = targetLanguage.tag
                    )
                },
                onFailure = { err ->
                    _lineTranslationState.value = LineTranslationUiState.Error(
                        err.localizedMessage ?: "Translation failed."
                    )
                }
            )
        }
    }

    fun clearLineTranslation() {
        _lineTranslationState.value = LineTranslationUiState.Idle
    }

    fun setPreferredLanguage(tag: String) {
        val normalized = WorldwideLanguages.findByTag(tag).tag
        updatePreferences(preferredLanguageTag = normalized)
    }

    fun setReaderViewMode(mode: ReaderViewMode) {
        updatePreferences(readerViewMode = mode)
    }

    fun setReaderTheme(mode: ReaderThemeMode) {
        updatePreferences(readerTheme = mode)
    }

    fun setAppFontStyle(style: AppFontStyle) {
        viewModelScope.launch {
            themeStore.setAppFontStyle(style)
        }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch {
            themeStore.setFontScale(scale)
        }
    }

    fun importPdf(uri: Uri) {
        if (_isImporting.value) return
        viewModelScope.launch {
            _isImporting.value = true
            val bookId = "bk_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val importResult = pdfStorage.importPdfFromUri(currentUserId, bookId, uri)
            importResult.fold(
                onSuccess = { imported ->
                    val spineColor = BookSpinePalette[kotlin.math.abs(imported.title.hashCode()) % BookSpinePalette.size]
                    val saveResult = repository.addBook(
                        userId = currentUserId,
                        bookId = imported.bookId,
                        title = imported.title,
                        author = imported.author,
                        pageCount = imported.pageCount,
                        coverColorHex = spineColor,
                        fileName = imported.fileName,
                        fileSizeBytes = imported.fileSizeBytes
                    )
                    saveResult.fold(
                        onSuccess = {
                            _uiMessages.tryEmit("Added \"${imported.title}\" (${imported.pageCount} pages)")
                        },
                        onFailure = { err ->
                            pdfStorage.deleteLocalBookFiles(currentUserId, bookId)
                            _uiMessages.tryEmit(err.localizedMessage ?: "Failed to save book to cloud")
                        }
                    )
                },
                onFailure = { err ->
                    _uiMessages.tryEmit(err.localizedMessage ?: "Could not import PDF file")
                }
            )
            _isImporting.value = false
        }
    }

    fun relinkPdf(bookId: String, uri: Uri, markOfflineAfterLink: Boolean = false) {
        if (_isImporting.value) return
        viewModelScope.launch {
            _isImporting.value = true
            val importResult = pdfStorage.importPdfFromUri(currentUserId, bookId, uri)
            importResult.fold(
                onSuccess = { imported ->
                    repository.updateBookFileMetadata(
                        userId = currentUserId,
                        bookId = bookId,
                        pageCount = imported.pageCount,
                        fileName = imported.fileName,
                        fileSizeBytes = imported.fileSizeBytes
                    ).fold(
                        onSuccess = {
                            if (markOfflineAfterLink) {
                                val existingBook = (booksState.value as? UiState.Success)?.data
                                    ?.firstOrNull { it.id == bookId }
                                    ?: BookItem(
                                        id = bookId,
                                        userId = currentUserId,
                                        title = imported.title,
                                        author = imported.author,
                                        pageCount = imported.pageCount.toLong(),
                                        fileName = imported.fileName,
                                        fileSizeBytes = imported.fileSizeBytes
                                    )
                                setOfflineAccess(existingBook.copy(pageCount = imported.pageCount.toLong()), true)
                            } else {
                                _uiMessages.tryEmit("PDF re-linked and ready to read")
                            }
                        },
                        onFailure = { err -> _uiMessages.tryEmit(err.localizedMessage ?: "Failed to update book metadata") }
                    )
                },
                onFailure = { err ->
                    _uiMessages.tryEmit(err.localizedMessage ?: "Could not open selected PDF")
                }
            )
            _isImporting.value = false
        }
    }

    fun loadSampleBook() {
        if (_isImporting.value) return
        viewModelScope.launch {
            _isImporting.value = true
            val bookId = "bk_sample_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            pdfStorage.generateSamplePdfBook(currentUserId, bookId).fold(
                onSuccess = { imported ->
                    repository.addBook(
                        userId = currentUserId,
                        bookId = imported.bookId,
                        title = imported.title,
                        author = imported.author,
                        pageCount = imported.pageCount,
                        coverColorHex = BookSpinePalette[0],
                        fileName = imported.fileName,
                        fileSizeBytes = imported.fileSizeBytes
                    ).fold(
                        onSuccess = { _uiMessages.tryEmit("Sample PDF added to your shelf") },
                        onFailure = { err ->
                            pdfStorage.deleteLocalBookFiles(currentUserId, bookId)
                            _uiMessages.tryEmit(err.localizedMessage ?: "Failed to save sample book")
                        }
                    )
                },
                onFailure = { err ->
                    _uiMessages.tryEmit(err.localizedMessage ?: "Failed to generate sample PDF")
                }
            )
            _isImporting.value = false
        }
    }

    fun saveReadingProgress(book: BookItem, newPageIndex: Int, pagesTurnedDelta: Int) {
        viewModelScope.launch {
            val maxPageIdx = (book.totalPagesInt - 1).coerceAtLeast(0)
            val safePage = newPageIndex.coerceIn(0, maxPageIdx)
            val isCompleted = safePage >= maxPageIdx
            val nextCategory = when {
                isCompleted -> BookCategory.FINISHED
                book.resolvedCategory == BookCategory.WISHLIST && safePage > 0 -> BookCategory.READING
                else -> book.resolvedCategory
            }
            offlineStore.updateOfflineProgress(
                userId = currentUserId,
                bookId = book.id,
                currentPage = safePage,
                completed = isCompleted,
                category = nextCategory
            )
            syncService.recordAndSyncBookProgress(
                book = book,
                newPageIndex = newPageIndex,
                pagesTurnedDelta = pagesTurnedDelta
            )
        }
    }

    fun logReadingMinutes(minutesDelta: Int) {
        if (minutesDelta <= 0) return
        viewModelScope.launch {
            syncService.recordAndSyncReadingMinutes(minutesDelta)
        }
    }

    fun syncNow(silent: Boolean = false) {
        viewModelScope.launch {
            syncService.syncNow(reason = if (silent) "resume" else "manual").fold(
                onSuccess = { synced ->
                    if (!silent) {
                        val msg = synced.message ?: "Progress & streak synced across devices"
                        _uiMessages.tryEmit(msg)
                    }
                },
                onFailure = { err ->
                    if (!silent) {
                        _uiMessages.tryEmit(err.localizedMessage ?: "Cloud sync paused — queued locally")
                    }
                }
            )
        }
    }

    fun updateDailyGoalMinutes(targetMinutes: Int, notifyUser: Boolean = true) {
        val safeTarget = targetMinutes.coerceIn(5, 600)
        viewModelScope.launch {
            repository.updateDailyGoalMinutes(
                userId = currentUserId,
                dailyGoalMinutes = safeTarget
            ).fold(
                onSuccess = {
                    syncService.syncNow(reason = "goal_updated")
                    if (notifyUser) {
                        _uiMessages.tryEmit("Daily reading goal set to $safeTarget min/day")
                    }
                },
                onFailure = { err ->
                    _uiMessages.tryEmit(err.localizedMessage ?: "Could not update daily reading goal")
                }
            )
        }
    }

    fun toggleFavorite(book: BookItem) {
        viewModelScope.launch {
            repository.toggleFavorite(currentUserId, book.id, !book.favorite).onFailure { err ->
                _uiMessages.tryEmit(err.localizedMessage ?: "Could not update favorite")
            }
        }
    }

    fun toggleArchive(book: BookItem) {
        val nextArchived = !book.archived
        viewModelScope.launch {
            repository.toggleArchive(currentUserId, book.id, nextArchived).fold(
                onSuccess = {
                    _uiMessages.tryEmit(
                        if (nextArchived) "Moved \"${book.title}\" to Archive"
                        else "Restored \"${book.title}\" to Bookshelf"
                    )
                },
                onFailure = { err ->
                    _uiMessages.tryEmit(err.localizedMessage ?: "Could not update archive status")
                }
            )
        }
    }

    fun updateBookCategory(book: BookItem, category: BookCategory) {
        viewModelScope.launch {
            repository.updateBookCategory(currentUserId, book.id, category).fold(
                onSuccess = {
                    _uiMessages.tryEmit("Tagged \"${book.title}\" as ${category.label}")
                },
                onFailure = { err ->
                    _uiMessages.tryEmit(err.localizedMessage ?: "Could not update category")
                }
            )
        }
    }

    fun addWishlistBook(title: String, author: String) {
        val cleanTitle = title.trim().take(200)
        if (cleanTitle.isEmpty()) return
        val cleanAuthor = author.trim().take(120).ifBlank { "Unknown Author" }
        viewModelScope.launch {
            val bookId = "bk_wish_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val spineColor = BookSpinePalette[kotlin.math.abs(cleanTitle.hashCode()) % BookSpinePalette.size]
            repository.addBook(
                userId = currentUserId,
                bookId = bookId,
                title = cleanTitle,
                author = cleanAuthor,
                pageCount = 1,
                coverColorHex = spineColor,
                fileName = "wishlist.pdf",
                fileSizeBytes = 0L,
                category = BookCategory.WISHLIST
            ).fold(
                onSuccess = { _uiMessages.tryEmit("Added \"$cleanTitle\" to Wishlist") },
                onFailure = { err -> _uiMessages.tryEmit(err.localizedMessage ?: "Could not add book to Wishlist") }
            )
        }
    }

    fun updateBookDetails(bookId: String, title: String, author: String) {
        viewModelScope.launch {
            repository.updateBookDetails(currentUserId, bookId, title, author).fold(
                onSuccess = { _uiMessages.tryEmit("Book details updated") },
                onFailure = { err -> _uiMessages.tryEmit(err.localizedMessage ?: "Update failed") }
            )
        }
    }

    fun deleteBook(bookId: String) {
        viewModelScope.launch {
            repository.deleteBook(currentUserId, bookId).fold(
                onSuccess = {
                    pdfStorage.deleteLocalBookFiles(currentUserId, bookId)
                    offlineStore.removeOfflineBook(currentUserId, bookId)
                    _uiMessages.tryEmit("Removed book from shelf")
                },
                onFailure = { err -> _uiMessages.tryEmit(err.localizedMessage ?: "Delete failed") }
            )
        }
    }

    fun addBookmark(book: BookItem, pageIndex: Int, note: String?) {
        viewModelScope.launch {
            repository.addBookmark(
                userId = currentUserId,
                bookId = book.id,
                bookTitle = book.title,
                pageIndex = pageIndex,
                note = note
            ).fold(
                onSuccess = { _uiMessages.tryEmit("Bookmarked page ${pageIndex + 1}") },
                onFailure = { err -> _uiMessages.tryEmit(err.localizedMessage ?: "Could not save bookmark") }
            )
        }
    }

    fun deleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            repository.deleteBookmark(currentUserId, bookmarkId).fold(
                onSuccess = { _uiMessages.tryEmit("Bookmark removed") },
                onFailure = { err -> _uiMessages.tryEmit(err.localizedMessage ?: "Could not remove bookmark") }
            )
        }
    }

    fun updatePreferences(
        dailyGoalPages: Int = userProfile.value?.dailyGoalPages?.toInt() ?: 20,
        dailyGoalMinutes: Int = userProfile.value?.dailyGoalMinutes?.toInt()?.coerceIn(1, 600) ?: 30,
        reminderEnabled: Boolean = userProfile.value?.reminderEnabled ?: false,
        reminderHour: Int = userProfile.value?.reminderHour?.toInt() ?: 20,
        reminderMinute: Int = userProfile.value?.reminderMinute?.toInt() ?: 0,
        appTheme: AppThemeMode = userProfile.value?.parsedAppTheme ?: AppThemeMode.SYSTEM,
        readerTheme: ReaderThemeMode = userProfile.value?.parsedReaderTheme ?: ReaderThemeMode.LIGHT,
        preferredLanguageTag: String = this.preferredLanguageTag.value,
        readerViewMode: ReaderViewMode = this.readerViewMode.value
    ) {
        viewModelScope.launch {
            themeStore.setAppTheme(appTheme)
            themeStore.setReaderTheme(readerTheme)
            themeStore.setPreferredLanguageTag(preferredLanguageTag)
            themeStore.setReaderViewMode(readerViewMode)
            repository.updatePreferences(
                userId = currentUserId,
                dailyGoalPages = dailyGoalPages,
                dailyGoalMinutes = dailyGoalMinutes,
                reminderEnabled = reminderEnabled,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                appTheme = appTheme,
                readerTheme = readerTheme,
                preferredLanguageTag = preferredLanguageTag,
                readerViewMode = readerViewMode
            ).fold(
                onSuccess = { syncService.syncNow(reason = "preferences_updated") },
                onFailure = { err -> _uiMessages.tryEmit(err.localizedMessage ?: "Could not sync settings") }
            )
        }
    }

    private fun unwrapRepositoryErrorOrRethrow(error: Throwable, op: String): String {
        if (error is CancellationException) throw error
        Log.w(TAG, "Error in $op", error)
        return error.localizedMessage ?: "Unable to load library"
    }

    companion object {
        private const val TAG = "BookshelfVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L

        fun applyFilterAndSort(
            books: List<BookItem>,
            query: String,
            filter: BookshelfFilter,
            sort: BookshelfSort
        ): List<BookItem> {
            val trimmed = query.trim().lowercase()
            val searched = if (trimmed.isEmpty()) books else {
                val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
                books.filter { book ->
                    val titleLower = book.title.lowercase()
                    val authorLower = book.author.lowercase()
                    titleLower.contains(trimmed) ||
                        authorLower.contains(trimmed) ||
                        (tokens.size > 1 && tokens.all { token ->
                            titleLower.contains(token) || authorLower.contains(token)
                        })
                }
            }
            val filtered = when (filter) {
                BookshelfFilter.ALL -> searched.filter { !it.archived }
                BookshelfFilter.READING -> searched.filter {
                    !it.archived && it.resolvedCategory == BookCategory.READING
                }
                BookshelfFilter.COMPLETED -> searched.filter {
                    !it.archived && (it.resolvedCategory == BookCategory.FINISHED || it.completed)
                }
                BookshelfFilter.WISHLIST -> searched.filter {
                    !it.archived && it.resolvedCategory == BookCategory.WISHLIST
                }
                BookshelfFilter.FAVORITES -> searched.filter { !it.archived && it.favorite }
                BookshelfFilter.UNREAD -> searched.filter { !it.archived && !it.completed && it.currentPageInt == 0 }
                BookshelfFilter.ARCHIVED -> searched.filter { it.archived }
            }
            return when (sort) {
                BookshelfSort.RECENT -> filtered.sortedWith(
                    compareByDescending<BookItem> {
                        it.lastReadAt?.seconds ?: it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L
                    }.thenBy { it.title.lowercase() }
                )
                BookshelfSort.TITLE -> filtered.sortedBy { it.title.lowercase() }
                BookshelfSort.PROGRESS -> filtered.sortedWith(
                    compareByDescending<BookItem> { it.progressFraction }
                        .thenBy { it.title.lowercase() }
                )
            }
        }

        fun sortCategoryFilters(
            filters: List<BookshelfFilter>,
            books: List<BookItem>,
            sort: BookshelfSort
        ): List<BookshelfFilter> {
            val activeBooks = books.filter { !it.archived }
            val pinnedAll = filters.filter { it == BookshelfFilter.ALL }
            val sortable = filters.filter { it != BookshelfFilter.ALL }
            val sorted = when (sort) {
                BookshelfSort.RECENT -> sortable.sortedWith(
                    compareByDescending<BookshelfFilter> { filter ->
                        val matching = applyFilterAndSort(activeBooks, "", filter, BookshelfSort.RECENT)
                        matching.maxOfOrNull {
                            it.lastReadAt?.seconds ?: it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L
                        } ?: -1L
                    }.thenBy { filters.indexOf(it) }
                )
                BookshelfSort.TITLE -> sortable.sortedBy { it.label.lowercase() }
                BookshelfSort.PROGRESS -> sortable.sortedWith(
                    compareByDescending<BookshelfFilter> { filter ->
                        val matching = applyFilterAndSort(activeBooks, "", filter, BookshelfSort.PROGRESS)
                        if (matching.isEmpty()) -1.0 else matching.map { it.progressFraction.toDouble() }.average()
                    }.thenByDescending { filter ->
                        applyFilterAndSort(activeBooks, "", filter, BookshelfSort.PROGRESS).size
                    }.thenBy { it.label.lowercase() }
                )
            }
            return pinnedAll + sorted
        }
    }
}
