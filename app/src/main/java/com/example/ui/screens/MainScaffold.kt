package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.ai.BookAiService
import com.example.data.model.AppFontStyle
import com.example.data.model.BookItem
import com.example.data.model.ReaderThemeMode
import com.example.data.model.UiState
import com.example.data.model.WorldwideLanguages
import com.example.data.offline.OfflineLibraryState
import com.example.data.offline.OfflineLibraryStore
import com.example.data.pdf.PdfStorageManager
import com.example.data.repository.BookshelfRepository
import com.example.data.repository.ThemePreferencesStore
import com.example.data.sync.ReadingSyncUiState
import com.example.data.sync.SyncHealth
import com.example.ui.components.WorldwideLanguageSheet
import com.example.ui.theme.GlassmorphicBackdrop
import com.example.ui.theme.NavBarActiveHalo
import com.example.ui.theme.NavBarActiveTint
import com.example.ui.theme.NavBarInactiveTint
import com.example.ui.theme.NavBarMidnightBorder
import com.example.ui.theme.NavBarMidnightBottom
import com.example.ui.theme.NavBarMidnightTop
import com.example.ui.theme.OrbGlowBottom
import com.example.ui.theme.OrbGlowTop
import com.example.ui.theme.ReaderInkDark
import com.example.ui.theme.ReaderInkLight
import com.example.ui.theme.ReaderInkSepia
import com.example.ui.theme.ReaderPaperDark
import com.example.ui.theme.ReaderPaperLight
import com.example.ui.theme.ReaderPaperSepia
import com.example.ui.theme.glassBorderBrush
import com.example.ui.theme.glassCardBrush
import com.example.ui.theme.glassPillSurfaceColor
import com.example.ui.theme.isAppDarkTheme
import com.example.ui.theme.previewFontFamilyForStyle
import com.example.ui.viewmodel.BookshelfViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class LibraryTab(val labelRes: Int) {
    BOOKSHELF(R.string.nav_bookshelf),
    DASHBOARD(R.string.nav_dashboard),
    BOOKMARKS(R.string.nav_bookmarks),
    CATEGORIES(R.string.nav_categories)
}

private enum class BookOpenMode {
    READ,
    PLAY
}

private data class BookOpenSession(
    val book: BookItem,
    val mode: BookOpenMode,
    val initialPageOverride: Int? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainLibraryRoot(
    currentUserId: String,
    themeStore: ThemePreferencesStore
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: BookshelfViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                BookshelfViewModel(
                    appContext = app.applicationContext,
                    repository = BookshelfRepository(app),
                    pdfStorage = PdfStorageManager(app),
                    themeStore = themeStore,
                    currentUserId = currentUserId,
                    aiService = BookAiService(app)
                )
            }
        }
    )

    val snackbarHostState = remember { SnackbarHostState() }
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val readingStreak by viewModel.readingStreakState.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val booksUiState by viewModel.booksState.collectAsStateWithLifecycle()
    val offlineLibraryState by viewModel.offlineLibraryState.collectAsStateWithLifecycle()
    val offlinePreparingIds by viewModel.offlinePreparingIds.collectAsStateWithLifecycle()
    val preferredLanguageTag by viewModel.preferredLanguageTag.collectAsStateWithLifecycle()
    val activeReaderTheme by viewModel.readerTheme.collectAsStateWithLifecycle()
    val activeFontStyle by viewModel.appFontStyle.collectAsStateWithLifecycle()
    val activeFontScale by viewModel.fontScale.collectAsStateWithLifecycle()
    val activeLanguage = remember(preferredLanguageTag) {
        WorldwideLanguages.findByTag(preferredLanguageTag)
    }

    var selectedTab by remember { mutableStateOf(LibraryTab.BOOKSHELF) }
    var activeBookSession by remember { mutableStateOf<BookOpenSession?>(null) }
    var offlineBlockedBook by remember { mutableStateOf<BookItem?>(null) }
    var pendingOfflineLinkBookId by remember { mutableStateOf<String?>(null) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.syncNow(silent = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var lastBackPressedMillis by remember { mutableLongStateOf(0L) }
    var showExitPrompt by remember { mutableStateOf(false) }

    LaunchedEffect(showExitPrompt) {
        if (showExitPrompt) {
            delay(2000L)
            showExitPrompt = false
        }
    }

    BackHandler(
        enabled = activeBookSession == null &&
            offlineBlockedBook == null &&
            !showLanguageSheet &&
            !showProfileSheet
    ) {
        if (selectedTab != LibraryTab.BOOKSHELF) {
            selectedTab = LibraryTab.BOOKSHELF
        } else {
            val now = System.currentTimeMillis()
            if (shouldExitOnDoubleBack(lastBackPressedMillis, now)) {
                showExitPrompt = false
                context.findActivity()?.finish()
            } else {
                lastBackPressedMillis = now
                showExitPrompt = true
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importPdf(uri)
        }
    }

    val offlineLinkPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val targetId = pendingOfflineLinkBookId
        pendingOfflineLinkBookId = null
        if (uri != null && !targetId.isNullOrBlank()) {
            viewModel.relinkPdf(targetId, uri, markOfflineAfterLink = true)
        }
    }

    val openPdfPicker: () -> Unit = {
        pdfPickerLauncher.launch(arrayOf("application/pdf"))
    }

    val openBookSession: (BookItem, BookOpenMode, Int?) -> Unit = { book, mode, pageOverride ->
        if (!isOnline && book.id !in offlineLibraryState.offlineBookIds) {
            offlineBlockedBook = book
        } else {
            activeBookSession = BookOpenSession(
                book = book,
                mode = mode,
                initialPageOverride = pageOverride
            )
        }
    }

    val currentSession = activeBookSession
    if (currentSession != null) {
        when (currentSession.mode) {
            BookOpenMode.READ -> {
                PdfReaderScreen(
                    book = currentSession.book,
                    initialPageOverride = currentSession.initialPageOverride,
                    viewModel = viewModel,
                    onClose = { activeBookSession = null },
                    onSwitchToPlay = { pageIdx ->
                        activeBookSession = currentSession.copy(
                            mode = BookOpenMode.PLAY,
                            initialPageOverride = pageIdx
                        )
                    },
                    onOpenLanguagePicker = { showLanguageSheet = true }
                )
            }
            BookOpenMode.PLAY -> {
                BookAudioPlayScreen(
                    book = currentSession.book,
                    initialPageOverride = currentSession.initialPageOverride,
                    viewModel = viewModel,
                    onSwitchToRead = { pageIdx ->
                        activeBookSession = currentSession.copy(
                            mode = BookOpenMode.READ,
                            initialPageOverride = pageIdx
                        )
                    },
                    onClose = { activeBookSession = null },
                    onOpenLanguagePicker = { showLanguageSheet = true }
                )
            }
        }
    } else {
        val baseBackground = MaterialTheme.colorScheme.background
        val isDarkCanvas = baseBackground.luminance() <= 0.5f
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            GlassmorphicBackdrop(isDark = isDarkCanvas)
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.statusBars,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    if (selectedTab != LibraryTab.BOOKSHELF) {
                        CenterAlignedTopAppBar(
                            navigationIcon = {
                                Surface(
                                    shape = CircleShape,
                                    color = glassPillSurfaceColor(isDarkCanvas),
                                    border = BorderStroke(1.dp, glassBorderBrush(isDarkCanvas)),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .padding(start = 12.dp)
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .clickable { selectedTab = LibraryTab.BOOKSHELF }
                                        .testTag("secondary_back_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = "Back to Library",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            },
                            title = {
                                Text(
                                    text = when (selectedTab) {
                                        LibraryTab.BOOKSHELF -> stringResource(R.string.app_name)
                                        LibraryTab.DASHBOARD -> "Reading Progress"
                                        LibraryTab.BOOKMARKS -> "Saved Bookmarks"
                                        LibraryTab.CATEGORIES -> "Shelf Categories"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            },
                            actions = {},
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = Color.Transparent
                            )
                        )
                    }
                },
                floatingActionButton = {
                    if (selectedTab == LibraryTab.BOOKSHELF && useNavigationRail) {
                        FloatingActionButton(
                            onClick = openPdfPicker,
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(bottom = 12.dp)
                                .testTag("upload_pdf_fab")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.upload_pdf))
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useNavigationRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.68f),
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                LibraryTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { selectedTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                    slideInVertically(animationSpec = tween(220)) { it / 28 })
                                    .togetherWith(fadeOut(animationSpec = tween(140)))
                            },
                            label = "library_tab_transition",
                            modifier = Modifier.weight(1f)
                        ) { tab ->
                            when (tab) {
                                LibraryTab.BOOKSHELF -> BookshelfScreen(
                                    viewModel = viewModel,
                                    onOpenProfile = { showProfileSheet = true },
                                    onOpenLanguagePicker = { showLanguageSheet = true },
                                    onOpenDashboard = { selectedTab = LibraryTab.DASHBOARD },
                                    onOpenCategories = { selectedTab = LibraryTab.CATEGORIES },
                                    onOpenBookRead = { book -> openBookSession(book, BookOpenMode.READ, null) },
                                    onOpenBookPlay = { book -> openBookSession(book, BookOpenMode.PLAY, null) },
                                    onRequestUploadPdf = openPdfPicker,
                                    modifier = Modifier.fillMaxSize()
                                )
                                LibraryTab.DASHBOARD -> DashboardScreen(
                                    viewModel = viewModel,
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    onOpenLanguagePicker = { showLanguageSheet = true },
                                    modifier = Modifier.fillMaxSize()
                                )
                                LibraryTab.BOOKMARKS -> BookmarksScreen(
                                    viewModel = viewModel,
                                    onOpenBookmark = { book, page -> openBookSession(book, BookOpenMode.READ, page) },
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                                LibraryTab.CATEGORIES -> ShelfCategoriesScreen(
                                    viewModel = viewModel,
                                    onOpenBookshelf = { selectedTab = LibraryTab.BOOKSHELF },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    // 5-Slot Frosted Bottom Bar with Glowing Center + Orb
                    if (!useNavigationRail) {
                        FloatingCapsuleNavBar(
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it },
                            onUploadPdf = openPdfPicker,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    // Branded "Tap back again to exit FavBooks" floating pill with FavBooks logo
                    AnimatedVisibility(
                        visible = showExitPrompt,
                        enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                        exit = fadeOut(tween(180)) + slideOutVertically { it / 2 },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(
                                start = 20.dp,
                                end = 20.dp,
                                bottom = if (useNavigationRail) 28.dp else 108.dp
                            )
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xFFEFEDFB).copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, glassBorderBrush(isDark = false)),
                            shadowElevation = 4.dp,
                            modifier = Modifier.testTag("double_back_exit_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_open_splash_logo),
                                    contentDescription = "FavBooks Logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .height(26.dp)
                                        .width(34.dp)
                                )
                                Text(
                                    text = "Tap back again to exit FavBooks",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF1A2B40),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLanguageSheet) {
        WorldwideLanguageSheet(
            selectedLanguageTag = activeLanguage.tag,
            onSelectLanguage = { chosen ->
                viewModel.setPreferredLanguage(chosen.tag)
            },
            onDismiss = { showLanguageSheet = false }
        )
    }

    if (showProfileSheet) {
        val settingsBooks = remember(booksUiState, offlineLibraryState) {
            val loaded = (booksUiState as? UiState.Success)?.data.orEmpty()
            loaded.filter { !it.archived || it.id in offlineLibraryState.offlineBookIds }
        }
        ProfileSettingsSheet(
            currentName = profile?.displayName ?: "Reader",
            totalPagesRead = profile?.totalPagesRead?.toInt() ?: 0,
            streakDays = readingStreak.currentStreakDays,
            syncState = syncState,
            activeLanguageName = activeLanguage.displayName,
            activeReaderTheme = activeReaderTheme,
            activeFontStyle = activeFontStyle,
            activeFontScale = activeFontScale,
            books = settingsBooks,
            offlineLibraryState = offlineLibraryState,
            offlinePreparingIds = offlinePreparingIds,
            isOnline = isOnline,
            hasLocalPdf = { bookId -> viewModel.hasLocalPdf(bookId) },
            onToggleBookOffline = { book, enabled ->
                if (!enabled) {
                    viewModel.setOfflineAccess(book, false)
                } else if (viewModel.hasLocalPdf(book.id)) {
                    viewModel.setOfflineAccess(book, true)
                } else {
                    pendingOfflineLinkBookId = book.id
                    offlineLinkPdfLauncher.launch(arrayOf("application/pdf"))
                }
            },
            onSaveName = { updatedName ->
                viewModel.updateDisplayName(updatedName)
                showProfileSheet = false
            },
            onOpenLanguagePicker = {
                showProfileSheet = false
                showLanguageSheet = true
            },
            onSelectReaderTheme = { mode ->
                viewModel.setReaderTheme(mode)
            },
            onSelectFontStyle = { style ->
                viewModel.setAppFontStyle(style)
            },
            onSelectFontScale = { scale ->
                viewModel.setFontScale(scale)
            },
            onDismiss = { showProfileSheet = false }
        )
    }

    offlineBlockedBook?.let { blocked ->
        AlertDialog(
            onDismissRequest = { offlineBlockedBook = null },
            icon = {
                Icon(
                    imageVector = Icons.Filled.OfflinePin,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Offline Access Required") },
            text = {
                Text(
                    "\"${blocked.title}\" is not marked for offline access. Connect to the internet, or enable Offline Access for this book in Settings."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        offlineBlockedBook = null
                        showProfileSheet = true
                    },
                    modifier = Modifier.testTag("offline_blocked_open_settings_button")
                ) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { offlineBlockedBook = null }) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("offline_blocked_dialog")
        )
    }
}

@Composable
private fun FloatingCapsuleNavBar(
    selectedTab: LibraryTab,
    onSelectTab: (LibraryTab) -> Unit,
    onUploadPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTint = Color.White
    val inactiveTint = NavBarInactiveTint.copy(alpha = 0.84f)
    val pillHalo = NavBarActiveHalo
    val barShape = RoundedCornerShape(34.dp)

    val orbInteraction = remember { MutableInteractionSource() }
    val orbPressed by orbInteraction.collectIsPressedAsState()
    val orbPressScale by animateFloatAsState(
        targetValue = if (orbPressed) 0.90f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "orb_press_scale"
    )
    val pulseTransition = rememberInfiniteTransition(label = "orb_pulse")
    val orbHaloAlpha by pulseTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.52f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_halo_alpha"
    )

    val navGlassRim = remember {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.44f),
                Color(0xFF7C73FF).copy(alpha = 0.54f),
                Color(0xFF38BDF8).copy(alpha = 0.34f),
                Color.White.copy(alpha = 0.16f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = barShape,
            color = Color.Transparent,
            shadowElevation = 14.dp,
            border = BorderStroke(1.2.dp, navGlassRim),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("floating_bottom_nav_capsule")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF141A3D).copy(alpha = 0.95f),
                                NavBarMidnightTop.copy(alpha = 0.96f),
                                Color(0xFF0A0D22).copy(alpha = 0.98f)
                            )
                        )
                    )
            ) {
                // Subtle top inner glass specular highlight along the floating dock
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.38f),
                                    Color(0xFF93C5FD).copy(alpha = 0.42f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavSlotItem(
                        tab = LibraryTab.BOOKSHELF,
                        selected = selectedTab == LibraryTab.BOOKSHELF,
                        activeColor = activeTint,
                        inactiveColor = inactiveTint,
                        haloColor = pillHalo,
                        onClick = { onSelectTab(LibraryTab.BOOKSHELF) },
                        modifier = Modifier.weight(1f)
                    )
                    NavSlotItem(
                        tab = LibraryTab.DASHBOARD,
                        selected = selectedTab == LibraryTab.DASHBOARD,
                        activeColor = activeTint,
                        inactiveColor = inactiveTint,
                        haloColor = pillHalo,
                        onClick = { onSelectTab(LibraryTab.DASHBOARD) },
                        modifier = Modifier.weight(1f)
                    )
                    // Center Jewel + Orb aligned inline with all 4 navigation buttons
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Outer breathing violet-cyan aura ring
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFF8C82FF).copy(alpha = orbHaloAlpha),
                                            Color(0xFF38BDF8).copy(alpha = orbHaloAlpha * 0.45f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            shadowElevation = 10.dp,
                            border = BorderStroke(
                                1.6.dp,
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.96f),
                                        Color(0xFFC4B5FD).copy(alpha = 0.65f)
                                    )
                                )
                            ),
                            modifier = Modifier
                                .size(50.dp)
                                .scale(orbPressScale)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = orbInteraction,
                                    indication = null,
                                    onClick = onUploadPdf
                                )
                                .testTag("upload_pdf_fab")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                Color(0xFFA79FFF),
                                                OrbGlowTop,
                                                OrbGlowBottom
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Import PDF / Add Book",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                    NavSlotItem(
                        tab = LibraryTab.BOOKMARKS,
                        selected = selectedTab == LibraryTab.BOOKMARKS,
                        activeColor = activeTint,
                        inactiveColor = inactiveTint,
                        haloColor = pillHalo,
                        onClick = { onSelectTab(LibraryTab.BOOKMARKS) },
                        modifier = Modifier.weight(1f)
                    )
                    NavSlotItem(
                        tab = LibraryTab.CATEGORIES,
                        selected = selectedTab == LibraryTab.CATEGORIES,
                        activeColor = activeTint,
                        inactiveColor = inactiveTint,
                        haloColor = pillHalo,
                        onClick = { onSelectTab(LibraryTab.CATEGORIES) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NavSlotItem(
    tab: LibraryTab,
    selected: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    haloColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedTint by animateColorAsState(
        targetValue = if (selected) activeColor else inactiveColor,
        animationSpec = tween(durationMillis = 220),
        label = "tab_tint_${tab.name}"
    )
    val haloScale by animateFloatAsState(
        targetValue = if (selected) 1.0f else 0.86f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tab_halo_scale_${tab.name}"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1.0f,
        animationSpec = spring(
            dampingRatio = 0.58f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tab_icon_scale_${tab.name}"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp)
            .testTag("nav_tab_${tab.name.lowercase()}")
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            border = if (selected) {
                BorderStroke(
                    1.dp,
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.45f),
                            Color(0xFF8C9EFF).copy(alpha = 0.25f)
                        )
                    )
                )
            } else null,
            modifier = Modifier
                .width(52.dp)
                .height(33.dp)
                .scale(haloScale)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (selected) {
                            Modifier.background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF7C73FF).copy(alpha = 0.46f),
                                        haloColor.copy(alpha = 0.78f),
                                        Color(0xFF38BDF8).copy(alpha = 0.26f)
                                    )
                                )
                            )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tabIcon(tab, selected),
                    contentDescription = stringResource(tab.labelRes),
                    tint = if (selected) Color(0xFFDDD9FF) else animatedTint,
                    modifier = Modifier
                        .size(21.dp)
                        .scale(iconScale)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = stringResource(tab.labelRes),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = animatedTint,
            textAlign = TextAlign.Center,
            softWrap = false,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LanguageBadgeChip(
    languageTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isAppDarkTheme()
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = glassPillSurfaceColor(isDark),
        border = BorderStroke(1.dp, glassBorderBrush(isDark)),
        shadowElevation = 0.dp,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("toolbar_language_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Language,
                contentDescription = "Select worldwide language",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = languageTag.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun tabIcon(tab: LibraryTab, selected: Boolean) = when (tab) {
    LibraryTab.BOOKSHELF -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
    LibraryTab.DASHBOARD -> if (selected) Icons.Rounded.BarChart else Icons.Outlined.BarChart
    LibraryTab.BOOKMARKS -> if (selected) Icons.Rounded.Bookmarks else Icons.Outlined.BookmarkBorder
    LibraryTab.CATEGORIES -> if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileSettingsSheet(
    currentName: String,
    totalPagesRead: Int,
    streakDays: Int,
    syncState: ReadingSyncUiState,
    activeLanguageName: String,
    activeReaderTheme: ReaderThemeMode,
    activeFontStyle: AppFontStyle,
    activeFontScale: Float,
    books: List<BookItem>,
    offlineLibraryState: OfflineLibraryState,
    offlinePreparingIds: Set<String>,
    isOnline: Boolean,
    hasLocalPdf: (String) -> Boolean,
    onToggleBookOffline: (BookItem, Boolean) -> Unit,
    onSaveName: (String) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onSelectReaderTheme: (ReaderThemeMode) -> Unit,
    onSelectFontStyle: (AppFontStyle) -> Unit,
    onSelectFontScale: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var editedName by remember(currentName) { mutableStateOf(currentName) }
    var settingsExpanded by remember { mutableStateOf(true) }
    val initial = currentName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F"
    val isDark = isAppDarkTheme()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) Color(0xFF171631).copy(alpha = 0.94f) else Color(0xFFF6F4FE).copy(alpha = 0.95f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$totalPagesRead pages read • $streakDays day streak",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    val syncSummary = when (syncState.health) {
                        SyncHealth.SYNCING -> "Saving reading metrics..."
                        SyncHealth.PENDING_OFFLINE -> "Updates queued (${syncState.pendingChangesCount} pending)"
                        SyncHealth.SYNCED -> "Local library sync active" +
                            (syncState.lastSyncedDevice?.let { " • $it" } ?: "")
                        SyncHealth.ERROR -> "Sync paused • will retry"
                        SyncHealth.IDLE -> "Local library active"
                    }
                    Text(
                        text = syncSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = editedName,
                onValueChange = { editedName = it },
                label = { Text("Profile Name") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_name_edit_input")
            )

            Button(
                onClick = { onSaveName(editedName) },
                enabled = editedName.trim().isNotEmpty(),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_profile_name_button")
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Name", fontWeight = FontWeight.Bold)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // Settings Section inside Profile
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, glassBorderBrush(isDark)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(glassCardBrush(isDark))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { settingsExpanded = !settingsExpanded }
                            .padding(vertical = 2.dp)
                            .testTag("profile_settings_header"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Icon(
                            imageVector = if (settingsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (settingsExpanded) "Collapse settings" else "Expand settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (settingsExpanded) {
                        // 1. Change Font Size
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FormatSize,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Font Size",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${(activeFontScale * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Slider(
                                value = activeFontScale,
                                onValueChange = onSelectFontScale,
                                valueRange = 0.85f..1.35f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_font_size_slider")
                            )

                            val sizePresets = listOf(
                                "Small" to 0.88f,
                                "Normal" to 1.0f,
                                "Large" to 1.14f,
                                "XL" to 1.28f
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                sizePresets.forEach { (presetLabel, presetScale) ->
                                    val isChosen = abs(activeFontScale - presetScale) < 0.04f
                                    FilterChip(
                                        selected = isChosen,
                                        onClick = { onSelectFontScale(presetScale) },
                                        label = {
                                            Box(
                                                modifier = Modifier.fillMaxWidth(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = presetLabel,
                                                    maxLines = 1,
                                                    textAlign = TextAlign.Center,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("font_size_preset_${presetLabel.lowercase()}")
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        // 2. Change Font
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TextFields,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Font",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            val fontRows = AppFontStyle.entries.chunked(2)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                fontRows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowItems.forEach { fontStyle ->
                                            val selected = activeFontStyle == fontStyle
                                            val sampleFamily = previewFontFamilyForStyle(fontStyle)
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surface
                                                },
                                                border = BorderStroke(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                                    }
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { onSelectFontStyle(fontStyle) }
                                                    .testTag("font_style_option_${fontStyle.name.lowercase()}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = "Aa",
                                                        fontFamily = sampleFamily,
                                                        fontSize = 18.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        }
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = fontStyle.label,
                                                            fontFamily = sampleFamily,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            color = if (selected) {
                                                                MaterialTheme.colorScheme.onPrimaryContainer
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                            }
                                                        )
                                                        Text(
                                                            text = fontStyle.subtitle,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (rowItems.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        // 3. Reading Theme
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Reading Theme",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ReaderThemeMode.entries.forEach { mode ->
                                    val selected = activeReaderTheme == mode
                                    val swatchPaper = when (mode) {
                                        ReaderThemeMode.LIGHT -> ReaderPaperLight
                                        ReaderThemeMode.SEPIA -> ReaderPaperSepia
                                        ReaderThemeMode.DARK -> ReaderPaperDark
                                    }
                                    val swatchInk = when (mode) {
                                        ReaderThemeMode.LIGHT -> ReaderInkLight
                                        ReaderThemeMode.SEPIA -> ReaderInkSepia
                                        ReaderThemeMode.DARK -> ReaderInkDark
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = swatchPaper,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                                            }
                                        ),
                                        shadowElevation = if (selected) 3.dp else 0.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSelectReaderTheme(mode) }
                                            .testTag("reading_theme_option_${mode.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = swatchInk,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                            }
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = swatchInk,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Live Reading Style Preview
                        val previewPaper = when (activeReaderTheme) {
                            ReaderThemeMode.LIGHT -> ReaderPaperLight
                            ReaderThemeMode.SEPIA -> ReaderPaperSepia
                            ReaderThemeMode.DARK -> ReaderPaperDark
                        }
                        val previewInk = when (activeReaderTheme) {
                            ReaderThemeMode.LIGHT -> ReaderInkLight
                            ReaderThemeMode.SEPIA -> ReaderInkSepia
                            ReaderThemeMode.DARK -> ReaderInkDark
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = previewPaper,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Preview: Reading becomes effortless when the page feels just right.",
                                fontFamily = previewFontFamilyForStyle(activeFontStyle),
                                fontSize = (14f * activeFontScale).sp,
                                lineHeight = (20f * activeFontScale).sp,
                                color = previewInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        // 4. Offline Access per-book toggles
                        val markedCount = books.count { it.id in offlineLibraryState.offlineBookIds }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_offline_access_section")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.OfflinePin,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Offline Access",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!isOnline) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = "Offline",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "$markedCount/${books.size} saved",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Mark specific books to save their PDF and text on this device so you can read or listen without internet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (books.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Import a book to your shelf to enable offline reading.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    books.forEach { book ->
                                        val isOffline = book.id in offlineLibraryState.offlineBookIds
                                        val isPreparing = book.id in offlinePreparingIds
                                        val cachedRecord = offlineLibraryState.books[book.id]
                                        val hasPdf = hasLocalPdf(book.id)
                                        val spineAccent = Color(
                                            runCatching { android.graphics.Color.parseColor(book.coverColorHex) }
                                                .getOrDefault(android.graphics.Color.DKGRAY)
                                        )

                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isOffline) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                            border = BorderStroke(
                                                width = if (isOffline) 1.25.dp else 1.dp,
                                                color = if (isOffline) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                                } else {
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("offline_book_row_${book.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 6.dp, height = 34.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(spineAccent)
                                                )
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = book.title,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = book.author,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        if (isPreparing) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(12.dp),
                                                                strokeWidth = 1.8.dp
                                                            )
                                                            Text(
                                                                text = "Preparing offline copy...",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        } else {
                                                            val statusText = when {
                                                                isOffline -> "Ready offline • ${
                                                                    OfflineLibraryStore.formatOfflineSize(
                                                                        cachedRecord?.offlineBundleBytes ?: 0L
                                                                    )
                                                                }"
                                                                !hasPdf -> "Link PDF to enable offline"
                                                                else -> "Online only"
                                                            }
                                                            Text(
                                                                text = statusText,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isOffline) {
                                                                    MaterialTheme.colorScheme.primary
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                                },
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                                Switch(
                                                    checked = isOffline,
                                                    enabled = !isPreparing,
                                                    onCheckedChange = { checked ->
                                                        onToggleBookOffline(book, checked)
                                                    },
                                                    modifier = Modifier.testTag("offline_toggle_${book.id}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun shouldExitOnDoubleBack(
    lastBackPressMillis: Long,
    nowMillis: Long,
    windowMs: Long = 2000L
): Boolean {
    if (lastBackPressMillis <= 0L) return false
    val elapsed = nowMillis - lastBackPressMillis
    return elapsed in 0L..windowMs
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
