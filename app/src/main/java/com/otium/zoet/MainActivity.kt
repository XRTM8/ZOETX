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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.krmzi.app.RustApi
import com.otium.zoet.data.AppUpdateInfo
import com.otium.zoet.data.CatalogueItem
import com.otium.zoet.data.HistoryEntry
import com.otium.zoet.data.StreamSource
import com.otium.zoet.data.SubtitleTrack
import com.otium.zoet.data.UpdateChecker
import com.otium.zoet.ui.ZoetViewModel
import com.otium.zoet.ui.components.UpdateBanner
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
                ZoetApp(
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
private fun ZoetApp(
    viewModel: ZoetViewModel,
    onEnterPip: () -> Unit
) {
    val homeState by viewModel.homeState.collectAsState()
    val searchState by viewModel.searchState.collectAsState()
    val detailState by viewModel.detailState.collectAsState()
    val favourites by viewModel.favourites.collectAsState()
    val history by viewModel.history.collectAsState()
    val episodeProgress by viewModel.episodeProgress.collectAsState()
    val preferredQuality by viewModel.preferredQuality.collectAsState()
    val recentSearches by viewModel.recentSearches.collectAsState()

    val homeGridState = rememberLazyGridState()
    var currentTab by remember { mutableStateOf(Tab.HOME) }
    var searchFocusTrigger by remember { mutableIntStateOf(0) }
    var activeDetailItem by remember { mutableStateOf<CatalogueItem?>(null) }

    var playerTitle by remember { mutableStateOf<String?>(null) }
    var playerStreams by remember { mutableStateOf<List<StreamSource>>(emptyList()) }
    var playerSubtitles by remember { mutableStateOf<List<SubtitleTrack>>(emptyList()) }
    var playerLoading by remember { mutableStateOf(false) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var currentPlayItem by remember { mutableStateOf<CatalogueItem?>(null) }
    var currentEpisodeNum by remember { mutableIntStateOf(0) }
    var currentEpisodeTitle by remember { mutableStateOf("") }
    var currentEpisodeUrl by remember { mutableStateOf("") }

    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        availableUpdate = UpdateChecker.checkForUpdate()
    }

    fun startPlayback(
        item: CatalogueItem,
        targetUrl: String,
        title: String,
        epNum: Int = 0,
        epTitle: String = ""
    ) {
        currentPlayItem = item
        currentEpisodeNum = epNum
        currentEpisodeTitle = epTitle
        currentEpisodeUrl = targetUrl
        playerTitle = title
        playerStreams = emptyList()
        playerSubtitles = emptyList()
        playerError = null
        playerLoading = true

        scope.launch {
            viewModel.resolveMedia(targetUrl)
                .onSuccess { media ->
                    playerStreams = media.streams
                    playerSubtitles = media.subtitles
                    playerLoading = false
                    if (media.streams.isEmpty()) playerError = "لا توجد مصادر متاحة"
                }
                .onFailure { err ->
                    playerLoading = false
                    playerError = err.message ?: "تعذر تشغيل الفيديو"
                }
        }
    }

    if (playerTitle != null) {
        val savedPos = history.firstOrNull {
            it.url == currentPlayItem?.url && it.episodeNumber == currentEpisodeNum
        }?.positionMs ?: 0L
        val episodes = detailState.detail?.episodes.orEmpty()
        val currentEpIdx = episodes.indexOfFirst { it.number == currentEpisodeNum }
        val nextEp = if (currentEpIdx >= 0 && currentEpIdx + 1 < episodes.size) episodes[currentEpIdx + 1] else null
        PlayerScreen(
            title = playerTitle.orEmpty(),
            streams = playerStreams,
            subtitles = playerSubtitles,
            preferredQuality = preferredQuality,
            initialPositionMs = savedPos,
            hasNextEpisode = nextEp != null,
            isLoading = playerLoading,
            error = playerError,
            onBack = { playerTitle = null },
            onRetry = {
                val item = currentPlayItem
                if (item != null && currentEpisodeUrl.isNotEmpty()) {
                    startPlayback(item, currentEpisodeUrl, playerTitle.orEmpty(), currentEpisodeNum, currentEpisodeTitle)
                }
            },
            onNextEpisode = {
                val item = currentPlayItem
                if (item != null && nextEp != null) {
                    startPlayback(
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
                currentPlayItem?.let { item ->
                    viewModel.saveHistory(
                        HistoryEntry(
                            id = item.id,
                            title = item.title,
                            poster = item.poster,
                            url = item.url,
                            kind = item.kind,
                            episodeNumber = currentEpisodeNum,
                            episodeTitle = currentEpisodeTitle,
                            episodeUrl = currentEpisodeUrl,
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
                        val streams = detailState.detail?.streams.orEmpty()
                        if (streams.isNotEmpty()) {
                            currentPlayItem = item
                            currentEpisodeNum = 0
                            currentEpisodeUrl = item.url
                            playerTitle = item.title
                            playerStreams = streams
                            playerSubtitles = detailState.detail?.subtitles.orEmpty()
                            playerLoading = false
                            playerError = null
                        } else {
                            startPlayback(item, item.url, item.title)
                        }
                    },
                    onPlayEpisode = { item, ep ->
                        startPlayback(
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
                    Tab.HOME -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            availableUpdate?.let { info ->
                                UpdateBanner(
                                    info = info,
                                    isDownloading = isDownloadingUpdate,
                                    onInstall = {
                                        isDownloadingUpdate = true
                                        scope.launch {
                                            UpdateChecker.downloadAndInstall(context, info.downloadUrl)
                                            isDownloadingUpdate = false
                                        }
                                    },
                                    onDismiss = { availableUpdate = null }
                                )
                            }
                            HomeScreen(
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
                        }
                    }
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
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
