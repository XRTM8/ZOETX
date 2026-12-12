package com.otium.zoet.ui.screens

import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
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
import androidx.compose.runtime.setValue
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

    val initialIdx = remember(streams, preferredQuality) {
        if (preferredQuality.isNullOrBlank()) 0
        else streams.indexOfFirst { it.label.equals(preferredQuality, ignoreCase = true) }.coerceAtLeast(0)
    }
    var selectedIndex by remember(streams) { mutableIntStateOf(initialIdx) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var subtitlesEnabled by remember { mutableStateOf(true) }
    var showNextOverlay by remember { mutableStateOf(false) }
    var nextOverlayDismissed by remember(streams, title) { mutableStateOf(false) }
    var resizeModeIndex by remember(initialResizeMode) { mutableIntStateOf(initialResizeMode.coerceIn(0, 2)) }
    var audioBoostEnabled by remember { mutableStateOf(false) }
    var playbackFailed by remember(streams) { mutableStateOf(false) }
    var appliedInitialSeek by remember(streams) { mutableStateOf(false) }
    var gestureHint by remember { mutableStateOf<String?>(null) }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT,
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
        AspectRatioFrameLayout.RESIZE_MODE_FILL
    )
    val resizeLabels = listOf("ملاءمة", "ملء الشاشة", "تمديد")

    BackHandler(enabled = !isLocked, onBack = onBack)

    val exoPlayer = remember { ExoPlayerFactory.create(context) }

    PlayerSystemUi(exoPlayer = exoPlayer, onSavePosition = onSavePosition)

    DisposableEffect(exoPlayer, audioBoostEnabled) {
        val enhancer = if (audioBoostEnabled) {
            ExoPlayerFactory.attachLoudnessEnhancer(exoPlayer.audioSessionId)
        } else null
        onDispose { runCatching { enhancer?.release() } }
    }

    LaunchedEffect(gestureHint) {
        if (gestureHint != null) {
            delay(800)
            gestureHint = null
        }
    }

    LaunchedEffect(exoPlayer, hasNextEpisode, nextOverlayDismissed) {
        while (hasNextEpisode && !nextOverlayDismissed) {
            val dur = exoPlayer.duration
            val pos = exoPlayer.currentPosition
            showNextOverlay = dur > 30_000L && pos > 0L && (dur - pos) <= 15_000L
            delay(1000)
        }
        showNextOverlay = false
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            delay(10_000)
            if (exoPlayer.isPlaying) {
                onSavePosition(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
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
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && hasNextEpisode) onNextEpisode()
            }

            override fun onPlayerError(error: PlaybackException) {
                if (selectedIndex + 1 < streams.size) {
                    selectedIndex += 1
                    gestureHint = "تبديل تلقائي إلى ${streams[selectedIndex].label}"
                } else {
                    playbackFailed = true
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    LaunchedEffect(streams, subtitles, selectedIndex) {
        val source = streams.getOrNull(selectedIndex) ?: return@LaunchedEffect
        if (!source.url.startsWith("http", ignoreCase = true)) {
            playbackFailed = true
            return@LaunchedEffect
        }
        val pos = if (!appliedInitialSeek) {
            appliedInitialSeek = true
            initialPositionMs.coerceAtLeast(0L)
        } else {
            runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(0L)
        }
        val subConfigs = subtitles.mapNotNull { sub ->
            if (!sub.url.startsWith("http", ignoreCase = true)) return@mapNotNull null
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setMimeType(MimeTypes.TEXT_VTT)
                .setLanguage(sub.lang)
                .setLabel(sub.label)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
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
            .pointerInput(isLocked) {
                if (isLocked) return@pointerInput
                detectTapGestures(
                    onDoubleTap = { offset ->
                        val isRight = offset.x > size.width / 2f
                        val delta = if (isRight) 10_000L else -10_000L
                        exoPlayer.seekTo((exoPlayer.currentPosition + delta).coerceAtLeast(0L))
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
                    view.useController = !isLocked
                    view.findViewById<View>(androidx.media3.ui.R.id.exo_settings)?.visibility = View.GONE
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (!isLocked && controlsVisible) {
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
                onNextEpisode = onNextEpisode,
                onCycleResize = {
                    val next = (resizeModeIndex + 1) % resizeModes.size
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
        } else if (isLocked) {
            IconButton(
                onClick = { isLocked = false },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = "فتح القفل", tint = Color.White)
            }
        }

        if (showNextOverlay && hasNextEpisode && !isLocked) {
            NextEpisodeOverlay(
                onNext = onNextEpisode,
                onDismiss = {
                    nextOverlayDismissed = true
                    showNextOverlay = false
                }
            )
        }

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
                selectedIndex = idx
                onSelectQuality(source.label)
                showQualitySheet = false
            },
            onDismiss = { showQualitySheet = false }
        )
    }
}
