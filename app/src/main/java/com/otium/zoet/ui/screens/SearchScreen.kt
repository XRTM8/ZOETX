package com.otium.zoet.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.otium.zoet.data.CatalogueItem
import com.otium.zoet.data.CategoryItem
import com.otium.zoet.ui.SearchUiState
import com.otium.zoet.ui.components.CapsuleOption
import com.otium.zoet.ui.components.PosterCard
import com.otium.zoet.ui.components.QuickActionSheet
import com.otium.zoet.ui.components.ZoetAnimatedPill
import com.otium.zoet.ui.components.ZoetCapsuleStyle
import com.otium.zoet.ui.components.ZoetPosterSkeletonGrid
import com.otium.zoet.ui.components.ZoetSegmentedCapsule
import com.otium.zoet.ui.components.ZoetStatusState
import com.otium.zoet.ui.theme.ZoetBorder
import com.otium.zoet.ui.theme.ZoetPrimary
import com.otium.zoet.ui.theme.ZoetSurface
import com.otium.zoet.ui.theme.ZoetTextSecondary
import com.otium.zoet.ui.util.ZoetBidi
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    state: SearchUiState,
    categories: List<CategoryItem> = emptyList(),
    favourites: List<CatalogueItem> = emptyList(),
    recentSearches: List<String> = emptyList(),
    focusRequestTrigger: Int = 0,
    onClearRecentSearches: (() -> Unit)? = null,
    onQueryChange: (String) -> Unit,
    onSearch: (String?) -> Unit,
    onLoadMore: () -> Unit = {},
    onSelectCategory: (CategoryItem) -> Unit = {},
    onClearCategory: () -> Unit = {},
    onSelectCategoryKind: (String) -> Unit = {},
    onLoadMoreCategory: () -> Unit = {},
    onToggleFavourite: (CatalogueItem) -> Unit = {},
    onItemClick: (CatalogueItem) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val categoryGridState = rememberLazyGridState()
    val resultsGridState = rememberLazyGridState()
    var quickActionItem by remember { mutableStateOf<CatalogueItem?>(null) }
    var resultTypeFilter by remember(state.query) { mutableStateOf("all") }

    val activeCategory = state.selectedCategory
    val browsingCategory = state.query.isBlank() && activeCategory != null
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val gridBottomPadding = 116.dp + navBottom

    val kindFilterOptions = remember {
        listOf(
            CapsuleOption("series", "مسلسلات"),
            CapsuleOption("movies", "أفلام")
        )
    }

    val resultFilterOptions = remember {
        listOf(
            CapsuleOption("all", "الكل"),
            CapsuleOption("series", "مسلسلات"),
            CapsuleOption("movies", "أفلام")
        )
    }

    val hasMixedKinds = remember(state.items) {
        val kinds = state.items.map { it.kind }.toSet()
        "series" in kinds && "movies" in kinds
    }

    val filteredSearchItems = remember(state.items, resultTypeFilter, hasMixedKinds) {
        if (!hasMixedKinds || resultTypeFilter == "all") state.items
        else state.items.filter { it.kind == resultTypeFilter }
    }

    val shouldLoadMore by remember(
        state.items.size,
        state.hasNext,
        state.isAppending,
        state.categoryItems.size,
        state.categoryHasNext,
        state.isCategoryAppending,
        browsingCategory
    ) {
        derivedStateOf {
            val info = if (browsingCategory) categoryGridState.layoutInfo else resultsGridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            if (browsingCategory) {
                state.categoryHasNext &&
                    !state.isCategoryAppending &&
                    state.categoryItems.isNotEmpty() &&
                    info.totalItemsCount > 0 &&
                    lastVisible >= (info.totalItemsCount - 6).coerceAtLeast(0)
            } else {
                state.hasNext &&
                    !state.isAppending &&
                    state.items.isNotEmpty() &&
                    info.totalItemsCount > 0 &&
                    lastVisible >= (info.totalItemsCount - 6).coerceAtLeast(0)
            }
        }
    }

    var lastAutoSearched by remember { mutableStateOf(state.query.trim()) }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            if (browsingCategory) onLoadMoreCategory() else onLoadMore()
        }
    }

    LaunchedEffect(focusRequestTrigger) {
        if (focusRequestTrigger > 0) {
            delay(80)
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    LaunchedEffect(state.query) {
        val trimmed = state.query.trim()
        if (trimmed.isEmpty()) {
            lastAutoSearched = ""
        } else if (trimmed.length >= 2 && trimmed != lastAutoSearched) {
            delay(450)
            lastAutoSearched = trimmed
            onSearch(null)
        }
    }

    val viewMode = when {
        browsingCategory -> "category"
        state.isLoading -> "loading"
        state.error != null && state.items.isEmpty() -> "error"
        state.hasSearched && state.items.isEmpty() && state.query.isNotBlank() -> "empty"
        state.query.isBlank() -> "browse"
        else -> "results"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp
        val minCardSize = if (isWide) 168.dp else 148.dp

        Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = "ابحث عن فيلم أو مسلسل…",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDirection = TextDirection.Rtl
                        ),
                        color = ZoetTextSecondary
                    )
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    textDirection = TextDirection.Content
                ),
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ZoetSurface,
                    unfocusedContainerColor = ZoetSurface,
                    focusedBorderColor = ZoetPrimary,
                    unfocusedBorderColor = ZoetBorder,
                    cursorColor = ZoetPrimary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    val trimmed = state.query.trim()
                    if (trimmed.isNotEmpty()) {
                        lastAutoSearched = trimmed
                        keyboardController?.hide()
                        onSearch(null)
                    }
                }),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.query.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    lastAutoSearched = ""
                                    onQueryChange("")
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "مسح", tint = ZoetTextSecondary)
                            }
                        }
                        IconButton(
                            onClick = {
                                val trimmed = state.query.trim()
                                if (trimmed.isNotEmpty()) {
                                    lastAutoSearched = trimmed
                                    keyboardController?.hide()
                                    onSearch(null)
                                }
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "بحث", tint = ZoetPrimary)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .focusRequester(focusRequester)
            )

            if (recentSearches.isNotEmpty() && state.query.isBlank() && !browsingCategory && !state.isLoading) {
                val dedupedRecents = remember(recentSearches) {
                    ZoetBidi.dedupeRecentSearches(recentSearches)
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    items(dedupedRecents, key = { it }) { q ->
                        ZoetAnimatedPill(
                            label = q,
                            icon = Icons.Default.History,
                            height = 36.dp,
                            onClick = {
                                lastAutoSearched = q.trim()
                                keyboardController?.hide()
                                onSearch(q)
                            }
                        )
                    }
                    if (onClearRecentSearches != null) {
                        item(key = "clear_recents") {
                            Surface(
                                color = Color.Transparent,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Color(0xFF282828)),
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(CircleShape)
                                    .clickable { onClearRecentSearches() }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = "مسح",
                                        style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Rtl),
                                        color = Color(0xFFA8BFB8)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = viewMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "search_mode",
                modifier = Modifier.fillMaxSize()
            ) { mode ->
                when (mode) {
                    "category" -> {
                        val cat = activeCategory ?: return@AnimatedContent
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, end = 16.dp, top = 2.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    IconButton(onClick = onClearCategory, modifier = Modifier.size(48.dp)) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "رجوع للفئات",
                                            tint = Color.White
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            textDirection = TextDirection.Rtl
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                ZoetSegmentedCapsule(
                                    options = kindFilterOptions,
                                    selected = state.categoryKind,
                                    onSelect = onSelectCategoryKind,
                                    style = ZoetCapsuleStyle.PRIMARY,
                                    height = 34.dp,
                                    horizontalPadding = 8.dp,
                                    modifier = Modifier.width(152.dp)
                                )
                            }

                            when {
                                state.isCategoryLoading -> {
                                    ZoetPosterSkeletonGrid(
                                        minCardSize = minCardSize,
                                        contentPadding = PaddingValues(
                                            start = 14.dp,
                                            end = 14.dp,
                                            top = 4.dp,
                                            bottom = gridBottomPadding
                                        )
                                    )
                                }
                                state.categoryError != null && state.categoryItems.isEmpty() -> {
                                    ZoetStatusState(
                                        icon = Icons.Default.CloudOff,
                                        title = "تعذر تحميل الفئة",
                                        subtitle = state.categoryError,
                                        actionLabel = "إعادة المحاولة",
                                        onAction = { onSelectCategory(cat) },
                                        modifier = Modifier.padding(bottom = 96.dp)
                                    )
                                }
                                state.categoryItems.isEmpty() -> {
                                    ZoetStatusState(
                                        icon = Icons.Default.SearchOff,
                                        title = "لا توجد أعمال في هذه الفئة",
                                        modifier = Modifier.padding(bottom = 96.dp)
                                    )
                                }
                                else -> {
                                    LazyVerticalGrid(
                                        state = categoryGridState,
                                        columns = GridCells.Adaptive(minSize = minCardSize),
                                        contentPadding = PaddingValues(
                                            start = 14.dp,
                                            end = 14.dp,
                                            top = 4.dp,
                                            bottom = gridBottomPadding
                                        ),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(18.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(
                                            state.categoryItems,
                                            key = { it.url },
                                            contentType = { "poster" }
                                        ) { item ->
                                            PosterCard(
                                                item = item,
                                                onClick = { onItemClick(item) },
                                                onLongClick = { quickActionItem = item }
                                            )
                                        }
                                        if (state.isCategoryAppending) {
                                            item(span = { GridItemSpan(maxLineSpan) }, contentType = { "footer" }) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(16.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    CircularProgressIndicator(
                                                        color = ZoetPrimary,
                                                        strokeWidth = 2.5.dp,
                                                        modifier = Modifier.size(26.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    "loading" -> {
                        ZoetPosterSkeletonGrid(
                            minCardSize = minCardSize,
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 8.dp,
                                bottom = gridBottomPadding
                            )
                        )
                    }
                    "error" -> {
                        ZoetStatusState(
                            icon = Icons.Default.CloudOff,
                            title = "فشل البحث",
                            subtitle = state.error,
                            actionLabel = "إعادة المحاولة",
                            onAction = { onSearch(state.query) },
                            modifier = Modifier.padding(bottom = 96.dp)
                        )
                    }
                    "empty" -> {
                        ZoetStatusState(
                            icon = Icons.Default.SearchOff,
                            title = "لا توجد نتائج لـ \"${state.query.trim()}\"",
                            subtitle = "جرّب كلمة بحث مختلفة أو تصفّح الفئات",
                            actionLabel = "مسح البحث",
                            onAction = {
                                lastAutoSearched = ""
                                onQueryChange("")
                            },
                            modifier = Modifier.padding(bottom = 96.dp)
                        )
                    }
                    "browse" -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = if (isWide) 180.dp else 156.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = gridBottomPadding
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (categories.isNotEmpty()) {
                                item(
                                    key = "categories_header",
                                    span = { GridItemSpan(maxLineSpan) },
                                    contentType = { "header" }
                                ) {
                                    Text(
                                        text = "تصفّح حسب الفئة",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            textDirection = TextDirection.Rtl
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = ZoetTextSecondary,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                }
                                items(
                                    categories,
                                    key = { "cat:${it.id}" },
                                    contentType = { "category" }
                                ) { cat ->
                                    MinimalPatternCategoryCard(
                                        category = cat,
                                        onClick = {
                                            keyboardController?.hide()
                                            onSelectCategory(cat)
                                        }
                                    )
                                }
                            } else {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    ZoetStatusState(
                                        icon = Icons.Default.Search,
                                        title = "ابدأ بالبحث",
                                        subtitle = "اكتب اسم الفيلم أو المسلسل الذي تبحث عنه",
                                        modifier = Modifier.padding(top = 64.dp)
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (hasMixedKinds) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                ) {
                                    ZoetSegmentedCapsule(
                                        options = resultFilterOptions,
                                        selected = resultTypeFilter,
                                        onSelect = { resultTypeFilter = it },
                                        style = ZoetCapsuleStyle.TONAL,
                                        height = 36.dp,
                                        modifier = Modifier.widthIn(max = 280.dp)
                                    )
                                }
                            }
                            LazyVerticalGrid(
                                state = resultsGridState,
                                columns = GridCells.Adaptive(minSize = minCardSize),
                                contentPadding = PaddingValues(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = 8.dp,
                                    bottom = gridBottomPadding
                                ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    filteredSearchItems,
                                    key = { it.url },
                                    contentType = { "poster" }
                                ) { item ->
                                    PosterCard(
                                        item = item,
                                        onClick = { onItemClick(item) },
                                        onLongClick = { quickActionItem = item }
                                    )
                                }
                                if (state.isAppending) {
                                    item(span = { GridItemSpan(maxLineSpan) }, contentType = { "footer" }) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = ZoetPrimary,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(26.dp)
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

    quickActionItem?.let { item ->
        QuickActionSheet(
            item = item,
            isFavourite = favourites.any { it.url == item.url || it.id == item.id },
            showRemoveHistory = false,
            onToggleFavourite = { onToggleFavourite(item) },
            onRemoveHistory = {},
            onDismiss = { quickActionItem = null }
        )
    }
}

/**
 * Editorial minimal category card: muted dark tint + ultra-subtle Canvas
 * geometric pattern (5.5% white opacity) + tactile press spring. Zero emoji, zero neon.
 */
@Composable
private fun MinimalPatternCategoryCard(
    category: CategoryItem,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "cat_press"
    )
    val shape = RoundedCornerShape(14.dp)

    Surface(
        shape = shape,
        color = Color(0xFF131313),
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (pressed) 0.18f else 0.08f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF161616), Color(0xFF0E0E0E))
                    )
                )
        ) {
            Icon(
                imageVector = categoryIconForName(category.name),
                contentDescription = null,
                tint = Color(0xFFA8BFB8).copy(alpha = 0.24f),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 14.dp)
                    .size(22.dp)
            )
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    textDirection = TextDirection.Rtl
                ),
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFF2F2F0),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(horizontal = 16.dp)
            )
        }
    }
}

private fun categoryIconForName(name: String): androidx.compose.ui.graphics.vector.ImageVector {
    val n = name.trim()
    return when {
        n.contains("اكشن") || n.contains("أكشن") -> androidx.compose.material.icons.Icons.Outlined.Bolt
        n.contains("اثارة") || n.contains("إثارة") -> androidx.compose.material.icons.Icons.Outlined.Whatshot
        n.contains("جريمة") -> androidx.compose.material.icons.Icons.Outlined.Gavel
        n.contains("دراما") -> androidx.compose.material.icons.Icons.Outlined.TheaterComedy
        n.contains("رعب") -> androidx.compose.material.icons.Icons.Outlined.NightsStay
        n.contains("رومانسي") -> androidx.compose.material.icons.Icons.Outlined.FavoriteBorder
        n.contains("خيال علمي") -> androidx.compose.material.icons.Icons.Outlined.RocketLaunch
        n.contains("خيالي") -> androidx.compose.material.icons.Icons.Outlined.AutoAwesome
        n.contains("كوميدي") -> androidx.compose.material.icons.Icons.Outlined.SentimentSatisfied
        n.contains("مغامرة") -> androidx.compose.material.icons.Icons.Outlined.Explore
        n.contains("غموض") -> androidx.compose.material.icons.Icons.Outlined.Visibility
        n.contains("وثائقي") -> androidx.compose.material.icons.Icons.AutoMirrored.Outlined.MenuBook
        n.contains("رسوم") -> androidx.compose.material.icons.Icons.Outlined.Palette
        n.contains("رياضي") -> androidx.compose.material.icons.Icons.Outlined.SportsSoccer
        else -> androidx.compose.material.icons.Icons.Outlined.Movie
    }
}
