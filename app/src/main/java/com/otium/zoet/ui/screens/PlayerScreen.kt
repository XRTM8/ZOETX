package com.otium.zoet.ui.screens

import android.net.Uri
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.otium.zoet.data.EpisodeItem
import com.otium.zoet.data.IntroRange
import com.otium.zoet.data.StreamSource
import com.otium.zoet.data.SubtitleTrack
import com.otium.zoet.ui.player.EpisodesSelectionSheet
import com.otium.zoet.ui.player.ExoPlayerFactory
import com.otium.zoet.ui.player.NextEpisodeOverlay
import com.otium.zoet.ui.player.PlaybackRecovery
import com.otium.zoet.ui.player.PlayerSystemUi
import com.otium.zoet.ui.player.PlayerTopBar
import com.otium.zoet.ui.player.QualitySelectionSheet
import com.otium.zoet.ui.player.SubtitleController
import com.otium.zoet.ui.player.SubtitleSelectionSheet
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerScreen(
    title: String,
    streams: List<StreamSource>,
    subtitles: List<SubtitleTrack> = emptyList(),
    introRanges: List<IntroRange> = emptyList(),
    onRefreshExpired: () -> Unit = {},
    preferredQuality: String? = null,
    initialResizeMode: Int = 0,
    subtitleSizePreset: Int = 1,
    subtitlePositionPreset: Int = 0,
    initialPositionMs: Long = 0L,
    episodes: List<EpisodeItem> = emptyList(),
    currentEpisodeNumber: Int = 0,
    episodeProgress: Map<String, Float> = emptyMap(),
    hasPreviousEpisode: Boolean = false,
    hasNextEpisode: Boolean = false,
    isLoading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onRetry: () -> Unit = {},
    onPreviousEpisode: () -> Unit = {},
    onNextEpisode: () -> Unit = {},
    onSelectEpisode: (EpisodeItem) -> Unit = {},
    onSelectQuality: (String) -> Unit = {},
    onSelectResizeMode: (Int) -> Unit = {},
    onSelectSubtitleSize: (Int) -> Unit = {},
    onSelectSubtitlePosition: (Int) -> Unit = {},
    onEnterPip: () -> Unit,
    onSavePosition: (Long, Long) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val currentOnSavePosition by rememberUpdatedState(onSavePosition)
    val currentOnNextEpisode by rememberUpdatedState(onNextEpisode)
    val currentOnPreviousEpisode by rememberUpdatedState(onPreviousEpisode)

    val initialIdx = remember(streams, preferredQuality) {
        if (preferredQuality.isNullOrBlank()) 0
        else streams.indexOfFirst { it.label.equals(preferredQuality, ignoreCase = true) }.coerceAtLeast(0)
    }
    var selectedIndex by remember(streams) { mutableIntStateOf(initialIdx) }
    var userSelectedQuality by remember(streams) { mutableStateOf(false) }
    var triedIndices by remember(streams) { mutableStateOf(emptySet<Int>()) }
    var refreshedExpired by remember(title) { mutableStateOf(false) }
    var activeIntroEndMs by remember(streams, title) { mutableStateOf<Long?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var showEpisodesSheet by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var lockIconVisible by remember { mutableStateOf(false) }
    var lockTouchNonce by remember { mutableIntStateOf(0) }
    var isSpeedBoosted by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var selectedSubtitleIndex by remember(subtitles) {
        mutableIntStateOf(if (subtitles.isNotEmpty()) 0 else -1)
    }
    val subtitlesEnabled = selectedSubtitleIndex >= 0
    var showNextOverlay by remember { mutableStateOf(false) }
    var nextOverlayDismissed by remember(streams, title) { mutableStateOf(false) }
    var resizeModeIndex by remember { mutableIntStateOf(initialResizeMode.coerceIn(0, 2)) }
    var userChangedResize by remember { mutableStateOf(false) }
    var audioBoostEnabled by remember { mutableStateOf(false) }
    var playbackFailed by remember(streams) { mutableStateOf(false) }
    var appliedInitialSeek by remember(streams) { mutableStateOf(false) }
    var gestureHint by remember { mutableStateOf<String?>(null) }

    val activity = context as? ComponentActivity
    var isInPip by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                activity?.isInPictureInPictureMode == true
        )
    }

    DisposableEffect(activity) {
        if (activity == null) return@DisposableEffect onDispose {}
        val listener = Consumer<PictureInPictureModeChangedInfo> { info ->
            isInPip = info.isInPictureInPictureMode
        }
        activity.addOnPictureInPictureModeChangedListener(listener)
        onDispose { activity.removeOnPictureInPictureModeChangedListener(listener) }
    }

    LaunchedEffect(initialIdx) {
        if (!userSelectedQuality && !appliedInitialSeek) {
            selectedIndex = initialIdx
        }
    }

    LaunchedEffect(initialResizeMode) {
        if (!userChangedResize) {
            resizeModeIndex = initialResizeMode.coerceIn(0, 2)
        }
    }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT,
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
        AspectRatioFrameLayout.RESIZE_MODE_FILL
    )
    val resizeLabels = listOf("ملاءمة", "ملء الشاشة", "تمديد")

    BackHandler(enabled = !isLocked, onBack = onBack)

    val exoPlayer = remember { ExoPlayerFactory.create(context) }
    var audioSessionId by remember(exoPlayer) { mutableIntStateOf(exoPlayer.audioSessionId) }
    var isPlayingState by remember(exoPlayer) { mutableStateOf(false) }

    PlayerSystemUi(
        exoPlayer = exoPlayer,
        keepScreenOn = isPlayingState,
        onSavePosition = currentOnSavePosition
    )

    DisposableEffect(exoPlayer, audioBoostEnabled, audioSessionId) {
        val enhancer = if (audioBoostEnabled) {
            ExoPlayerFactory.attachLoudnessEnhancer(audioSessionId)
        } else null
        onDispose { runCatching { enhancer?.release() } }
    }

    LaunchedEffect(isLocked, lockIconVisible, lockTouchNonce) {
        if (isLocked && lockIconVisible) {
            delay(3000)
            lockIconVisible = false
        } else if (!isLocked) {
            lockIconVisible = false
        }
    }

    LaunchedEffect(gestureHint) {
        if (gestureHint != null) {
            delay(900)
            gestureHint = null
        }
    }

    LaunchedEffect(exoPlayer, introRanges, isInPip) {
        while (introRanges.isNotEmpty() && !isInPip) {
            if (exoPlayer.playbackState != Player.STATE_IDLE) {
                val pos = exoPlayer.currentPosition
                activeIntroEndMs = introRanges
                    .firstOrNull { pos in it.startMs until it.endMs }
                    ?.endMs
            } else {
                activeIntroEndMs = null
            }
            delay(500)
        }
        activeIntroEndMs = null
    }

    LaunchedEffect(exoPlayer, hasNextEpisode, nextOverlayDismissed, isInPip) {
        while (hasNextEpisode && !nextOverlayDismissed && !isInPip) {
            if (exoPlayer.playbackState != Player.STATE_IDLE) {
                val dur = exoPlayer.duration
                val pos = exoPlayer.currentPosition
                showNextOverlay = dur > 30_000L && pos > 0L && (dur - pos) <= 15_000L
            }
            delay(1000)
        }
        showNextOverlay = false
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            delay(10_000)
            if (exoPlayer.isPlaying) {
                currentOnSavePosition(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            }
        }
    }

    LaunchedEffect(selectedSubtitleIndex, subtitles) {
        SubtitleController.applySelection(exoPlayer, subtitles, selectedSubtitleIndex)
    }

    DisposableEffect(exoPlayer, hasNextEpisode, streams, subtitles) {
        val listener = object : Player.Listener {
            override fun onAudioSessionIdChanged(newSessionId: Int) {
                audioSessionId = newSessionId
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                isPlayingState = isPlaying
            }

            override fun onTracksChanged(tracks: Tracks) {
                if (subtitles.isNotEmpty() && selectedSubtitleIndex >= 0) {
                    SubtitleController.applySelection(exoPlayer, subtitles, selectedSubtitleIndex)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    appliedInitialSeek = true
                }
                if (playbackState == Player.STATE_ENDED && hasNextEpisode) {
                    currentOnNextEpisode()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val is403 = error.cause?.message?.contains("403") == true ||
                    error.message?.contains("403") == true
                if (is403 && !refreshedExpired) {
                    refreshedExpired = true
                    gestureHint = "جاري تجديد رابط البث..."
                    onRefreshExpired()
                    return
                }
                val (updatedTried, nextIndex) = PlaybackRecovery.nextFallbackIndex(
                    streamCount = streams.size,
                    triedIndices = triedIndices,
                    currentIndex = selectedIndex
                )
                triedIndices = updatedTried
                if (nextIndex != null) {
                    selectedIndex = nextIndex
                    gestureHint = "تبديل تلقائي إلى ${streams[nextIndex].label}"
                } else {
                    playbackFailed = true
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    LaunchedEffect(streams, subtitles, selectedIndex, retryNonce) {
        val source = streams.getOrNull(selectedIndex) ?: return@LaunchedEffect
        if (!source.url.startsWith("http", ignoreCase = true)) {
            playbackFailed = true
            return@LaunchedEffect
        }
        val pos = if (!appliedInitialSeek) {
            initialPositionMs.coerceAtLeast(0L)
        } else {
            runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(0L)
        }
        val subConfigs = subtitles.mapIndexedNotNull { idx, sub ->
            if (!sub.url.startsWith("http", ignoreCase = true) && !sub.url.startsWith("file://", ignoreCase = true)) {
                return@mapIndexedNotNull null
            }
            val builder = MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setMimeType(SubtitleController.mimeType(sub.url))
                .setLanguage(sub.lang)
                .setLabel(sub.label)
            if (idx == 0) builder.setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            builder.build()
        }
        val mediaItem = MediaItem.Builder()
            .setUri(source.url)
            .setSubtitleConfigurations(subConfigs)
            .build()
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        if (pos > 0L) exoPlayer.seekTo(pos)
        exoPlayer.playWhenReady = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(isLocked, isInPip) {
                if (isInPip) return@pointerInput
                val edgePx = with(density) { 20.dp.toPx() }
                detectTapGestures(
                    onTap = {
                        if (isLocked) {
                            lockIconVisible = true
                            lockTouchNonce += 1
                        }
                    },
                    onDoubleTap = { offset ->
                        if (isLocked) return@detectTapGestures
                        if (offset.x < edgePx || offset.x > size.width - edgePx) return@detectTapGestures
                        val isRight = offset.x > size.width / 2f
                        val delta = if (isRight) 10_000L else -10_000L
                        val maxDuration = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                        exoPlayer.seekTo((exoPlayer.currentPosition + delta).coerceIn(0L, maxDuration))
                        gestureHint = if (isRight) "+10ث" else "-10ث"
                    },
                    onPress = { offset ->
                        if (isLocked) return@detectTapGestures
                        if (offset.x < edgePx || offset.x > size.width - edgePx) return@detectTapGestures
                        tryAwaitRelease()
                        if (isSpeedBoosted) {
                            isSpeedBoosted = false
                            exoPlayer.setPlaybackSpeed(1.0f)
                        }
                    },
                    onLongPress = { offset ->
                        if (isLocked) return@detectTapGestures
                        if (offset.x < edgePx || offset.x > size.width - edgePx) return@detectTapGestures
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isSpeedBoosted = true
                        exoPlayer.setPlaybackSpeed(2.0f)
                    }
                )
            }
    ) {
        if (streams.isNotEmpty()) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                        setShowNextButton(false)
                        setShowPreviousButton(false)
                        setShowSubtitleButton(false)
                        setShowShuffleButton(false)
                        SubtitleController.configureSubtitleView(
                            subtitleView,
                            isTv = false,
                            resizeModeIndex = resizeModeIndex,
                            sizePreset = subtitleSizePreset,
                            positionPreset = subtitlePositionPreset,
                            controlsVisible = controlsVisible
                        )
                        runCatching {
                            findViewById<View>(androidx.media3.ui.R.id.exo_settings)?.visibility = View.GONE
                        }
                        setControllerVisibilityListener(
                            PlayerView.ControllerVisibilityListener { visibility ->
                                controlsVisible = visibility == View.VISIBLE
                            }
                        )
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    view.resizeMode = resizeModes[resizeModeIndex]
                    view.useController = !isLocked && !isInPip
                    runCatching {
                        view.subtitleView?.apply {
                            setFractionalTextSize(SubtitleController.textSizeFraction(subtitleSizePreset))
                            setBottomPaddingFraction(
                                SubtitleController.bottomPaddingFraction(
                                    isTv = false,
                                    resizeModeIndex = resizeModeIndex,
                                    positionPreset = subtitlePositionPreset,
                                    controlsVisible = controlsVisible
                                )
                            )
                        }
                    }
                },
                onRelease = { view ->
                    view.player = null
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (!isInPip && !isLocked && controlsVisible) {
            PlayerTopBar(
                title = title,
                audioBoostEnabled = audioBoostEnabled,
                hasSubtitles = subtitles.isNotEmpty(),
                subtitlesEnabled = subtitlesEnabled,
                hasPreviousEpisode = hasPreviousEpisode,
                hasNextEpisode = hasNextEpisode,
                hasEpisodes = episodes.isNotEmpty(),
                hasMultipleQualities = streams.size > 1,
                onBack = onBack,
                onToggleAudioBoost = {
                    audioBoostEnabled = !audioBoostEnabled
                    gestureHint = if (audioBoostEnabled) "تعزيز الصوت مفعل" else "الصوت القياسي"
                },
                onToggleSubtitles = {
                    if (subtitles.size > 1) {
                        showSubtitleSheet = true
                    } else {
                        val next = if (subtitlesEnabled) -1 else 0
                        selectedSubtitleIndex = next
                        gestureHint = if (next >= 0) "الترجمة مفعلة" else "الترجمة متوقفة"
                    }
                },
                onPreviousEpisode = currentOnPreviousEpisode,
                onNextEpisode = currentOnNextEpisode,
                onOpenEpisodesSheet = { showEpisodesSheet = true },
                onCycleResize = {
                    val next = (resizeModeIndex + 1) % resizeModes.size
                    userChangedResize = true
                    resizeModeIndex = next
                    onSelectResizeMode(next)
                    gestureHint = resizeLabels[next]
                },
                onOpenQualitySheet = { showQualitySheet = true },
                onEnterPip = onEnterPip,
                onLock = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isLocked = true
                    lockIconVisible = true
                    lockTouchNonce += 1
                    gestureHint = "تم قفل الشاشة"
                }
            )
        } else if (!isInPip && isLocked && lockIconVisible) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(20.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = {
                            lockTouchNonce += 1
                            gestureHint = "اضغط مطولاً لفتح القفل"
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isLocked = false
                            lockIconVisible = false
                            gestureHint = "تم فتح القفل"
                        }
                    )
            ) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = "اضغط مطولاً لفتح القفل",
                    tint = Color.White,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (!isInPip && isSpeedBoosted) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 24.dp)
            ) {
                Text(
                    text = "×2 سرعة",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        if (!isInPip && activeIntroEndMs != null && !isLocked) {
            val targetEnd = activeIntroEndMs!!
            Button(
                onClick = {
                    exoPlayer.seekTo(targetEnd)
                    activeIntroEndMs = null
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 92.dp)
            ) {
                Text("تخطي الشارة")
            }
        }

        if (!isInPip && showNextOverlay && hasNextEpisode && !isLocked) {
            NextEpisodeOverlay(
                onNext = currentOnNextEpisode,
                onDismiss = {
                    nextOverlayDismissed = true
                    showNextOverlay = false
                }
            )
        }

        if (!isInPip) {
            gestureHint?.let { hint ->
                Surface(
                    color = Color.Black.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = hint,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else if ((error != null && streams.isEmpty()) || playbackFailed) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = error ?: "تعذر تشغيل الفيديو", color = Color.White)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = {
                    playbackFailed = false
                    triedIndices = emptySet()
                    retryNonce += 1
                    onRetry()
                }) {
                    Text("إعادة المحاولة")
                }
            }
        }
    }

    if (showQualitySheet) {
        QualitySelectionSheet(
            streams = streams,
            selectedIndex = selectedIndex,
            onSelect = { idx, source ->
                userSelectedQuality = true
                selectedIndex = idx
                onSelectQuality(source.label)
                showQualitySheet = false
            },
            onDismiss = { showQualitySheet = false }
        )
    }

    if (showSubtitleSheet) {
        SubtitleSelectionSheet(
            subtitles = subtitles,
            selectedIndex = selectedSubtitleIndex,
            sizePreset = subtitleSizePreset,
            positionPreset = subtitlePositionPreset,
            onChangeSize = onSelectSubtitleSize,
            onChangePosition = onSelectSubtitlePosition,
            onSelect = { idx ->
                selectedSubtitleIndex = idx
                gestureHint = if (idx < 0) {
                    "الترجمة متوقفة"
                } else {
                    subtitles[idx].label.ifBlank { subtitles[idx].lang.ifBlank { "ترجمة ${idx + 1}" } }
                }
                showSubtitleSheet = false
            },
            onDismiss = { showSubtitleSheet = false }
        )
    }

    if (showEpisodesSheet && episodes.isNotEmpty()) {
        EpisodesSelectionSheet(
            episodes = episodes,
            currentEpisodeNumber = currentEpisodeNumber,
            episodeProgress = episodeProgress,
            onSelect = { ep ->
                showEpisodesSheet = false
                onSelectEpisode(ep)
            },
            onDismiss = { showEpisodesSheet = false }
        )
    }
}
