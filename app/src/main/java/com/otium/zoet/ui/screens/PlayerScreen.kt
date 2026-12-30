package com.otium.zoet.ui.screens

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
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
import com.otium.zoet.ui.player.DoubleTapSeekIndicator
import com.otium.zoet.ui.player.EpisodesSelectionSheet
import com.otium.zoet.ui.player.ExoPlayerFactory
import com.otium.zoet.ui.player.GestureHudPill
import com.otium.zoet.ui.player.NextEpisodeOverlay
import com.otium.zoet.ui.player.PlaybackRecovery
import com.otium.zoet.ui.player.PlayerBottomBar
import com.otium.zoet.ui.player.PlayerCenterControls
import com.otium.zoet.ui.player.PlayerErrorOverlay
import com.otium.zoet.ui.player.PlayerSettingsSheet
import com.otium.zoet.ui.player.PlayerSettingsTab
import com.otium.zoet.ui.player.PlayerSystemUi
import com.otium.zoet.ui.player.PlayerTopBar
import com.otium.zoet.ui.player.SkipIntroPill
import com.otium.zoet.ui.player.SubtitleController
import com.otium.zoet.ui.theme.ZoetPrimary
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

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val maxVolume = remember(audioManager) {
        audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
    }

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

    var settingsSheetTab by remember { mutableStateOf<PlayerSettingsTab?>(null) }
    var showEpisodesSheet by remember { mutableStateOf(false) }
    val anySheetOpen = settingsSheetTab != null || showEpisodesSheet

    var isLocked by remember { mutableStateOf(false) }
    var lockIconVisible by remember { mutableStateOf(false) }
    var lockTouchNonce by remember { mutableIntStateOf(0) }

    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var isSpeedBoosted by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsTouchNonce by remember { mutableIntStateOf(0) }
    var isScrubbing by remember { mutableStateOf(false) }

    var selectedSubtitleIndex by remember(subtitles) {
        mutableIntStateOf(SubtitleController.findPreferredTrackIndex(subtitles, "ar"))
    }
    var transientRetryAttempt by remember(streams, selectedIndex) { mutableIntStateOf(0) }
    var pendingTransientRetry by remember { mutableStateOf(false) }
    var pendingRefreshResumeMs by remember { mutableLongStateOf(-1L) }
    val subtitlesEnabled = selectedSubtitleIndex >= 0

    var showNextOverlay by remember { mutableStateOf(false) }
    var nextOverlayDismissed by remember(streams, title) { mutableStateOf(false) }
    var nextSecondsLeft by remember { mutableIntStateOf(0) }
    var nextCountdownProgress by remember { mutableFloatStateOf(0f) }

    var resizeModeIndex by remember { mutableIntStateOf(initialResizeMode.coerceIn(0, 2)) }
    var userChangedResize by remember { mutableStateOf(false) }
    var audioBoostEnabled by remember { mutableStateOf(false) }
    var playbackFailed by remember(streams) { mutableStateOf(false) }
    var appliedInitialSeek by remember(streams) { mutableStateOf(false) }

    var currentPositionMs by remember { mutableLongStateOf(initialPositionMs.coerceAtLeast(0L)) }
    var bufferedPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isPlayingState by remember { mutableStateOf(false) }
    var isBufferingState by remember { mutableStateOf(false) }

    var gestureHint by remember { mutableStateOf<String?>(null) }
    var doubleTapSideForward by remember { mutableStateOf<Boolean?>(null) }
    var doubleTapAccumulatedSec by remember { mutableIntStateOf(0) }
    var doubleTapNonce by remember { mutableIntStateOf(0) }
    var hudIsBrightness by remember { mutableStateOf<Boolean?>(null) }
    var hudFraction by remember { mutableFloatStateOf(0f) }
    var hudTouchNonce by remember { mutableIntStateOf(0) }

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

    val resizeModes = remember {
        listOf(
            AspectRatioFrameLayout.RESIZE_MODE_FIT,
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
            AspectRatioFrameLayout.RESIZE_MODE_FILL
        )
    }
    val resizeLabels = remember { listOf("ملاءمة", "ملء", "تمديد") }

    BackHandler(enabled = !isLocked, onBack = onBack)

    val exoPlayer = remember { ExoPlayerFactory.create(context) }
    var audioSessionId by remember(exoPlayer) { mutableIntStateOf(exoPlayer.audioSessionId) }

    PlayerSystemUi(
        exoPlayer = exoPlayer,
        keepScreenOn = isPlayingState || isBufferingState,
        onSavePosition = currentOnSavePosition
    )

    DisposableEffect(exoPlayer, audioBoostEnabled, audioSessionId) {
        val enhancer = if (audioBoostEnabled) {
            ExoPlayerFactory.attachLoudnessEnhancer(audioSessionId)
        } else null
        onDispose { runCatching { enhancer?.release() } }
    }

    // Auto-hide controls cleanly while playing.
    LaunchedEffect(controlsVisible, controlsTouchNonce, isPlayingState, anySheetOpen, isScrubbing, isLocked, playbackFailed) {
        if (controlsVisible && isPlayingState && !anySheetOpen && !isScrubbing && !isLocked && !playbackFailed) {
            delay(4000)
            controlsVisible = false
        }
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
            delay(1100)
            gestureHint = null
        }
    }

    LaunchedEffect(doubleTapNonce) {
        if (doubleTapSideForward != null) {
            delay(850)
            doubleTapSideForward = null
            doubleTapAccumulatedSec = 0
        }
    }

    LaunchedEffect(hudTouchNonce) {
        if (hudIsBrightness != null) {
            delay(1100)
            hudIsBrightness = null
        }
    }

    // Keep timeline, intro skip, and next-episode countdown accurate without wasting work.
    LaunchedEffect(exoPlayer, isInPip, controlsVisible, introRanges, hasNextEpisode, nextOverlayDismissed) {
        while (!isInPip) {
            if (exoPlayer.playbackState != Player.STATE_IDLE) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                val buf = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                currentPositionMs = pos
                durationMs = dur
                bufferedPositionMs = buf

                activeIntroEndMs = if (introRanges.isNotEmpty()) {
                    introRanges.firstOrNull { pos in it.startMs until it.endMs }?.endMs
                } else null

                if (hasNextEpisode && !nextOverlayDismissed && dur > 30_000L && pos > 0L) {
                    val remaining = dur - pos
                    if (remaining in 1L..15_000L) {
                        showNextOverlay = true
                        nextSecondsLeft = ((remaining + 999L) / 1000L).toInt().coerceIn(1, 15)
                        nextCountdownProgress = ((15_000L - remaining).toFloat() / 15_000f).coerceIn(0f, 1f)
                    } else {
                        showNextOverlay = false
                    }
                } else {
                    showNextOverlay = false
                }
            } else {
                activeIntroEndMs = null
                showNextOverlay = false
            }
            delay(if (controlsVisible) 250L else 600L)
        }
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            delay(10_000)
            if (exoPlayer.isPlaying) {
                currentOnSavePosition(
                    exoPlayer.currentPosition.coerceAtLeast(0L),
                    exoPlayer.duration.coerceAtLeast(0L)
                )
            }
        }
    }

    LaunchedEffect(selectedSubtitleIndex, subtitles) {
        SubtitleController.applySelection(exoPlayer, subtitles, selectedSubtitleIndex)
    }

    LaunchedEffect(playbackSpeed, isSpeedBoosted) {
        exoPlayer.setPlaybackSpeed(if (isSpeedBoosted) 2.0f else playbackSpeed)
    }

    LaunchedEffect(pendingTransientRetry) {
        if (!pendingTransientRetry) return@LaunchedEffect
        val waitMs = PlaybackRecovery.retryDelayMs(transientRetryAttempt)
        delay(waitMs)
        pendingTransientRetry = false
        retryNonce += 1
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
                isBufferingState = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    appliedInitialSeek = true
                    playbackFailed = false
                    transientRetryAttempt = 0
                    pendingRefreshResumeMs = -1L
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                }
                if (playbackState == Player.STATE_ENDED && hasNextEpisode) {
                    currentOnNextEpisode()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBufferingState = false
                if (PlaybackRecovery.isExpiredLinkError(error, error.message) && !refreshedExpired) {
                    refreshedExpired = true
                    pendingRefreshResumeMs = exoPlayer.currentPosition.coerceAtLeast(currentPositionMs)
                    currentOnSavePosition(pendingRefreshResumeMs, exoPlayer.duration.coerceAtLeast(durationMs))
                    gestureHint = "جاري تجديد رابط البث..."
                    onRefreshExpired()
                    return
                }
                if (PlaybackRecovery.isTransientError(error, error.message) &&
                    PlaybackRecovery.shouldAttemptTransientRetry(transientRetryAttempt, maxAttempts = 2)
                ) {
                    transientRetryAttempt += 1
                    gestureHint = "إعادة الاتصال ($transientRetryAttempt)..."
                    pendingTransientRetry = true
                    return
                }
                val (updatedTried, nextIndex) = PlaybackRecovery.nextFallbackIndex(
                    streamCount = streams.size,
                    triedIndices = triedIndices,
                    currentIndex = selectedIndex
                )
                triedIndices = updatedTried
                if (nextIndex != null) {
                    transientRetryAttempt = 0
                    selectedIndex = nextIndex
                    val label = streams[nextIndex].label.ifBlank { "بديل ${nextIndex + 1}" }
                    gestureHint = "تبديل تلقائي إلى $label"
                } else {
                    playbackFailed = true
                    controlsVisible = true
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    LaunchedEffect(streams, subtitles, selectedIndex, retryNonce) {
        val source = streams.getOrNull(selectedIndex) ?: return@LaunchedEffect
        val validSource = source.url.startsWith("http", ignoreCase = true)
        if (!validSource) {
            playbackFailed = true
            return@LaunchedEffect
        }
        val pos = when {
            pendingRefreshResumeMs > 0L -> pendingRefreshResumeMs
            !appliedInitialSeek -> initialPositionMs.coerceAtLeast(0L)
            else -> runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(0L)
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
            .pointerInput(isLocked, isInPip, maxVolume) {
                if (isInPip) return@pointerInput
                val edgePx = with(density) { 28.dp.toPx() }
                val verticalMarginPx = with(density) { 64.dp.toPx() }
                var activeBrightnessDrag = false
                var dragBrightness = 0.5f
                var dragVolume = 0f

                detectVerticalDragGestures(
                    onDragStart = { start ->
                        if (isLocked) return@detectVerticalDragGestures
                        if (start.x < edgePx || start.x > size.width - edgePx) return@detectVerticalDragGestures
                        if (start.y < verticalMarginPx || start.y > size.height - verticalMarginPx) return@detectVerticalDragGestures
                        activeBrightnessDrag = start.x < size.width / 2f
                        if (activeBrightnessDrag) {
                            val win = (context as? Activity)?.window
                            val cur = win?.attributes?.screenBrightness ?: -1f
                            dragBrightness = if (cur in 0.01f..1f) cur else 0.5f
                            hudIsBrightness = true
                            hudFraction = dragBrightness
                        } else {
                            val curVol = runCatching {
                                audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                            }.getOrDefault(0)
                            dragVolume = curVol.toFloat() / maxVolume.toFloat()
                            hudIsBrightness = false
                            hudFraction = dragVolume
                        }
                        hudTouchNonce += 1
                    },
                    onVerticalDrag = { change, dragAmount ->
                        if (isLocked || hudIsBrightness == null) return@detectVerticalDragGestures
                        change.consume()
                        val delta = -dragAmount / (size.height * 0.65f).coerceAtLeast(1f)
                        if (activeBrightnessDrag) {
                            dragBrightness = (dragBrightness + delta).coerceIn(0.05f, 1f)
                            runCatching {
                                val win = (context as? Activity)?.window
                                win?.attributes = win?.attributes?.apply {
                                    screenBrightness = dragBrightness
                                }
                            }
                            hudFraction = dragBrightness
                        } else {
                            dragVolume = (dragVolume + delta).coerceIn(0f, 1f)
                            val targetStep = kotlin.math.round(dragVolume * maxVolume).toInt().coerceIn(0, maxVolume)
                            runCatching {
                                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0)
                            }
                            hudFraction = dragVolume
                        }
                        hudTouchNonce += 1
                    }
                )
            }
            .pointerInput(isLocked, isInPip) {
                if (isInPip) return@pointerInput
                val edgePx = with(density) { 24.dp.toPx() }
                detectTapGestures(
                    onTap = {
                        if (isLocked) {
                            lockIconVisible = true
                            lockTouchNonce += 1
                        } else {
                            controlsVisible = !controlsVisible
                            controlsTouchNonce += 1
                        }
                    },
                    onDoubleTap = { offset ->
                        if (isLocked) return@detectTapGestures
                        if (offset.x < edgePx || offset.x > size.width - edgePx) return@detectTapGestures
                        val isRight = offset.x > size.width / 2f
                        val delta = if (isRight) 10_000L else -10_000L
                        val maxDur = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                        val target = (exoPlayer.currentPosition + delta).coerceIn(0L, maxDur)
                        exoPlayer.seekTo(target)
                        currentPositionMs = target
                        if (doubleTapSideForward == isRight) {
                            doubleTapAccumulatedSec += 10
                        } else {
                            doubleTapSideForward = isRight
                            doubleTapAccumulatedSec = 10
                        }
                        doubleTapNonce += 1
                    },
                    onPress = { offset ->
                        if (isLocked) return@detectTapGestures
                        if (offset.x < edgePx || offset.x > size.width - edgePx) return@detectTapGestures
                        tryAwaitRelease()
                        if (isSpeedBoosted) {
                            isSpeedBoosted = false
                        }
                    },
                    onLongPress = { offset ->
                        if (isLocked) return@detectTapGestures
                        if (offset.x < edgePx || offset.x > size.width - edgePx) return@detectTapGestures
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isSpeedBoosted = true
                    }
                )
            }
    ) {
        if (streams.isNotEmpty()) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        keepScreenOn = false
                        SubtitleController.configureSubtitleView(
                            subtitleView,
                            isTv = false,
                            resizeModeIndex = resizeModeIndex,
                            sizePreset = subtitleSizePreset,
                            positionPreset = subtitlePositionPreset,
                            controlsVisible = controlsVisible
                        )
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    view.resizeMode = resizeModes[resizeModeIndex]
                    runCatching {
                        view.subtitleView?.apply {
                            setFractionalTextSize(SubtitleController.textSizeFraction(subtitleSizePreset))
                            setBottomPaddingFraction(
                                SubtitleController.bottomPaddingFraction(
                                    isTv = false,
                                    resizeModeIndex = resizeModeIndex,
                                    positionPreset = subtitlePositionPreset,
                                    controlsVisible = !isInPip && !isLocked && controlsVisible
                                )
                            )
                        }
                    }
                },
                onRelease = { view -> view.player = null },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Custom AMOLED Top & Bottom Controls with animated fade/slide transitions
        val episodeSubtitle = remember(episodes, currentEpisodeNumber) {
            if (currentEpisodeNumber <= 0) ""
            else {
                val season = episodes.firstOrNull { it.number == currentEpisodeNumber }?.season
                if (season != null && season > 0) "S$season · E$currentEpisodeNumber" else "E$currentEpisodeNumber"
            }
        }
        val showChrome = !isInPip && !isLocked && controlsVisible && !playbackFailed && !(error != null && streams.isEmpty())
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            val cleanTitle = remember(title, currentEpisodeNumber) {
                if (currentEpisodeNumber > 0 && title.contains(" - ")) {
                    title.substringBefore(" - ").trim()
                } else title
            }
            PlayerTopBar(
                title = cleanTitle,
                subtitle = episodeSubtitle,
                onBack = onBack,
                onLock = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isLocked = true
                    lockIconVisible = true
                    lockTouchNonce += 1
                    gestureHint = "تم قفل الشاشة"
                }
            )
        }

        AnimatedVisibility(
            visible = showChrome && !isLoading,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            PlayerCenterControls(
                isPlaying = isPlayingState,
                isBuffering = isBufferingState,
                onRewind10 = {
                    val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                    exoPlayer.seekTo(target)
                    currentPositionMs = target
                    controlsTouchNonce += 1
                },
                onTogglePlay = {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    controlsTouchNonce += 1
                },
                onForward10 = {
                    val maxDur = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                    val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(maxDur)
                    exoPlayer.seekTo(target)
                    currentPositionMs = target
                    controlsTouchNonce += 1
                }
            )
        }

        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            PlayerBottomBar(
                positionMs = currentPositionMs,
                bufferedMs = bufferedPositionMs,
                durationMs = durationMs,
                hasSubtitles = subtitles.isNotEmpty(),
                subtitlesEnabled = subtitlesEnabled,
                hasEpisodes = episodes.isNotEmpty(),
                onSeekTo = { target ->
                    exoPlayer.seekTo(target)
                    currentPositionMs = target
                    controlsTouchNonce += 1
                },
                onScrubStateChange = { scrubbing ->
                    isScrubbing = scrubbing
                    controlsTouchNonce += 1
                },
                onOpenEpisodes = {
                    showEpisodesSheet = true
                    controlsTouchNonce += 1
                },
                onOpenSubtitles = {
                    settingsSheetTab = PlayerSettingsTab.SUBTITLES
                    controlsTouchNonce += 1
                },
                onOpenSettings = {
                    settingsSheetTab = if (streams.size > 1) PlayerSettingsTab.QUALITY else PlayerSettingsTab.PLAYBACK
                    controlsTouchNonce += 1
                },
                onEnterPip = onEnterPip
            )
        }

        // Lock button overlay
        AnimatedVisibility(
            visible = !isInPip && isLocked && lockIconVisible,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(20.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                modifier = Modifier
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
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // 2× long-press speed pill
        AnimatedVisibility(
            visible = !isInPip && isSpeedBoosted,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 20.dp)
        ) {
            Surface(
                color = ZoetPrimary,
                shape = CircleShape
            ) {
                Text(
                    text = "×2 سرعة",
                    color = Color.Black,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        // Double-tap seek indicator pill
        AnimatedVisibility(
            visible = !isInPip && doubleTapSideForward != null && doubleTapAccumulatedSec > 0,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier.align(
                if (doubleTapSideForward == true) Alignment.CenterEnd else Alignment.CenterStart
            )
        ) {
            DoubleTapSeekIndicator(
                isForward = doubleTapSideForward == true,
                accumulatedSeconds = doubleTapAccumulatedSec
            )
        }

        // Vertical gesture brightness / volume pill HUD
        AnimatedVisibility(
            visible = !isInPip && hudIsBrightness != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            GestureHudPill(isBrightness = hudIsBrightness == true, fraction = hudFraction)
        }

        // Intro skip capsule
        if (!isInPip && !isLocked) {
            SkipIntroPill(
                visible = activeIntroEndMs != null,
                controlsVisible = controlsVisible,
                onSkip = {
                    val target = activeIntroEndMs ?: return@SkipIntroPill
                    exoPlayer.seekTo(target)
                    currentPositionMs = target
                    activeIntroEndMs = null
                }
            )
        }

        // Next-episode countdown capsule
        AnimatedVisibility(
            visible = !isInPip && showNextOverlay && hasNextEpisode && !isLocked && activeIntroEndMs == null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomEnd)
        ) {
            NextEpisodeOverlay(
                secondsLeft = nextSecondsLeft,
                progress = nextCountdownProgress,
                controlsVisible = controlsVisible,
                onNext = currentOnNextEpisode,
                onDismiss = {
                    nextOverlayDismissed = true
                    showNextOverlay = false
                }
            )
        }

        // Transient gesture/status hint pill
        AnimatedVisibility(
            visible = !isInPip && gestureHint != null,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            gestureHint?.let { hint ->
                Surface(
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Text(
                        text = hint,
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Loading / Buffering indicator
        if (isLoading || (isBufferingState && !playbackFailed && !(error != null && streams.isEmpty()))) {
            CircularProgressIndicator(
                color = ZoetPrimary,
                strokeWidth = 3.dp,
                modifier = Modifier.align(Alignment.Center)
            )
        } else if ((error != null && streams.isEmpty()) || playbackFailed) {
            PlayerErrorOverlay(
                message = error ?: "تعذر تشغيل الفيديو",
                canSwitchQuality = streams.size > 1,
                onRetry = {
                    playbackFailed = false
                    refreshedExpired = false
                    triedIndices = emptySet()
                    retryNonce += 1
                    onRetry()
                },
                onSwitchQuality = { settingsSheetTab = PlayerSettingsTab.QUALITY }
            )
        }
    }

    settingsSheetTab?.let { initialTab ->
        PlayerSettingsSheet(
            initialTab = initialTab,
            streams = streams,
            selectedStreamIndex = selectedIndex,
            onSelectStream = { idx, source ->
                userSelectedQuality = true
                playbackFailed = false
                selectedIndex = idx
                onSelectQuality(source.label)
                settingsSheetTab = null
            },
            currentSpeed = playbackSpeed,
            onSelectSpeed = { speed ->
                playbackSpeed = speed
                gestureHint = if (speed == 1.0f) "السرعة العادية" else "السرعة ${speed}×"
            },
            resizeModeIndex = resizeModeIndex,
            onSelectResizeMode = { next ->
                userChangedResize = true
                resizeModeIndex = next
                onSelectResizeMode(next)
                gestureHint = resizeLabels[next]
            },
            audioBoostEnabled = audioBoostEnabled,
            onToggleAudioBoost = { enabled ->
                audioBoostEnabled = enabled
                gestureHint = if (enabled) "تعزيز الصوت مفعّل" else "الصوت القياسي"
            },
            subtitles = subtitles,
            selectedSubtitleIndex = selectedSubtitleIndex,
            subtitleSizePreset = subtitleSizePreset,
            subtitlePositionPreset = subtitlePositionPreset,
            onSelectSubtitle = { idx ->
                selectedSubtitleIndex = idx
                gestureHint = if (idx < 0) {
                    "الترجمة متوقفة"
                } else {
                    subtitles[idx].label.ifBlank { subtitles[idx].lang.ifBlank { "ترجمة ${idx + 1}" } }
                }
                settingsSheetTab = null
            },
            onChangeSubtitleSize = onSelectSubtitleSize,
            onChangeSubtitlePosition = onSelectSubtitlePosition,
            onDismiss = { settingsSheetTab = null }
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
