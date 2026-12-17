package com.otium.zoet.ui.screens

import android.net.Uri
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.otium.zoet.data.StreamSource
import com.otium.zoet.data.SubtitleTrack
import com.otium.zoet.ui.player.ExoPlayerFactory
import com.otium.zoet.ui.player.NextEpisodeOverlay
import com.otium.zoet.ui.player.PlayerSystemUi
import com.otium.zoet.ui.player.PlayerTopBar
import com.otium.zoet.ui.player.QualitySelectionSheet
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    title: String,
    streams: List<StreamSource>,
    subtitles: List<SubtitleTrack> = emptyList(),
    preferredQuality: String? = null,
    initialResizeMode: Int = 0,
    initialPositionMs: Long = 0L,
    hasNextEpisode: Boolean = false,
    isLoading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onRetry: () -> Unit = {},
    onNextEpisode: () -> Unit = {},
    onSelectQuality: (String) -> Unit = {},
    onSelectResizeMode: (Int) -> Unit = {},
    onEnterPip: () -> Unit,
    onSavePosition: (Long, Long) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val currentOnSavePosition by rememberUpdatedState(onSavePosition)
    val currentOnNextEpisode by rememberUpdatedState(onNextEpisode)

    val initialIdx = remember(streams, preferredQuality) {
        if (preferredQuality.isNullOrBlank()) 0
        else streams.indexOfFirst { it.label.equals(preferredQuality, ignoreCase = true) }.coerceAtLeast(0)
    }
    var selectedIndex by remember(streams) { mutableIntStateOf(initialIdx) }
    var userSelectedQuality by remember(streams) { mutableStateOf(false) }
    var triedIndices by remember(streams) { mutableStateOf(emptySet<Int>()) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var subtitlesEnabled by remember { mutableStateOf(true) }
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

    PlayerSystemUi(exoPlayer = exoPlayer, onSavePosition = currentOnSavePosition)

    DisposableEffect(exoPlayer, audioBoostEnabled, audioSessionId) {
        val enhancer = if (audioBoostEnabled) {
            ExoPlayerFactory.attachLoudnessEnhancer(audioSessionId)
        } else null
        onDispose { runCatching { enhancer?.release() } }
    }

    LaunchedEffect(gestureHint) {
        if (gestureHint != null) {
            delay(800)
            gestureHint = null
        }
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

    LaunchedEffect(subtitlesEnabled) {
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesEnabled)
            .build()
    }

    DisposableEffect(exoPlayer, hasNextEpisode, streams) {
        val listener = object : Player.Listener {
            override fun onAudioSessionIdChanged(newSessionId: Int) {
                audioSessionId = newSessionId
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
                val updatedTried = triedIndices + selectedIndex
                triedIndices = updatedTried
                val nextIndex = streams.indices.firstOrNull { it !in updatedTried }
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
            if (!sub.url.startsWith("http", ignoreCase = true)) return@mapIndexedNotNull null
            val builder = MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setMimeType(subtitleMimeType(sub.url))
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
                if (isLocked || isInPip) return@pointerInput
                detectTapGestures(
                    onDoubleTap = { offset ->
                        val isRight = offset.x > size.width / 2f
                        val delta = if (isRight) 10_000L else -10_000L
                        val maxDuration = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                        exoPlayer.seekTo((exoPlayer.currentPosition + delta).coerceIn(0L, maxDuration))
                        gestureHint = if (isRight) "+10ث" else "-10ث"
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
                        runCatching {
                            subtitleView?.setStyle(
                                CaptionStyleCompat(
                                    Color.White.toArgb(),
                                    Color.Transparent.toArgb(),
                                    Color.Transparent.toArgb(),
                                    CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                                    Color.Black.toArgb(),
                                    null
                                )
                            )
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
                hasNextEpisode = hasNextEpisode,
                hasMultipleQualities = streams.size > 1,
                onBack = onBack,
                onToggleAudioBoost = {
                    audioBoostEnabled = !audioBoostEnabled
                    gestureHint = if (audioBoostEnabled) "تعزيز الصوت مفعل" else "الصوت القياسي"
                },
                onToggleSubtitles = {
                    subtitlesEnabled = !subtitlesEnabled
                    gestureHint = if (subtitlesEnabled) "الترجمة مفعلة" else "الترجمة متوقفة"
                },
                onNextEpisode = currentOnNextEpisode,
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
                }
            )
        } else if (!isInPip && isLocked) {
            IconButton(
                onClick = { isLocked = false },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = "فتح القفل", tint = Color.White)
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
}

private fun subtitleMimeType(url: String): String {
    val clean = url.substringBefore('?').lowercase()
    return when {
        clean.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
        clean.endsWith(".ass") || clean.endsWith(".ssa") -> MimeTypes.TEXT_SSA
        clean.endsWith(".ttml") || clean.endsWith(".dfxp") -> MimeTypes.APPLICATION_TTML
        else -> MimeTypes.TEXT_VTT
    }
}
