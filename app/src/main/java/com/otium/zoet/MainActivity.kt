package com.otium.zoet

import android.app.PictureInPictureParams
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.krmzi.app.RustApi
import com.otium.zoet.data.AppUpdateInfo
import com.otium.zoet.data.CatalogueItem
import com.otium.zoet.data.HistoryEntry
import com.otium.zoet.data.UpdateChecker
import com.otium.zoet.ui.ZoetViewModel
import com.otium.zoet.ui.screens.DetailScreen
import com.otium.zoet.ui.screens.HomeScreen
import com.otium.zoet.ui.screens.LibraryScreen
import com.otium.zoet.ui.screens.PlayerScreen
import com.otium.zoet.ui.screens.SearchScreen
import com.otium.zoet.ui.theme.ZoetBackground
import com.otium.zoet.ui.theme.ZoetBorder
import com.otium.zoet.ui.theme.ZoetSurfaceVariant
import com.otium.zoet.ui.theme.ZoetTheme
import kotlinx.coroutines.launch

private enum class Tab { HOME, SEARCH, LIBRARY }

class MainActivity : ComponentActivity() {
    private val viewModel: ZoetViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZoetTheme {
                ZoetAppShell(
                    viewModel = viewModel,
                    onEnterPip = { enterPipMode() }
                )
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_BACKGROUND) {
            runCatching { RustApi.trimMemory() }
        }
    }

    private fun enterPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }
    }
}

@Composable
private fun ZoetAppShell(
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
    val recentSearches by viewModel.recentSearches.collectAsState()

    val homeGridState = rememberLazyGridState()
    var currentTab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var searchFocusTrigger by remember { mutableIntStateOf(0) }
    var activeDetailItem by remember { mutableStateOf<CatalogueItem?>(null) }
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }

    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        availableUpdate = UpdateChecker.checkForUpdate()
    }

    if (playerState.isActive) {
        val savedPos = history.firstOrNull {
            it.url == playerState.item?.url && it.episodeNumber == playerState.episodeNumber
        }?.positionMs ?: 0L
        val episodes = detailState.detail?.episodes.orEmpty()
        val currentEpIdx = episodes.indexOfFirst { it.number == playerState.episodeNumber }
        val nextEp = if (currentEpIdx >= 0 && currentEpIdx + 1 < episodes.size) episodes[currentEpIdx + 1] else null

        PlayerScreen(
            title = playerState.title,
            streams = playerState.streams,
            subtitles = playerState.subtitles,
            preferredQuality = preferredQuality,
            initialPositionMs = savedPos,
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
            onSelectQuality = { viewModel.savePreferredQuality(it) },
            onEnterPip = onEnterPip,
            onSavePosition = { pos, dur ->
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

    Scaffold(
        containerColor = ZoetBackground,
        bottomBar = {
            if (activeDetailItem == null) {
                Surface(color = ZoetBackground) {
                    Column {
                        HorizontalDivider(color = ZoetBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZoetNavTab(
                                label = "الرئيسية",
                                icon = Icons.Default.Home,
                                selected = currentTab == Tab.HOME,
                                onClick = {
                                    if (currentTab == Tab.HOME) {
                                        scope.launch { homeGridState.animateScrollToItem(0) }
                                    } else {
                                        currentTab = Tab.HOME
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            ZoetNavTab(
                                label = "البحث",
                                icon = Icons.Default.Search,
                                selected = currentTab == Tab.SEARCH,
                                onClick = { currentTab = Tab.SEARCH },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    currentTab = Tab.SEARCH
                                    searchFocusTrigger++
                                },
                                modifier = Modifier.weight(1f)
                            )
                            ZoetNavTab(
                                label = "مكتبتي",
                                icon = Icons.Default.Bookmarks,
                                selected = currentTab == Tab.LIBRARY,
                                showBadge = availableUpdate != null,
                                onClick = { currentTab = Tab.LIBRARY },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val detailItem = activeDetailItem
            if (detailItem != null) {
                val isFav = favourites.any { it.url == detailItem.url || it.id == detailItem.id }
                val lastEp = history.firstOrNull { it.url == detailItem.url || it.id == detailItem.id }?.episodeNumber ?: 0
                DetailScreen(
                    state = detailState,
                    isFavourite = isFav,
                    lastWatchedEpisode = lastEp,
                    episodeProgress = episodeProgress,
                    onBack = { activeDetailItem = null },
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
                    }
                )
            } else {
                when (currentTab) {
                    Tab.HOME -> HomeScreen(
                        state = homeState,
                        history = history,
                        favourites = favourites,
                        gridState = homeGridState,
                        onSwitchKind = { viewModel.switchKind(it) },
                        onLoadMore = { viewModel.loadHome(reset = false) },
                        onRetry = { viewModel.loadHome(reset = true) },
                        onToggleFavourite = { viewModel.toggleFavourite(it) },
                        onRemoveHistory = { viewModel.removeHistory(it) },
                        onItemClick = { item ->
                            activeDetailItem = item
                            viewModel.loadDetail(item)
                        }
                    )
                    Tab.SEARCH -> SearchScreen(
                        state = searchState,
                        recentSearches = recentSearches,
                        focusRequestTrigger = searchFocusTrigger,
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        onSearch = { viewModel.performSearch(it) },
                        onToggleFavourite = { viewModel.toggleFavourite(it) },
                        onItemClick = { item ->
                            activeDetailItem = item
                            viewModel.loadDetail(item)
                        }
                    )
                    Tab.LIBRARY -> LibraryScreen(
                        favourites = favourites,
                        history = history,
                        availableUpdate = availableUpdate,
                        preferredQuality = preferredQuality,
                        onUpdateFound = { availableUpdate = it },
                        onResetQuality = { viewModel.clearPreferredQuality() },
                        onClearHistory = { viewModel.clearAllHistory() },
                        onItemClick = { item ->
                            activeDetailItem = item
                            viewModel.loadDetail(item)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ZoetNavTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    showBadge: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) ZoetSurfaceVariant else Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BadgedBox(
                badge = {
                    if (showBadge) {
                        Badge(containerColor = MaterialTheme.colorScheme.primary)
                    }
                }
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
