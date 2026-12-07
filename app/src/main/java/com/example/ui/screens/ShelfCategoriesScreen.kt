package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.BookshelfFilter
import com.example.data.model.UiState
import com.example.ui.theme.AmberStatusText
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
import com.example.ui.theme.glassBorderBrush
import com.example.ui.theme.glassCardBrush
import com.example.ui.theme.glassPillSurfaceColor
import com.example.ui.theme.isAppDarkTheme
import com.example.ui.viewmodel.BookshelfViewModel

private val CategoryScreenFilters = listOf(
    BookshelfFilter.ALL,
    BookshelfFilter.READING,
    BookshelfFilter.COMPLETED,
    BookshelfFilter.WISHLIST,
    BookshelfFilter.FAVORITES,
    BookshelfFilter.UNREAD
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShelfCategoriesScreen(
    viewModel: BookshelfViewModel,
    onOpenBookshelf: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val allBooksState by viewModel.booksState.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val selectedSort by viewModel.selectedSort.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val offlineBookIds by viewModel.offlineBookIds.collectAsStateWithLifecycle()

    var showAddWishlistDialog by remember { mutableStateOf(false) }
    val isDark = isAppDarkTheme()

    val activeFilter = if (selectedFilter == BookshelfFilter.ARCHIVED) {
        BookshelfFilter.ALL
    } else {
        selectedFilter
    }

    when (val state = allBooksState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        is UiState.Success -> {
            val allBooks = state.data
            val activeBooks = remember(allBooks) { allBooks.filter { !it.archived } }
            val orderedCategoryFilters = remember(activeBooks, selectedSort) {
                BookshelfViewModel.sortCategoryFilters(
                    filters = CategoryScreenFilters,
                    books = activeBooks,
                    sort = selectedSort
                )
            }
            val filteredCount = remember(activeBooks, activeFilter, selectedSort) {
                BookshelfViewModel.applyFilterAndSort(
                    books = activeBooks,
                    query = "",
                    filter = activeFilter,
                    sort = selectedSort
                ).size
            }

            val frostedBrush = glassCardBrush(isDark = isDark, highlighted = true)

            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .testTag("shelf_categories_screen"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 136.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                if (!isOnline) {
                    item {
                        OfflineModeBanner(offlineCount = offlineBookIds.size)
                    }
                }

                // 1. Mockup Top Section: "Organize Your Shelves" + Split Bento Row
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Organize Your Shelves",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Left Bento Card: Overlapping Pastel Category Badges ("Our Shelves")
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                                border = BorderStroke(1.dp, glassBorderBrush(isDark)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .weight(1.48f)
                                    .fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(frostedBrush)
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        GlassIconMedallion(
                                            icon = Icons.Rounded.Star,
                                            lightBg = Color(0xFFFEF3C7),
                                            lightFg = Color(0xFFF59E0B),
                                            darkGlowColor = Color(0xFFFBBF24),
                                            size = 26.dp,
                                            iconSize = 14.dp
                                        )
                                        Text(
                                            text = "Our Shelves",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = "Browse ${activeBooks.size} books organized across custom shelf tags",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Overlapping circular icons centered cleanly
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy((-8).dp, Alignment.CenterHorizontally),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val overlapItems = listOf(
                                            listOf(Icons.AutoMirrored.Rounded.MenuBook, PastelSkyBg, PastelSkyFg, Color(0xFF7DD3FC)),
                                            listOf(Icons.Rounded.Verified, PastelMintBg, PastelMintFg, Color(0xFF5EEAD4)),
                                            listOf(Icons.Rounded.Favorite, PastelRoseBg, PastelRoseFg, Color(0xFFFB7185))
                                        )
                                        overlapItems.forEach { item ->
                                            val icon = item[0] as androidx.compose.ui.graphics.vector.ImageVector
                                            val bg = item[1] as Color
                                            val fg = item[2] as Color
                                            val glow = item[3] as Color
                                            GlassIconMedallion(
                                                icon = icon,
                                                lightBg = bg,
                                                lightFg = fg,
                                                darkGlowColor = glow,
                                                size = 34.dp,
                                                iconSize = 17.dp
                                            )
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = glassPillSurfaceColor(isDark),
                                            border = BorderStroke(1.dp, glassBorderBrush(isDark)),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "+${CategoryScreenFilters.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Right Narrow Bento Card: Add to Wishlist CTA
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                                border = BorderStroke(
                                    1.dp,
                                    glassBorderBrush(isDark, accent = MaterialTheme.colorScheme.primary)
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable { showAddWishlistDialog = true }
                                    .testTag("add_wishlist_chip")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            if (isDark) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f)
                                            }
                                        )
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    GlassIconMedallion(
                                        icon = Icons.Rounded.Add,
                                        lightBg = PastelVioletBg,
                                        lightFg = PastelVioletFg,
                                        darkGlowColor = Color(0xFFB4AEFF),
                                        size = 38.dp,
                                        iconSize = 20.dp
                                    )

                                    Text(
                                        text = "Add Book\nto Wishlist",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        textAlign = TextAlign.Center
                                    )

                                    Text(
                                        text = "Add Now",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Single "Browse by Shelf Tag" Card (no duplicated tag cards or repeated Sort/Quick Actions)
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        border = BorderStroke(1.dp, glassBorderBrush(isDark)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(frostedBrush)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassIconMedallion(
                                    icon = Icons.Rounded.Category,
                                    lightBg = PastelMintBg,
                                    lightFg = PastelMintFg,
                                    darkGlowColor = Color(0xFF5EEAD4),
                                    size = 38.dp,
                                    iconSize = 18.dp
                                )
                                Column {
                                    Text(
                                        text = activeFilter.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Browse by Shelf Tag",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Category Filter Tag Pills
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                orderedCategoryFilters.forEach { filter ->
                                    val isChosen = activeFilter == filter
                                    val count = BookshelfViewModel.applyFilterAndSort(
                                        books = activeBooks,
                                        query = "",
                                        filter = filter,
                                        sort = selectedSort
                                    ).size
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (isChosen) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            glassPillSurfaceColor(isDark)
                                        },
                                        border = if (isChosen) null else BorderStroke(
                                            1.dp,
                                            glassBorderBrush(isDark)
                                        ),
                                        modifier = Modifier
                                            .clickable { viewModel.setFilter(filter) }
                                            .testTag("filter_chip_${filter.name.lowercase()}")
                                    ) {
                                        Text(
                                            text = "${filter.label} ($count)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isChosen) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        append("$filteredCount book${if (filteredCount == 1) "" else "s"} in ${activeFilter.label} • ")
                                        withStyle(SpanStyle(color = AmberStatusText, fontWeight = FontWeight.SemiBold)) {
                                            append("${selectedSort.label} order")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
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
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable(onClick = onOpenBookshelf)
                                        .testTag("categories_view_bookshelf_button")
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
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = "Open",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.NorthEast,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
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

    if (showAddWishlistDialog) {
        AddWishlistBookDialog(
            onDismiss = { showAddWishlistDialog = false },
            onAdd = { wishTitle, wishAuthor ->
                viewModel.addWishlistBook(wishTitle, wishAuthor)
                viewModel.setFilter(BookshelfFilter.WISHLIST)
                showAddWishlistDialog = false
            }
        )
    }
}
