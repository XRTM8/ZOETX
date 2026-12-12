package com.otium.zoet.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.otium.zoet.data.StreamSource
import com.otium.zoet.ui.theme.ZoetSurface
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    title: String,
    streams: List<StreamSource>,
    initialPositionMs: Long = 0L,
    hasNextEpisode: Boolean = false,
    isLoading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onNextEpisode: () -> Unit = {},
    onEnterPip: () -> Unit,
    onSavePosition: (Long, Long) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var selectedIndex by remember(streams) { mutableIntStateOf(0) }
    var showServerSheet by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var resizeModeIndex by remember { mutableIntStateOf(0) }
    var speedIndex by remember { mutableIntStateOf(0) }
    var gestureHint by remember { mutableStateOf<String?>(null) }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT,
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
        AspectRatioFrameLayout.RESIZE_MODE_FILL
    )
    val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f)

    BackHandler(enabled = !isLocked, onBack = onBack)

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build()
    }

    LaunchedEffect(gestureHint) {
        if (gestureHint != null) {
            delay(900)
            gestureHint = null
        }
    }

    DisposableEffect(exoPlayer, hasNextEpisode) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && hasNextEpisode) {
                    onNextEpisode()
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val activity = context as? Activity
            val inPip = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N &&
                activity?.isInPictureInPictureMode == true
            if (event == Lifecycle.Event.ON_PAUSE && !inPip) {
                onSavePosition(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(Unit) {
        val activity = context as? Activity
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        activity?.window?.let { window ->
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            onSavePosition(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            exoPlayer.release()
            activity?.window?.let { window ->
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(streams, selectedIndex) {
        val source = streams.getOrNull(selectedIndex) ?: return@LaunchedEffect
        val pos = exoPlayer.currentPosition.coerceAtLeast(initialPositionMs).coerceAtLeast(0L)
        exoPlayer.setMediaItem(MediaItem.fromUri(source.url))
        exoPlayer.prepare()
        if (pos > 0L) exoPlayer.seekTo(pos)
        exoPlayer.playWhenReady = true
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var brightness by remember { mutableFloatStateOf(0.5f) }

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
                        val target = (exoPlayer.currentPosition + delta).coerceAtLeast(0L)
                        exoPlayer.seekTo(target)
                        gestureHint = if (isRight) "+10ث" else "-10ث"
                    }
                )
            }
            .pointerInput(isLocked) {
                if (isLocked) return@pointerInput
                detectVerticalDragGestures { change, dragAmount ->
                    val isRight = change.position.x > size.width / 2f
                    if (isRight) {
                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        val step = if (dragAmount < 0) 1 else -1
                        val nextVol = (curVol + step).coerceIn(0, maxVol)
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                        gestureHint = "الصوت ${(nextVol * 100 / maxVol.coerceAtLeast(1))}%"
                    } else {
                        val activity = context as? Activity
                        brightness = (brightness - dragAmount / 600f).coerceIn(0.05f, 1f)
                        activity?.window?.attributes = activity?.window?.attributes?.apply {
                            screenBrightness = brightness
                        }
                        gestureHint = "السطوع ${(brightness * 100).toInt()}%"
                    }
                }
            }
    ) {
        if (streams.isNotEmpty()) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    view.resizeMode = resizeModes[resizeModeIndex]
                    view.useController = !isLocked
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (!isLocked) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                    }
                    Text(text = title, color = Color.White, style = MaterialTheme.typography.titleSmall)
                }
                Row {
                    if (hasNextEpisode) {
                        IconButton(onClick = onNextEpisode) {
                            Icon(Icons.Default.SkipNext, contentDescription = "الحلقة التالية", tint = Color.White)
                        }
                    }
                    IconButton(onClick = {
                        speedIndex = (speedIndex + 1) % speeds.size
                        exoPlayer.playbackParameters = PlaybackParameters(speeds[speedIndex])
                        gestureHint = "${speeds[speedIndex]}x"
                    }) {
                        Icon(Icons.Default.Speed, contentDescription = "السرعة", tint = Color.White)
                    }
                    IconButton(onClick = {
                        resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
                    }) {
                        Icon(Icons.Default.AspectRatio, contentDescription = "نسبة العرض", tint = Color.White)
                    }
                    if (streams.size > 1) {
                        IconButton(onClick = { showServerSheet = true }) {
                            Icon(Icons.Default.Settings, contentDescription = "السيرفرات", tint = Color.White)
                        }
                    }
                    IconButton(onClick = onEnterPip) {
                        Icon(Icons.Default.PictureInPictureAlt, contentDescription = "صورة داخل صورة", tint = Color.White)
                    }
                    IconButton(onClick = { isLocked = true }) {
                        Icon(Icons.Default.LockOpen, contentDescription = "قفل الشاشة", tint = Color.White)
                    }
                }
            }
        } else {
            IconButton(
                onClick = { isLocked = false },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = "فتح القفل", tint = Color.White)
            }
        }

        gestureHint?.let { hint ->
            Surface(
                color = Color.Black.copy(alpha = 0.7f),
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
        } else if (error != null && streams.isEmpty()) {
            Text(text = error, color = Color.White, modifier = Modifier.align(Alignment.Center))
        }
    }

    if (showServerSheet) {
        ModalBottomSheet(onDismissRequest = { showServerSheet = false }, containerColor = ZoetSurface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("اختر السيرفر", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                streams.forEachIndexed { idx, source ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (idx == selectedIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedIndex = idx
                                showServerSheet = false
                            }
                    ) {
                        Text(
                            text = source.label.ifEmpty { "سيرفر ${idx + 1}" },
                            color = if (idx == selectedIndex) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
