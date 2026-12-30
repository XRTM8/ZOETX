package com.otium.zoet.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDirection
import com.otium.zoet.ui.theme.ZoetBorder
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otium.zoet.data.CatalogueItem
import com.otium.zoet.data.HistoryEntry
import com.otium.zoet.ui.HomeUiState
import com.otium.zoet.ui.components.CapsuleOption
import com.otium.zoet.ui.components.PosterCard
import com.otium.zoet.ui.components.QuickActionSheet
import com.otium.zoet.ui.components.ResumeWatchPill
import com.otium.zoet.ui.components.ZoetAnimatedPill
import com.otium.zoet.ui.components.ZoetCapsuleStyle
import com.otium.zoet.ui.components.ZoetPosterSkeletonGrid
import com.otium.zoet.ui.components.ZoetSegmentedCapsule
import com.otium.zoet.ui.components.ZoetSlidingPillRow
import com.otium.zoet.ui.components.ZoetStatusState
import com.otium.zoet.ui.theme.ZoetBorderStrong
import com.otium.zoet.ui.theme.ZoetPrimary
import com.otium.zoet.ui.theme.ZoetSurfaceElevated
import com.otium.zoet.ui.theme.ZoetSurfaceVariant
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    history: List<HistoryEntry>,
    favourites: List<CatalogueItem>,
    gridState: LazyGridState,
    onSwitchKind: (String) -> Unit,
    onSelectSort: (String) -> Unit = {},
    onSelectGenre: (String) -> Unit = {},
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onToggleFavourite: (CatalogueItem) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onResumeHistory: (HistoryEntry) -> Unit,
    onItemClick: (CatalogueItem) -> Unit
) {
    val scope = rememberCoroutineScope()
    val pullState = rememberPullToRefreshState()
    var quickActionItem by remember { mutableStateOf<Pair<CatalogueItem, Boolean>?>(null) }

    val kindOptions = remember {
        listOf(
            CapsuleOption("series", "المسلسلات"),
            CapsuleOption("movies", "الأفلام")
        )
    }
    val sortOptions = remember {
        listOf(
            CapsuleOption("desc", "الأحدث"),
            CapsuleOption("r_desc", "الإصدار"),
            CapsuleOption("views_desc", "الأكثر مشاهدة"),
            CapsuleOption("stars_desc", "الأعلى تقييماً")
        )
    }

    val shouldLoadMore by remember(state.items.size, state.hasNext, state.isAppending, state.error) {
        derivedStateOf {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            state.hasNext &&
                !state.isAppending &&
                state.error == null &&
                state.items.isNotEmpty() &&
                info.totalItemsCount > 0 &&
                lastVisible >= (info.totalItemsCount - 10).coerceAtLeast(0)
        }
    }

    val showScrollTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex >= 4 }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore()
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val gridBottomPadding = 116.dp + navBottom

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp
        val minCardSize = if (isWide) 168.dp else 148.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Single clean header row: ZOET + Kind capsule + compact Sort trigger (no 4-pill row clipping!)
            var sortMenuExpanded by remember { mutableStateOf(false) }
            val currentSortLabel = sortOptions.firstOrNull { it.value == state.selectedSort }?.label ?: "الأحدث"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZoetSegmentedCapsule(
                    options = kindOptions,
                    selected = state.kind,
                    onSelect = { onSwitchKind(it) },
                    style = ZoetCapsuleStyle.PRIMARY,
                    height = 36.dp,
                    modifier = Modifier.width(178.dp)
                )

                Box {
                    Surface(
                        color = ZoetSurfaceElevated,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, ZoetBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { sortMenuExpanded = true }
                    ) {
                        Text(
                            text = "$currentSortLabel ▾",
                            style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Rtl),
                            color = ZoetPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                    androidx.compose.material3.DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = Color(0xFF141414),
                        border = BorderStroke(1.dp, Color(0xFF282828)),
                        modifier = Modifier.width(158.dp)
                    ) {
                        sortOptions.forEach { opt ->
                            val active = opt.value == state.selectedSort
                            androidx.compose.material3.DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (active) "${opt.label}  ✓" else opt.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                                        color = if (active) Color(0xFFF2F2F0) else Color(0xFFC4C4C0),
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                },
                                onClick = {
                                    sortMenuExpanded = false
                                    onSelectSort(opt.value)
                                }
                            )
                        }
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = state.isLoading && state.items.isNotEmpty(),
                onRefresh = onRetry,
                state = pullState,
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = pullState,
                        isRefreshing = state.isLoading && state.items.isNotEmpty(),
                        containerColor = ZoetSurfaceElevated,
                        color = ZoetPrimary,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) {
                when {
                    state.isLoading && state.items.isEmpty() -> {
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
                    state.error != null && state.items.isEmpty() -> {
                        ZoetStatusState(
                            icon = Icons.Default.CloudOff,
                            title = "تعذر تحميل القائمة",
                            subtitle = state.error,
                            actionLabel = "إعادة المحاولة",
                            onAction = onRetry,
                            modifier = Modifier.padding(bottom = 96.dp)
                        )
                    }
                    state.items.isEmpty() -> {
                        ZoetStatusState(
                            icon = Icons.Default.VideoLibrary,
                            title = "لا توجد أعمال متاحة حالياً",
                            actionLabel = "تحديث",
                            onAction = onRetry,
                            modifier = Modifier.padding(bottom = 96.dp)
                        )
                    }
                    else -> {
                        LazyVerticalGrid(
                            state = gridState,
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
                            val recentHistory = history.take(4)
                            if (recentHistory.isNotEmpty()) {
                                item(
                                    key = "resume_watch_section",
                                    span = { GridItemSpan(maxLineSpan) },
                                    contentType = { "resume" }
                                ) {
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = true,
                                        enter = fadeIn() + slideInVertically { -it / 4 },
                                        exit = fadeOut() + slideOutVertically { -it / 4 }
                                    ) {
                                        if (recentHistory.size == 1) {
                                            val latest = recentHistory.first()
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 4.dp)
                                            ) {
                                                ResumeWatchPill(
                                                    entry = latest,
                                                    onClick = { onResumeHistory(latest) },
                                                    onLongClick = {
                                                        quickActionItem = CatalogueItem(
                                                            id = latest.id,
                                                            title = latest.title,
                                                            poster = latest.poster,
                                                            url = latest.url,
                                                            kind = latest.kind
                                                        ) to true
                                                    },
                                                    modifier = Modifier.widthIn(max = 560.dp)
                                                )
                                            }
                                        } else {
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 4.dp)
                                            ) {
                                                items(
                                                    recentHistory,
                                                    key = { "${it.url}#${it.episodeNumber}" }
                                                ) { entry ->
                                                    ResumeWatchPill(
                                                        entry = entry,
                                                        onClick = { onResumeHistory(entry) },
                                                        onLongClick = {
                                                            quickActionItem = CatalogueItem(
                                                                id = entry.id,
                                                                title = entry.title,
                                                                poster = entry.poster,
                                                                url = entry.url,
                                                                kind = entry.kind
                                                            ) to true
                                                        },
                                                        modifier = Modifier.width(if (isWide) 320.dp else 292.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            items(state.items, key = { it.url }, contentType = { "poster" }) { item ->
                                PosterCard(
                                    item = item,
                                    onClick = { onItemClick(item) },
                                    onLongClick = { quickActionItem = item to false }
                                )
                            }

                            if (state.isAppending) {
                                item(
                                    key = "append_loading",
                                    span = { GridItemSpan(maxLineSpan) },
                                    contentType = { "footer" }
                                ) {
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
                            } else if (state.error != null) {
                                item(
                                    key = "append_error",
                                    span = { GridItemSpan(maxLineSpan) },
                                    contentType = { "footer" }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ZoetAnimatedPill(
                                            label = "تعذر تحميل المزيد — إعادة المحاولة",
                                            icon = Icons.Default.Refresh,
                                            onClick = onLoadMore
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showScrollTop,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 88.dp + navBottom)
        ) {
            Surface(
                shape = CircleShape,
                border = BorderStroke(1.dp, ZoetBorderStrong),
                shadowElevation = 6.dp
            ) {
                SmallFloatingActionButton(
                    onClick = { scope.launch { gridState.animateScrollToItem(0) } },
                    shape = CircleShape,
                    containerColor = ZoetSurfaceVariant,
                    contentColor = ZoetPrimary
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "للأعلى")
                }
            }
        }
    }

    quickActionItem?.let { (item, fromHistory) ->
        QuickActionSheet(
            item = item,
            isFavourite = favourites.any { it.url == item.url || it.id == item.id },
            showRemoveHistory = fromHistory,
            onToggleFavourite = { onToggleFavourite(item) },
            onRemoveHistory = { onRemoveHistory(item.url) },
            onDismiss = { quickActionItem = null }
        )
    }
}
