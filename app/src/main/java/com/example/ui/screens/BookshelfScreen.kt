package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BookCategory
import com.example.data.model.BookItem
import com.example.data.model.BookshelfFilter
import com.example.data.model.BookshelfSort
import com.example.data.model.UiState
import com.example.data.model.WorldwideLanguages
import com.example.ui.theme.GlassIconMedallion
import com.example.ui.theme.OrbGlowBottom
import com.example.ui.theme.OrbGlowTop
import com.example.ui.theme.PastelMintBg
import com.example.ui.theme.PastelMintFg
import com.example.ui.theme.PastelRoseBg
import com.example.ui.theme.PastelRoseFg
import com.example.ui.theme.PastelSkyBg
import com.example.ui.theme.PastelSkyFg
import com.example.ui.theme.PastelVioletBg
import com.example.ui.theme.PastelVioletFg
import com.example.ui.theme.glassActionChipPalette
import com.example.ui.theme.glassBorderBrush
import com.example.ui.theme.glassCardBrush
import com.example.ui.theme.glassPillSurfaceColor
import com.example.ui.theme.isAppDarkTheme
import com.example.ui.viewmodel.BookshelfViewModel
import java.io.File

private enum class ShelfSegment(val label: String) {
    EBOOKS("Ebooks"),
    AUDIO_PLAY("Audio Play"),
    ARCHIVED("Archived")
}

private data class QuickShelfAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val badgeBg: Color,
    val badgeFg: Color,
    val darkGlowColor: Color,
    val selected: Boolean,
    val onClick: () -> Unit
)

@Composable
fun BookshelfScreen(
    viewModel: BookshelfViewModel,
    onOpenProfile: () -> Unit,
    onOpenLanguagePicker: () -> Unit = {},
    onOpenDashboard: () -> Unit = {},
    onOpenCategories: () -> Unit = {},
    onOpenBookRead: (BookItem) -> Unit,
    onOpenBookPlay: (BookItem) -> Unit,
    onRequestUploadPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allBooksState by viewModel.booksState.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val readingStreak by viewModel.readingStreakState.collectAsStateWithLifecycle()
    val preferredLanguageTag by viewModel.preferredLanguageTag.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val selectedSort by viewModel.selectedSort.collectAsStateWithLifecycle()
    val isImporting by viewModel.isImporting.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val offlineBookIds by viewModel.offlineBookIds.collectAsStateWithLifecycle()

    var activeSegment by remember { mutableStateOf(ShelfSegment.EBOOKS) }
    var editingBook by remember { mutableStateOf<BookItem?>(null) }
    var showAddWishlistDialog by remember { mutableStateOf(false) }
    var relinkTargetBookId by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val activeLanguage = remember(preferredLanguageTag) {
        WorldwideLanguages.findByTag(preferredLanguageTag)
    }

    val relinkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val targetId = relinkTargetBookId
        relinkTargetBookId = null
        if (uri != null && targetId != null) {
            viewModel.relinkPdf(targetId, uri)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            AnimatedVisibility(visible = isImporting) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = !isOnline) {
                OfflineModeBanner(
                    offlineCount = offlineBookIds.size,
                    onOpenSettings = onOpenProfile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            val profileName = profile?.displayName?.takeIf { it.isNotBlank() } ?: "Reader"

            // 1. Profile Header Row ("My Library ⌄" + Subtitle + Right Circular Language Button)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenProfile)
                        .padding(vertical = 2.dp)
                        .testTag("bookshelf_name_profile_chip")
                ) {
                    val avatarInitial = profileName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F"
                    Surface(
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, Color.White),
                        shadowElevation = 3.dp,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(listOf(OrbGlowTop, OrbGlowBottom))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = avatarInitial,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "My Library",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Open profile and settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "$profileName • ${activeLanguage.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                val isDark = isAppDarkTheme()
                Surface(
                    shape = CircleShape,
                    color = glassPillSurfaceColor(isDark),
                    border = BorderStroke(1.dp, glassBorderBrush(isDark)),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenLanguagePicker)
                        .testTag("home_language_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = "Choose Language",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. Frosted Glass Pill Search Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp)
            ) {
                val isDark = isAppDarkTheme()
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = glassPillSurfaceColor(isDark),
                    border = BorderStroke(1.dp, glassBorderBrush(isDark)),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search books",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_books_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = viewModel::setSearchQuery,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { focusManager.clearFocus() }
                                ),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bookshelf_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    viewModel.setSearchQuery("")
                                    focusManager.clearFocus()
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("clear_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            when (val state = allBooksState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Unable to load library",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    val allBooks = state.data
                    val activeShelfFilter = if (selectedFilter == BookshelfFilter.ARCHIVED) {
                        BookshelfFilter.ALL
                    } else {
                        selectedFilter
                    }
                    val displayedBooks = remember(allBooks, searchQuery, activeSegment, activeShelfFilter, selectedSort) {
                        val segmentFilter = if (activeSegment == ShelfSegment.ARCHIVED) {
                            BookshelfFilter.ARCHIVED
                        } else {
                            activeShelfFilter
                        }
                        BookshelfViewModel.applyFilterAndSort(
                            books = allBooks,
                            query = searchQuery,
                            filter = segmentFilter,
                            sort = selectedSort
                        )
                    }

                    if (allBooks.isEmpty()) {
                        EmptyBookshelfState(
                            onUploadPdf = onRequestUploadPdf,
                            onAddWishlist = { showAddWishlistDialog = true },
                            onLoadSample = { viewModel.loadSampleBook() }
                        )
                    } else {
                        val activeNonArchived = remember(allBooks) { allBooks.filter { !it.archived } }
                        val latestReadableBook = remember(activeNonArchived) {
                            activeNonArchived.firstOrNull { viewModel.hasLocalPdf(it.id) }
                        }

                        val quickShelfActions = remember(activeSegment, activeShelfFilter) {
                            listOf(
                                QuickShelfAction(
                                    id = "all",
                                    label = "All",
                                    icon = Icons.Rounded.LibraryBooks,
                                    badgeBg = PastelVioletBg,
                                    badgeFg = PastelVioletFg,
                                    darkGlowColor = Color(0xFFB4AEFF),
                                    selected = activeSegment == ShelfSegment.EBOOKS && activeShelfFilter == BookshelfFilter.ALL,
                                    onClick = {
                                        activeSegment = ShelfSegment.EBOOKS
                                        viewModel.setFilter(BookshelfFilter.ALL)
                                    }
                                ),
                                QuickShelfAction(
                                    id = "reading",
                                    label = "Reading",
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    badgeBg = PastelSkyBg,
                                    badgeFg = PastelSkyFg,
                                    darkGlowColor = Color(0xFF7DD3FC),
                                    selected = activeSegment == ShelfSegment.EBOOKS && activeShelfFilter == BookshelfFilter.READING,
                                    onClick = {
                                        activeSegment = ShelfSegment.EBOOKS
                                        viewModel.setFilter(BookshelfFilter.READING)
                                    }
                                ),
                                QuickShelfAction(
                                    id = "audio",
                                    label = "Audio Play",
                                    icon = Icons.Rounded.Headphones,
                                    badgeBg = PastelRoseBg,
                                    badgeFg = PastelRoseFg,
                                    darkGlowColor = Color(0xFFF9A8D4),
                                    selected = activeSegment == ShelfSegment.AUDIO_PLAY,
                                    onClick = {
                                        activeSegment = ShelfSegment.AUDIO_PLAY
                                    }
                                ),
                                QuickShelfAction(
                                    id = "favorites",
                                    label = "Favorites",
                                    icon = Icons.Rounded.Favorite,
                                    badgeBg = PastelRoseBg,
                                    badgeFg = PastelRoseFg,
                                    darkGlowColor = Color(0xFFFB7185),
                                    selected = activeSegment == ShelfSegment.EBOOKS && activeShelfFilter == BookshelfFilter.FAVORITES,
                                    onClick = {
                                        activeSegment = ShelfSegment.EBOOKS
                                        viewModel.setFilter(BookshelfFilter.FAVORITES)
                                    }
                                ),
                                QuickShelfAction(
                                    id = "completed",
                                    label = "Completed",
                                    icon = Icons.Rounded.Verified,
                                    badgeBg = PastelMintBg,
                                    badgeFg = PastelMintFg,
                                    darkGlowColor = Color(0xFF5EEAD4),
                                    selected = activeSegment == ShelfSegment.EBOOKS && activeShelfFilter == BookshelfFilter.COMPLETED,
                                    onClick = {
                                        activeSegment = ShelfSegment.EBOOKS
                                        viewModel.setFilter(BookshelfFilter.COMPLETED)
                                    }
                                ),
                                QuickShelfAction(
                                    id = "wishlist",
                                    label = "Wishlist",
                                    icon = Icons.Rounded.Bookmarks,
                                    badgeBg = PastelSkyBg,
                                    badgeFg = PastelSkyFg,
                                    darkGlowColor = Color(0xFF93C5FD),
                                    selected = activeSegment == ShelfSegment.EBOOKS && activeShelfFilter == BookshelfFilter.WISHLIST,
                                    onClick = {
                                        activeSegment = ShelfSegment.EBOOKS
                                        viewModel.setFilter(BookshelfFilter.WISHLIST)
                                    }
                                ),
                                QuickShelfAction(
                                    id = "archived",
                                    label = "Archived",
                                    icon = Icons.Rounded.Inventory2,
                                    badgeBg = PastelVioletBg,
                                    badgeFg = PastelVioletFg,
                                    darkGlowColor = Color(0xFFC4B5FD),
                                    selected = activeSegment == ShelfSegment.ARCHIVED,
                                    onClick = {
                                        activeSegment = ShelfSegment.ARCHIVED
                                    }
                                )
                            )
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 136.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // 3. Frosted Lavender Spotlight Book / Library Card
                            if (searchQuery.isBlank() && activeSegment != ShelfSegment.ARCHIVED) {
                                item {
                                    FrostedSpotlightBookCard(
                                        latestBook = latestReadableBook,
                                        latestBookCoverFile = latestReadableBook?.let { viewModel.getCoverFile(it.id) },
                                        totalBooksCount = activeNonArchived.size,
                                        streakDays = readingStreak.currentStreakDays,
                                        isAudioMode = activeSegment == ShelfSegment.AUDIO_PLAY,
                                        onContinueReading = {
                                            if (latestReadableBook != null) {
                                                if (activeSegment == ShelfSegment.AUDIO_PLAY) {
                                                    onOpenBookPlay(latestReadableBook)
                                                } else {
                                                    onOpenBookRead(latestReadableBook)
                                                }
                                            } else {
                                                onRequestUploadPdf()
                                            }
                                        }
                                    )
                                }
                            }

                            // 4. Horizontal Category Pill Strip
                            if (searchQuery.isBlank()) {
                                item {
                                    CategoryFilterStrip(actions = quickShelfActions)
                                }
                            }

                            // 5. "Quick Actions ✨" Frosted List Card (3 unique non-repeating actions)
                            if (searchQuery.isBlank() && activeSegment != ShelfSegment.ARCHIVED) {
                                item {
                                    SectionHeaderRow(
                                        title = "Quick Actions ✨",
                                        actionLabel = null,
                                        showChevron = false,
                                        onAction = {}
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    FrostedQuickActionsCard(
                                        selectedSort = selectedSort,
                                        onSelectSort = { sortOption -> viewModel.setSort(sortOption) },
                                        onLoadSample = { viewModel.loadSampleBook() },
                                        onSyncLibrary = { viewModel.syncNow(silent = false) }
                                    )
                                }
                            }

                            // 5. Section Title for Your Books List
                            item {
                                val isSearching = searchQuery.isNotBlank()
                                val hasActiveCategoryTag = activeSegment != ShelfSegment.ARCHIVED && activeShelfFilter != BookshelfFilter.ALL
                                SectionHeaderRow(
                                    title = when {
                                        activeSegment == ShelfSegment.ARCHIVED -> "Archived Collection (${displayedBooks.size})"
                                        isSearching -> "Search Results (${displayedBooks.size})"
                                        hasActiveCategoryTag -> "${activeShelfFilter.label} Books (${displayedBooks.size})"
                                        activeSegment == ShelfSegment.AUDIO_PLAY -> "Audio Play Library (${displayedBooks.size})"
                                        else -> "Your Books (${displayedBooks.size})"
                                    },
                                    actionLabel = when {
                                        isSearching && hasActiveCategoryTag -> "Reset"
                                        isSearching -> "Clear"
                                        hasActiveCategoryTag -> "Show All"
                                        else -> null
                                    },
                                    onAction = {
                                        if (isSearching) {
                                            viewModel.setSearchQuery("")
                                            focusManager.clearFocus()
                                        }
                                        if (hasActiveCategoryTag) {
                                            viewModel.setFilter(BookshelfFilter.ALL)
                                        }
                                    }
                                )
                            }

                            if (displayedBooks.isEmpty()) {
                                item {
                                    val isDark = isAppDarkTheme()
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = Color.Transparent
                                        ),
                                        border = BorderStroke(1.dp, glassBorderBrush(isDark)),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                        shape = RoundedCornerShape(22.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(glassCardBrush(isDark))
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = when {
                                                    searchQuery.isNotBlank() -> "No books matching \"$searchQuery\""
                                                    activeSegment == ShelfSegment.ARCHIVED -> "No archived books"
                                                    else -> "No books available"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = when {
                                                    searchQuery.isNotBlank() -> "No matching title or author found. Try another keyword or clear search."
                                                    activeSegment == ShelfSegment.ARCHIVED -> "Books you archive from your library will appear here."
                                                    else -> "Import a PDF book using the + button below."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            if (searchQuery.isNotBlank() || activeSegment == ShelfSegment.ARCHIVED) {
                                                TextButton(onClick = {
                                                    viewModel.setSearchQuery("")
                                                    activeSegment = ShelfSegment.EBOOKS
                                                }) {
                                                    Text("Show Ebooks")
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(displayedBooks, key = { it.id }) { book ->
                                    val hasPdf = viewModel.hasLocalPdf(book.id)
                                    val isCachedOffline = (book.id in offlineBookIds) && viewModel.hasOfflinePdfOnDisk(book.id)
                                    ReferenceBookListCard(
                                        book = book,
                                        coverFile = viewModel.getCoverFile(book.id),
                                        hasLocalPdf = hasPdf,
                                        isAvailableOffline = isCachedOffline,
                                        onOpen = {
                                            if (!hasPdf) {
                                                relinkTargetBookId = book.id
                                                relinkLauncher.launch(arrayOf("application/pdf"))
                                            } else if (activeSegment == ShelfSegment.AUDIO_PLAY) {
                                                onOpenBookPlay(book)
                                            } else {
                                                onOpenBookRead(book)
                                            }
                                        },
                                        onRead = {
                                            if (hasPdf) onOpenBookRead(book)
                                            else {
                                                relinkTargetBookId = book.id
                                                relinkLauncher.launch(arrayOf("application/pdf"))
                                            }
                                        },
                                        onPlay = {
                                            if (hasPdf) onOpenBookPlay(book)
                                            else {
                                                relinkTargetBookId = book.id
                                                relinkLauncher.launch(arrayOf("application/pdf"))
                                            }
                                        },
                                        onToggleFavorite = { viewModel.toggleFavorite(book) },
                                        onSelectCategory = { cat -> viewModel.updateBookCategory(book, cat) },
                                        onToggleArchive = { viewModel.toggleArchive(book) },
                                        onEditDetails = { editingBook = book },
                                        onRelinkPdf = {
                                            relinkTargetBookId = book.id
                                            relinkLauncher.launch(arrayOf("application/pdf"))
                                        },
                                        onDelete = { viewModel.deleteBook(book.id) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = tween(220),
                                            fadeOutSpec = tween(180),
                                            placementSpec = spring(
                                                dampingRatio = Spring.DampingRatioLowBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingBook?.let { book ->
        EditBookDialog(
            book = book,
            onDismiss = { editingBook = null },
            onSave = { newTitle, newAuthor, newCategory ->
                viewModel.updateBookDetails(book.id, newTitle, newAuthor)
                if (newCategory != book.resolvedCategory) {
                    viewModel.updateBookCategory(book, newCategory)
                }
                editingBook = null
            }
        )
    }

    if (showAddWishlistDialog) {
        AddWishlistBookDialog(
            onDismiss = { showAddWishlistDialog = false },
            onAdd = { wishTitle, wishAuthor ->
                viewModel.addWishlistBook(wishTitle, wishAuthor)
                showAddWishlistDialog = false
            }
        )
    }
}

@Composable
private fun FrostedSpotlightBookCard(
    latestBook: BookItem?,
    latestBookCoverFile: File? = null,
    totalBooksCount: Int,
    streakDays: Int,
    isAudioMode: Boolean,
    onContinueReading: () -> Unit
) {
    val isDark = isAppDarkTheme()
    val cardGradient = glassCardBrush(isDark = isDark, highlighted = true)

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, glassBorderBrush(isDark = isDark)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onContinueReading)
            .testTag("favbooks_hero_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardGradient)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Row: Book Front Page Cover Thumbnail + Book Title/Subtitle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (latestBook != null) {
                    BookCoverArtwork(
                        title = latestBook.title,
                        author = latestBook.author,
                        spineColor = parseHexColor(latestBook.coverColorHex, MaterialTheme.colorScheme.primary),
                        coverFile = latestBookCoverFile,
                        modifier = Modifier
                            .width(46.dp)
                            .aspectRatio(0.72f)
                            .testTag("spotlight_book_front_cover")
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isAudioMode) Icons.Filled.Headphones else Icons.Filled.AutoStories,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = latestBook?.title ?: "FavBooks Library",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = latestBook?.author ?: "PDF Reader & Audio Companion",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.30f))

            // Middle 2x2 Key-Value Metadata Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Current Page",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (latestBook != null) {
                            "Pg ${latestBook.currentPageInt + 1} of ${latestBook.totalPagesInt}"
                        } else {
                            "$totalBooksCount Books"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Progress",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (latestBook != null) {
                            "${latestBook.progressPercent}% Complete"
                        } else {
                            "Ready to Import"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (latestBook != null) {
                val animatedProgress by animateFloatAsState(
                    targetValue = latestBook.progressFraction.coerceIn(0.02f, 1f),
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                    label = "spotlight_progress"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(OrbGlowTop, OrbGlowBottom)))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Reading Streak",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$streakDays Days • $totalBooksCount on shelf",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val ctaInteraction = remember { MutableInteractionSource() }
                val ctaPressed by ctaInteraction.collectIsPressedAsState()
                val ctaScale by animateFloatAsState(
                    targetValue = if (ctaPressed) 0.94f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "spotlight_cta_scale"
                )

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    shadowElevation = 0.dp,
                    border = BorderStroke(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.58f), Color.White.copy(alpha = 0.14f))
                        )
                    ),
                    modifier = Modifier
                        .height(40.dp)
                        .scale(ctaScale)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(
                            interactionSource = ctaInteraction,
                            indication = null,
                            onClick = onContinueReading
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF938BFF),
                                        OrbGlowTop,
                                        OrbGlowBottom
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                latestBook == null -> Icons.Filled.Add
                                isAudioMode -> Icons.Filled.Headphones
                                else -> Icons.Filled.PlayArrow
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                latestBook == null -> "Import PDF"
                                isAudioMode -> "Listen Now"
                                else -> "Continue"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterStrip(
    actions: List<QuickShelfAction>
) {
    val isDark = isAppDarkTheme()
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(end = 4.dp)
    ) {
        items(actions, key = { it.id }) { action ->
            val pillBg by animateColorAsState(
                targetValue = glassPillSurfaceColor(isDark = isDark, selected = action.selected),
                animationSpec = tween(durationMillis = 200),
                label = "pill_bg_${action.id}"
            )
            val pillScale by animateFloatAsState(
                targetValue = if (action.selected) 1.03f else 1.0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "pill_scale_${action.id}"
            )
            val borderBrush = glassBorderBrush(
                isDark = isDark,
                accent = if (action.selected) MaterialTheme.colorScheme.primary else null
            )

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = pillBg,
                border = BorderStroke(if (action.selected) 1.25.dp else 1.dp, borderBrush),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .height(42.dp)
                    .scale(pillScale)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = action.onClick)
                    .testTag("quick_shelf_${action.id}")
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (action.selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (action.selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        },
                        maxLines = 1,
                        softWrap = false
                    )
                    GlassIconMedallion(
                        icon = action.icon,
                        lightBg = action.badgeBg,
                        lightFg = action.badgeFg,
                        darkGlowColor = action.darkGlowColor,
                        size = 28.dp,
                        iconSize = 15.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun FrostedQuickActionsCard(
    selectedSort: BookshelfSort,
    onSelectSort: (BookshelfSort) -> Unit,
    onLoadSample: () -> Unit,
    onSyncLibrary: () -> Unit
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val isDark = isAppDarkTheme()
    val cardBrush = glassCardBrush(isDark = isDark)
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, glassBorderBrush(isDark = isDark)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_trust_highlights_strip")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                QuickActionRowItem(
                    icon = Icons.AutoMirrored.Rounded.Sort,
                    badgeBg = PastelMintBg,
                    badgeFg = PastelMintFg,
                    darkGlowColor = Color(0xFF5EEAD4),
                    title = "Sort Library",
                    subtitle = "Order by ${selectedSort.label}",
                    trailingMetric = selectedSort.label,
                    onClick = { sortMenuExpanded = true },
                    modifier = Modifier.testTag("quick_action_sort_library")
                )
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false }
                ) {
                    BookshelfSort.entries.forEach { sortOption ->
                        val isSelected = selectedSort == sortOption
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = sortOption.label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                onSelectSort(sortOption)
                                sortMenuExpanded = false
                            }
                        )
                    }
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
            )
            QuickActionRowItem(
                icon = Icons.Rounded.AutoStories,
                badgeBg = PastelSkyBg,
                badgeFg = PastelSkyFg,
                darkGlowColor = Color(0xFF7DD3FC),
                title = "Load Sample Book",
                subtitle = "Add built-in starter PDF",
                trailingMetric = "Sample",
                onClick = onLoadSample,
                modifier = Modifier.testTag("quick_action_load_sample")
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
            )
            QuickActionRowItem(
                icon = Icons.Rounded.CloudSync,
                badgeBg = PastelVioletBg,
                badgeFg = PastelVioletFg,
                darkGlowColor = Color(0xFFB4AEFF),
                title = "Sync Library",
                subtitle = "Refresh streak & local metrics",
                trailingMetric = "Sync",
                onClick = onSyncLibrary,
                modifier = Modifier.testTag("quick_action_sync_library")
            )
        }
    }
}

@Composable
private fun QuickActionRowItem(
    icon: ImageVector,
    badgeBg: Color,
    badgeFg: Color,
    darkGlowColor: Color,
    title: String,
    subtitle: String,
    trailingMetric: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rowInteraction = remember { MutableInteractionSource() }
    val rowPressed by rowInteraction.collectIsPressedAsState()
    val rowScale by animateFloatAsState(
        targetValue = if (rowPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "quick_action_scale"
    )
    val chipPalette = glassActionChipPalette(
        lightBg = badgeBg,
        lightFg = badgeFg,
        darkGlowColor = darkGlowColor
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .scale(rowScale)
            .clickable(
                interactionSource = rowInteraction,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassIconMedallion(
            icon = icon,
            lightBg = badgeBg,
            lightFg = badgeFg,
            darkGlowColor = darkGlowColor,
            size = 42.dp,
            iconSize = 20.dp
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, chipPalette.borderBrush),
            modifier = Modifier
                .widthIn(min = 88.dp)
                .height(33.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            Box(
                modifier = Modifier
                    .background(chipPalette.fillBrush)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = trailingMetric,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = chipPalette.contentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
internal fun SectionHeaderRow(
    title: String,
    actionLabel: String?,
    showChevron: Boolean = false,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        if (actionLabel != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(start = 6.dp, top = 4.dp, bottom = 4.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
                if (showChevron) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReferenceBookListCard(
    book: BookItem,
    coverFile: File?,
    hasLocalPdf: Boolean,
    isAvailableOffline: Boolean = false,
    onOpen: () -> Unit,
    onRead: () -> Unit,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectCategory: (BookCategory) -> Unit,
    onToggleArchive: () -> Unit,
    onEditDetails: () -> Unit,
    onRelinkPdf: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    val spineColor = parseHexColor(book.coverColorHex, MaterialTheme.colorScheme.secondary)
    val currentCategory = book.resolvedCategory
    val favScale by animateFloatAsState(
        targetValue = if (book.favorite) 1.16f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fav_scale_${book.id}"
    )

    val isDark = isAppDarkTheme()
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, glassBorderBrush(isDark = isDark)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("book_card_${book.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(glassCardBrush(isDark = isDark))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .aspectRatio(0.74f)
            ) {
                BookCoverArtwork(
                    title = book.title,
                    author = book.author,
                    spineColor = spineColor,
                    coverFile = coverFile,
                    modifier = Modifier.fillMaxSize()
                )
                if (isAvailableOffline) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.9f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .size(22.dp)
                            .testTag("cover_offline_badge_${book.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.OfflinePin,
                                contentDescription = "Cached for offline reading",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = book.author,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("favorite_button_${book.id}")
                        ) {
                            Icon(
                                imageVector = if (book.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (book.favorite) "Remove favorite" else "Favorite book",
                                tint = if (book.favorite) Color(0xFFE57373) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .scale(favScale)
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "Book options",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (book.archived) "Restore from Archive" else "Archive Book") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (book.archived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onToggleArchive()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Edit title & author") },
                                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onEditDetails()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Re-link PDF file") },
                                    leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onRelinkPdf()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete book") },
                                    leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onDelete()
                                    }
                                )
                            }
                        }
                    }
                }

                // Meta line + Tappable Shelf Category Pill + Offline Cached Badge
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                        val (pillBg, pillFg) = categoryPillColors(currentCategory)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = pillBg.copy(alpha = 0.80f),
                            border = BorderStroke(1.dp, pillFg.copy(alpha = 0.24f)),
                            modifier = Modifier
                                .clickable { categoryMenuExpanded = true }
                                .testTag("book_category_pill_${book.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = currentCategory.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = pillFg
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = categoryMenuExpanded,
                            onDismissRequest = { categoryMenuExpanded = false }
                        ) {
                            BookCategory.entries.forEach { category ->
                                DropdownMenuItem(
                                    text = { Text("Tag: ${category.label}") },
                                    leadingIcon = {
                                        if (category == currentCategory) {
                                            Icon(Icons.Filled.Check, contentDescription = null)
                                        }
                                    },
                                    onClick = {
                                        categoryMenuExpanded = false
                                        onSelectCategory(category)
                                    },
                                    modifier = Modifier.testTag("category_option_${book.id}_${category.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Text(
                        text = if (currentCategory == BookCategory.WISHLIST && !hasLocalPdf) {
                            "Wishlist"
                        } else if (book.completed || currentCategory == BookCategory.FINISHED) {
                            "${book.totalPagesInt} pp • Done"
                        } else {
                            "Pg ${book.currentPageInt + 1}/${book.totalPagesInt} (${book.progressPercent}%)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )

                    if (isAvailableOffline) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .testTag("offline_badge_${book.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.OfflinePin,
                                    contentDescription = "Cached for offline reading",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Offline Cached",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Balanced 2-option Read / Play styled pills right on card
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.14f))
                            )
                        ),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .then(if (hasLocalPdf) Modifier.weight(1f) else Modifier.widthIn(min = 124.dp))
                            .height(38.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onRead)
                            .testTag("card_read_${book.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF938BFF),
                                            OrbGlowTop,
                                            OrbGlowBottom
                                        )
                                    )
                                )
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (hasLocalPdf) Icons.AutoMirrored.Filled.MenuBook else Icons.Filled.Link,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hasLocalPdf) "Read" else "Link PDF",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (hasLocalPdf) {
                        Surface(
                            shape = RoundedCornerShape(19.dp),
                            color = glassPillSurfaceColor(isDark = isDark, selected = true),
                            border = BorderStroke(
                                1.dp,
                                glassBorderBrush(isDark = isDark, accent = MaterialTheme.colorScheme.primary)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(19.dp))
                                .clickable(onClick = onPlay)
                                .testTag("card_play_${book.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Headphones,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Play",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookCoverArtwork(
    title: String,
    author: String,
    spineColor: Color,
    coverFile: File?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp, topEnd = 12.dp, bottomEnd = 12.dp),
        shadowElevation = 4.dp,
        color = spineColor
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (coverFile != null) {
                AsyncImage(
                    model = coverFile,
                    contentDescription = "Cover of $title",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(spineColor, spineColor.copy(alpha = 0.78f))
                            )
                        )
                        .padding(10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = author,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Realistic book spine shadow along left edge
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.30f),
                                Color.White.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun EmptyBookshelfState(
    onUploadPdf: () -> Unit,
    onAddWishlist: () -> Unit,
    onLoadSample: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_shelf),
            contentDescription = "Empty wooden bookshelf waiting for books",
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .height(190.dp)
                .clip(RoundedCornerShape(24.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.empty_shelf_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.empty_shelf_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onUploadPdf,
                shape = RoundedCornerShape(25.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("empty_upload_pdf_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.upload_pdf),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onLoadSample,
                shape = RoundedCornerShape(25.dp),
                border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("load_sample_book_button")
            ) {
                Icon(Icons.Filled.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.load_sample_book),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        TextButton(onClick = onAddWishlist) {
            Text("Or add a book to your Wishlist")
        }
    }
}

@Composable
internal fun EditBookDialog(
    book: BookItem,
    onDismiss: () -> Unit,
    onSave: (String, String, BookCategory) -> Unit
) {
    var title by remember { mutableStateOf(book.title) }
    var author by remember { mutableStateOf(book.author) }
    var selectedCategory by remember { mutableStateOf(book.resolvedCategory) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Book Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Book Title") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text("Author") },
                    singleLine = true
                )
                Text(
                    text = "Shelf Tag",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BookCategory.entries.forEach { category ->
                        val active = selectedCategory == category
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedCategory = category }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, author, selectedCategory) },
                enabled = title.trim().isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
internal fun AddWishlistBookDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Wishlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Save a book you want to read next. You can link its PDF anytime later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Book Title") },
                    singleLine = true,
                    modifier = Modifier.testTag("wishlist_title_input")
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text("Author (optional)") },
                    singleLine = true,
                    modifier = Modifier.testTag("wishlist_author_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(title, author) },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("wishlist_confirm_button")
            ) {
                Text("Add to Wishlist")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun categoryPillColors(category: BookCategory): Pair<Color, Color> = when (category) {
    BookCategory.READING -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    BookCategory.FINISHED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    BookCategory.WISHLIST -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
}

fun parseHexColor(hex: String, fallback: Color): Color {
    return runCatching {
        Color(hex.toColorInt())
    }.getOrDefault(fallback)
}

@Composable
internal fun OfflineModeBanner(
    offlineCount: Int,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = isAppDarkTheme()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, glassBorderBrush(isDark = isDark, accent = MaterialTheme.colorScheme.tertiary)),
        modifier = modifier.testTag("offline_mode_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CloudOff,
                contentDescription = "Offline mode",
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Offline Mode",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = if (offlineCount > 0) {
                        "$offlineCount book${if (offlineCount == 1) "" else "s"} ready to read without internet"
                    } else {
                        "No books marked for offline reading yet"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                )
            }
            if (onOpenSettings != null) {
                TextButton(
                    onClick = onOpenSettings,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Manage",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }
    }
}
