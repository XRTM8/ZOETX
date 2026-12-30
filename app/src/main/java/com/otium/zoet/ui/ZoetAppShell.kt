package com.otium.zoet.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.otium.zoet.data.AppUpdateInfo
import com.otium.zoet.data.CatalogueItem
import com.otium.zoet.data.HistoryEntry
import com.otium.zoet.data.StreamSource
import com.otium.zoet.data.SubtitleTrack
import com.otium.zoet.data.UpdateChecker
import com.otium.zoet.ui.components.FloatingNavBar
import com.otium.zoet.ui.components.OfflineBanner
import com.otium.zoet.ui.components.ZoetTab
import com.otium.zoet.ui.screens.DetailScreen
import com.otium.zoet.ui.screens.HomeScreen
import com.otium.zoet.ui.screens.LibraryScreen
import com.otium.zoet.ui.screens.PlayerScreen
import com.otium.zoet.ui.screens.SearchScreen
import com.otium.zoet.ui.theme.ZoetBackground
import kotlinx.coroutines.launch

@Composable
fun ZoetAppShell(
    viewModel: ZoetViewModel,
    onEnterPip: () -> Unit
) {
    val homeState by viewModel.homeState.collectAsState()
    val searchState by viewModel.searchState.collectAsState()
    val detailState by viewModel.detailState.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val favourites by viewModel.favourites.collectAsState()
    val history by viewModel.history.collectAsState()
    val episodeProgress by viewModel.episodeProgress.collectAsState()
    val preferredQuality by viewModel.preferredQuality.collectAsState()
    val preferredResizeMode by viewModel.preferredResizeMode.collectAsState()
    val subtitleSizePreset by viewModel.subtitleSizePreset.collectAsState()
    val subtitlePositionPreset by viewModel.subtitlePositionPreset.collectAsState()
    val recentSearches by viewModel.recentSearches.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()

    val seriesGridState = rememberLazyGridState()
    val moviesGridState = rememberLazyGridState()
    val activeHomeGridState = if (homeState.kind == "movies") moviesGridState else seriesGridState
    var currentTab by rememberSaveable { mutableStateOf(ZoetTab.HOME) }
    var searchFocusTrigger by remember { mutableIntStateOf(0) }
    val detailStack = remember { mutableStateListOf<CatalogueItem>() }
    val activeDetailItem = detailStack.lastOrNull()
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }

    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        availableUpdate = UpdateChecker.checkForUpdate()
    }

    fun openDetail(item: CatalogueItem) {
        if (detailStack.lastOrNull()?.url != item.url) {
            detailStack.add(item)
        }
        viewModel.loadDetail(item)
    }

    fun popDetail() {
        if (detailStack.isNotEmpty()) {
            detailStack.removeAt(detailStack.lastIndex)
            val prev = detailStack.lastOrNull()
            if (prev != null && detailState.item?.url != prev.url) {
                viewModel.loadDetail(prev)
            }
        }
    }

    if (playerState.isActive) {
        val savedPos = history.firstOrNull {
            it.url == playerState.item?.url && it.episodeNumber == playerState.episodeNumber
        }?.positionMs ?: 0L
        val sameSeriesDetail = detailState.item?.url == playerState.item?.url
        val episodes = if (sameSeriesDetail) detailState.detail?.episodes.orEmpty() else emptyList()
        val currentEpIdx = episodes.indexOfFirst { it.number == playerState.episodeNumber }
        val prevEp = if (currentEpIdx > 0) episodes[currentEpIdx - 1] else null
        val nextEp = if (currentEpIdx >= 0 && currentEpIdx + 1 < episodes.size) episodes[currentEpIdx + 1] else null

        PlayerScreen(
            title = playerState.title,
            streams = playerState.streams,
            subtitles = playerState.subtitles,
            introRanges = playerState.introRanges,
            onRefreshExpired = { viewModel.refreshExpiredMedia() },
            preferredQuality = preferredQuality,
            initialResizeMode = preferredResizeMode,
            subtitleSizePreset = subtitleSizePreset,
            subtitlePositionPreset = subtitlePositionPreset,
            initialPositionMs = savedPos,
            episodes = episodes,
            currentEpisodeNumber = playerState.episodeNumber,
            episodeProgress = episodeProgress,
            hasPreviousEpisode = prevEp != null,
            hasNextEpisode = nextEp != null,
            isLoading = playerState.isLoading,
            error = playerState.error,
            onBack = { viewModel.closePlayer() },
            onRetry = {
                val item = playerState.item
                if (item != null && playerState.episodeUrl.isNotEmpty()) {
                    viewModel.startPlayback(
                        item = item,
                        targetUrl = playerState.episodeUrl,
                        title = playerState.title,
                        epNum = playerState.episodeNumber,
                        epTitle = playerState.episodeTitle
                    )
                }
            },
            onPreviousEpisode = {
                val item = playerState.item
                if (item != null && prevEp != null) {
                    viewModel.startPlayback(
                        item = item,
                        targetUrl = prevEp.url,
                        title = "${item.title} - ${prevEp.title.ifEmpty { "الحلقة ${prevEp.number}" }}",
                        epNum = prevEp.number,
                        epTitle = prevEp.title
                    )
                }
            },
            onNextEpisode = {
                val item = playerState.item
                if (item != null && nextEp != null) {
                    viewModel.startPlayback(
                        item = item,
                        targetUrl = nextEp.url,
                        title = "${item.title} - ${nextEp.title.ifEmpty { "الحلقة ${nextEp.number}" }}",
                        epNum = nextEp.number,
                        epTitle = nextEp.title
                    )
                }
            },
            onSelectEpisode = { ep ->
                val item = playerState.item
                if (item != null) {
                    viewModel.startPlayback(
                        item = item,
                        targetUrl = ep.url,
                        title = "${item.title} - ${ep.title.ifEmpty { "الحلقة ${ep.number}" }}",
                        epNum = ep.number,
                        epTitle = ep.title
                    )
                }
            },
            onSelectQuality = { viewModel.savePreferredQuality(it) },
            onSelectResizeMode = { viewModel.savePreferredResizeMode(it) },
            onSelectSubtitleSize = { viewModel.saveSubtitleSizePreset(it) },
            onSelectSubtitlePosition = { viewModel.saveSubtitlePositionPreset(it) },
            onEnterPip = onEnterPip,
            onSavePosition = { pos, dur ->
                if (nextEp != null && dur > 0L && (dur - pos) in 1L..150_000L) {
                    viewModel.prefetchNextEpisode(nextEp.url)
                }
                playerState.item?.let { item ->
                    viewModel.saveHistory(
                        HistoryEntry(
                            id = item.id,
                            title = item.title,
                            poster = item.poster,
                            url = item.url,
                            kind = item.kind,
                            episodeNumber = playerState.episodeNumber,
                            episodeTitle = playerState.episodeTitle,
                            episodeUrl = playerState.episodeUrl,
                            positionMs = pos,
                            durationMs = dur
                        )
                    )
                }
            }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZoetBackground)
            .statusBarsPadding()
    ) {
        if (activeDetailItem != null) {
            AnimatedContent(
                targetState = activeDetailItem,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "detail_transition"
            ) { detailItem ->
                val isFav = favourites.any { it.url == detailItem.url || it.id == detailItem.id }
                val lastEp = history.firstOrNull {
                    it.url == detailItem.url || it.id == detailItem.id
                }?.episodeNumber ?: 0
                DetailScreen(
                    state = detailState,
                    isFavourite = isFav,
                    lastWatchedEpisode = lastEp,
                    episodeProgress = episodeProgress,
                    onBack = { popDetail() },
                    onRetry = { viewModel.loadDetail(detailItem) },
                    onToggleFavourite = { viewModel.toggleFavourite(it) },
                    onPlayMovie = { item ->
                        viewModel.startPlayback(
                            item = item,
                            targetUrl = item.url,
                            title = item.title,
                            preloadedStreams = detailState.detail?.streams.orEmpty(),
                            preloadedSubtitles = detailState.detail?.subtitles.orEmpty()
                        )
                    },
                    onPlayEpisode = { item, ep ->
                        viewModel.startPlayback(
                            item = item,
                            targetUrl = ep.url,
                            title = "${item.title} - ${ep.title.ifEmpty { "الحلقة ${ep.number}" }}",
                            epNum = ep.number,
                            epTitle = ep.title
                        )
                    },
                    onSelectSimilar = { sim -> openDetail(sim) }
                )
            }
        } else {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(130)) },
                label = "main_tab_transition"
            ) { tab ->
                when (tab) {
                    ZoetTab.HOME -> HomeScreen(
                        state = homeState,
                        history = history,
                        favourites = favourites,
                        gridState = activeHomeGridState,
                        onSwitchKind = { viewModel.switchKind(it) },
                        onSelectSort = { viewModel.selectSort(it) },
                        onSelectGenre = { viewModel.selectGenre(it) },
                        onLoadMore = { viewModel.loadHome(reset = false) },
                        onRetry = { viewModel.loadHome(reset = true) },
                        onToggleFavourite = { viewModel.toggleFavourite(it) },
                        onRemoveHistory = { viewModel.removeHistory(it) },
                        onResumeHistory = { entry ->
                            val item = CatalogueItem(
                                id = entry.id,
                                title = entry.title,
                                poster = entry.poster,
                                url = entry.url,
                                kind = entry.kind
                            )
                            if (entry.episodeUrl.isNotEmpty()) {
                                if (item.kind != "movies") {
                                    if (detailStack.lastOrNull()?.url != item.url) {
                                        detailStack.add(item)
                                    }
                                    if (detailState.item?.url != item.url) {
                                        viewModel.loadDetail(item)
                                    }
                                }
                                val title = if (entry.episodeNumber > 0) {
                                    "${entry.title} - ${entry.episodeTitle.ifEmpty { "الحلقة ${entry.episodeNumber}" }}"
                                } else entry.title
                                viewModel.startPlayback(
                                    item = item,
                                    targetUrl = entry.episodeUrl,
                                    title = title,
                                    epNum = entry.episodeNumber,
                                    epTitle = entry.episodeTitle
                                )
                            } else {
                                openDetail(item)
                            }
                        },
                        onItemClick = { item -> openDetail(item) }
                    )
                    ZoetTab.SEARCH -> SearchScreen(
                        state = searchState,
                        categories = homeState.categories,
                        favourites = favourites,
                        recentSearches = recentSearches,
                        focusRequestTrigger = searchFocusTrigger,
                        onClearRecentSearches = { viewModel.clearRecentSearches() },
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        onSearch = { viewModel.performSearch(it) },
                        onLoadMore = { viewModel.loadMoreSearch() },
                        onSelectCategory = { viewModel.selectSearchCategory(it) },
                        onClearCategory = { viewModel.clearSearchCategory() },
                        onSelectCategoryKind = { viewModel.setSearchCategoryKind(it) },
                        onLoadMoreCategory = { viewModel.loadMoreSearchCategory() },
                        onToggleFavourite = { viewModel.toggleFavourite(it) },
                        onItemClick = { item -> openDetail(item) }
                    )
                    ZoetTab.LIBRARY -> LibraryScreen(
                        favourites = favourites,
                        history = history,
                        availableUpdate = availableUpdate,
                        preferredQuality = preferredQuality,
                        onUpdateFound = { availableUpdate = it },
                        onSelectQuality = { q ->
                            if (q == null) viewModel.clearPreferredQuality() else viewModel.savePreferredQuality(q)
                        },
                        onResetQuality = { viewModel.clearPreferredQuality() },
                        onClearHistory = { viewModel.clearAllHistory() },
                        onExportBackup = { viewModel.exportBackupJson() },
                        onImportBackup = { viewModel.importBackupJson(it) },
                        onToggleFavourite = { viewModel.toggleFavourite(it) },
                        onRemoveHistory = { viewModel.removeHistory(it) },
                        onExploreHome = { currentTab = ZoetTab.HOME },
                        onPlayDownloaded = { meta ->
                            val item = CatalogueItem(
                                id = meta.itemUrl,
                                title = meta.seriesTitle,
                                poster = meta.poster,
                                url = meta.itemUrl,
                                kind = meta.kind
                            )
                            val title = if (meta.episodeNumber > 0) {
                                "${meta.seriesTitle} - ${meta.episodeTitle.ifBlank { "الحلقة ${meta.episodeNumber}" }}"
                            } else meta.seriesTitle
                            val localSubs = if (meta.subtitleLocalPath.isNotBlank()) {
                                listOf(
                                    SubtitleTrack(
                                        url = "file://${meta.subtitleLocalPath}",
                                        lang = meta.subtitleLang,
                                        label = meta.subtitleLabel
                                    )
                                )
                            } else emptyList()
                            viewModel.startPlayback(
                                item = item,
                                targetUrl = meta.episodeUrl.ifBlank { meta.streamUrl },
                                title = title,
                                epNum = meta.episodeNumber,
                                epTitle = meta.episodeTitle,
                                preloadedStreams = listOf(
                                    StreamSource(
                                        label = meta.quality.ifBlank { "أوفلاين" },
                                        url = meta.streamUrl
                                    )
                                ),
                                preloadedSubtitles = localSubs
                            )
                        },
                        onItemClick = { item -> openDetail(item) }
                    )
                }
            }

            FloatingNavBar(
                currentTab = currentTab,
                hasUpdateBadge = availableUpdate != null,
                onSelectTab = { tab ->
                    currentTab = tab
                    if (tab == ZoetTab.SEARCH) viewModel.ensureCategoriesLoaded()
                },
                onHomeReselect = { scope.launch { activeHomeGridState.animateScrollToItem(0) } },
                onSearchLongPress = {
                    currentTab = ZoetTab.SEARCH
                    viewModel.ensureCategoriesLoaded()
                    searchFocusTrigger++
                }
            )
        }

        OfflineBanner(
            visible = !isOnline,
            onRetry = { viewModel.refreshNetworkStatus() },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(10f)
                .padding(top = 8.dp)
        )
    }
}
