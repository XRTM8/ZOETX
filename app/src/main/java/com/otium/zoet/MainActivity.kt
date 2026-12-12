package com.otium.zoet

import android.app.PictureInPictureParams
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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

    var currentTab by remember { mutableStateOf(Tab.HOME) }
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
                Column {
                    HorizontalDivider(color = ZoetBorder)
                    NavigationBar(containerColor = ZoetBackground) {
                        NavigationBarItem(
                            selected = currentTab == Tab.HOME,
                            onClick = { currentTab = Tab.HOME },
                            icon = { Icon(Icons.Default.Home, contentDescription = "الرئيسية") },
                            label = { Text("الرئيسية") }
                        )
                        NavigationBarItem(
                            selected = currentTab == Tab.SEARCH,
                            onClick = { currentTab = Tab.SEARCH },
                            icon = { Icon(Icons.Default.Search, contentDescription = "البحث") },
                            label = { Text("البحث") }
                        )
                        NavigationBarItem(
                            selected = currentTab == Tab.LIBRARY,
                            onClick = { currentTab = Tab.LIBRARY },
                            icon = { Icon(Icons.Default.Bookmarks, contentDescription = "مكتبتي") },
                            label = { Text("مكتبتي") }
                        )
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
                                onSwitchKind = { viewModel.switchKind(it) },
                                onLoadMore = { viewModel.loadHome(reset = false) },
                                onRetry = { viewModel.loadHome(reset = true) },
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
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        onSearch = { viewModel.performSearch(it) },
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
