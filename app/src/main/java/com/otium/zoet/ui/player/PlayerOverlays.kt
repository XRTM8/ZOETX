package com.otium.zoet.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SubtitlesOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.otium.zoet.data.EpisodeItem
import com.otium.zoet.data.StreamSource
import com.otium.zoet.data.SubtitleTrack
import com.otium.zoet.ui.components.CapsuleOption
import com.otium.zoet.ui.components.ZoetBadgePill
import com.otium.zoet.ui.components.ZoetCapsuleStyle
import com.otium.zoet.ui.components.ZoetSegmentedCapsule
import com.otium.zoet.ui.components.ZoetSlidingPillRow
import com.otium.zoet.ui.components.performCrispTick
import com.otium.zoet.ui.theme.ZoetBorder
import com.otium.zoet.ui.theme.ZoetBorderStrong
import com.otium.zoet.ui.theme.ZoetError
import com.otium.zoet.ui.theme.ZoetOnPrimary
import com.otium.zoet.ui.theme.ZoetPrimary
import com.otium.zoet.ui.theme.ZoetSurface
import com.otium.zoet.ui.theme.ZoetSurfaceElevated
import com.otium.zoet.ui.theme.ZoetSurfaceHighlight
import com.otium.zoet.ui.theme.ZoetSurfaceVariant
import com.otium.zoet.ui.theme.ZoetTextSecondary
import com.otium.zoet.ui.util.ZoetBidi

/**
 * Calm cinema top bar: Back, clean title (+ optional episode subtitle), and subtle Lock.
 */
@Composable
fun PlayerTopBar(
    title: String,
    subtitle: String = "",
    onBack: () -> Unit,
    onLock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = remember(title) { ZoetBidi.containsArabic(title) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.80f), Color.Black.copy(alpha = 0.30f), Color.Transparent)
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDirection = if (isArabic) TextDirection.Rtl else TextDirection.Ltr
                    ),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.68f),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        IconButton(onClick = onLock, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.Default.LockOpen,
                contentDescription = "قفل الشاشة",
                tint = Color.White.copy(alpha = 0.88f)
            )
        }
    }
}

/**
 * Pure 3-button cinema center transport: -10s, Play/Pause, +10s.
 */
@Composable
fun PlayerCenterControls(
    isPlaying: Boolean,
    isBuffering: Boolean,
    onRewind10: () -> Unit,
    onTogglePlay: () -> Unit,
    onForward10: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(36.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayerTransportButton(
            icon = Icons.Default.Replay10,
            contentDescription = "رجوع 10 ثوانٍ",
            size = 52.dp,
            iconSize = 30.dp,
            onClick = {
                performCrispTick(view)
                onRewind10()
            }
        )

        val interaction = remember { MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.90f else 1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
            label = "play_btn_scale"
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(if (isBuffering) Color.Transparent else Color.Black.copy(alpha = 0.44f))
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = {
                        performCrispTick(view)
                        onTogglePlay()
                    }
                )
        ) {
            if (!isBuffering) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        PlayerTransportButton(
            icon = Icons.Default.Forward10,
            contentDescription = "تقديم 10 ثوانٍ",
            size = 52.dp,
            iconSize = 30.dp,
            onClick = {
                performCrispTick(view)
                onForward10()
            }
        )
    }
}

@Composable
private fun PlayerTransportButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "transport_scale"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.34f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White.copy(alpha = 0.94f),
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Sleek bottom cinema dock:
 * - Full-width slim seekbar with buffered rail & only 2 clean tabular timestamps (elapsed / -remaining)
 * - ONE balanced control line with max 4 calm icon+label actions (Episodes, Subtitles, Settings, PiP)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerBottomBar(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    hasSubtitles: Boolean,
    subtitlesEnabled: Boolean,
    hasEpisodes: Boolean,
    onSeekTo: (Long) -> Unit,
    onScrubStateChange: (Boolean) -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnterPip: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    val safeDuration = durationMs.coerceAtLeast(0L)
    val displayFraction = if (isScrubbing) {
        scrubFraction
    } else if (safeDuration > 0L) {
        (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val displayPosMs = if (isScrubbing) (safeDuration * scrubFraction).toLong() else positionMs
    val remainingMs = (safeDuration - displayPosMs).coerceAtLeast(0L)
    val bufferedFrac = if (safeDuration > 0L) (bufferedMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.50f), Color.Black.copy(alpha = 0.88f))
                )
            )
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 10.dp, top = 20.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Floating preview timestamp strictly while scrubbing
        AnimatedVisibility(
            visible = isScrubbing && safeDuration > 0L,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(120)),
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Surface(
                color = Color.White,
                shape = CircleShape,
                modifier = Modifier.padding(bottom = 2.dp)
            ) {
                Text(
                    text = ZoetBidi.formatTimestamp(displayPosMs),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                )
            }
        }

        // Sleek seekbar with 2 tabular timestamps
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = ZoetBidi.formatTimestamp(displayPosMs),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.92f),
                maxLines = 1
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                LinearProgressIndicator(
                    progress = { bufferedFrac },
                    color = Color.White.copy(alpha = 0.30f),
                    trackColor = Color.White.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .padding(horizontal = 2.dp)
                )
                Slider(
                    value = displayFraction,
                    onValueChange = { frac ->
                        if (!isScrubbing) {
                            isScrubbing = true
                            onScrubStateChange(true)
                        }
                        scrubFraction = frac.coerceIn(0f, 1f)
                    },
                    onValueChangeFinished = {
                        val target = (safeDuration * scrubFraction).toLong()
                        onSeekTo(target)
                        isScrubbing = false
                        onScrubStateChange(false)
                    },
                    enabled = safeDuration > 0L,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFF2F2F0),
                        activeTrackColor = Color(0xFFF2F2F0),
                        inactiveTrackColor = Color.Transparent
                    ),
                    thumb = {
                        val thumbSize by animateDpAsState(
                            targetValue = if (isScrubbing) 16.dp else 12.dp,
                            animationSpec = tween(120),
                            label = "player_thumb_size"
                        )
                        Box(
                            modifier = Modifier
                                .size(thumbSize)
                                .clip(CircleShape)
                                .background(Color(0xFFF2F2F0))
                        )
                    },
                    track = { sliderState ->
                        val frac = ((sliderState.value - sliderState.valueRange.start) /
                            (sliderState.valueRange.endInclusive - sliderState.valueRange.start))
                            .coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(Color.Transparent)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(3.5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF2F2F0))
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                )
            }
            Text(
                text = if (safeDuration > 0L) "-${ZoetBidi.formatTimestamp(remainingMs)}" else "--:--",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.65f),
                maxLines = 1
            )
        }

        // Single calm, borderless action row (max 4 balanced items)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasEpisodes) {
                    PlayerDockButton(
                        label = "الحلقات",
                        icon = Icons.AutoMirrored.Filled.List,
                        onClick = onOpenEpisodes
                    )
                }
                if (hasSubtitles) {
                    PlayerDockButton(
                        label = "الترجمة",
                        icon = if (subtitlesEnabled) Icons.Default.Subtitles else Icons.Default.SubtitlesOff,
                        highlighted = subtitlesEnabled,
                        onClick = onOpenSubtitles
                    )
                }
                PlayerDockButton(
                    label = "الإعدادات",
                    icon = Icons.Default.Tune,
                    onClick = onOpenSettings
                )
            }
            IconButton(
                onClick = onEnterPip,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PictureInPictureAlt,
                    contentDescription = "صورة داخل صورة",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PlayerDockButton(
    label: String,
    icon: ImageVector,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "dock_btn_scale"
    )
    val fg = if (highlighted) Color.White else Color.White.copy(alpha = 0.78f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(40.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    performCrispTick(view)
                    onClick()
                }
            )
            .padding(horizontal = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun BoxScope.SkipIntroPill(
    visible: Boolean,
    controlsVisible: Boolean,
    onSkip: () -> Unit
) {
    val bottomPad = if (controlsVisible) 108.dp else 28.dp
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + slideInVertically { it / 2 },
        exit = fadeOut(tween(180)) + slideOutVertically { it / 2 },
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .navigationBarsPadding()
            .padding(end = 22.dp, bottom = bottomPad)
    ) {
        Surface(
            color = Color.White,
            shape = CircleShape,
            shadowElevation = 6.dp,
            modifier = Modifier
                .height(42.dp)
                .clip(CircleShape)
                .clickable(onClick = onSkip)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.FastForward,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "تخطي الشارة",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.Black
                )
            }
        }
    }
}

@Composable
fun NextEpisodeOverlay(
    onNext: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    secondsLeft: Int? = null,
    progress: Float = 0f,
    controlsVisible: Boolean = false
) {
    val bottomPad = if (controlsVisible) 108.dp else 28.dp
    Surface(
        color = ZoetSurfaceElevated.copy(alpha = 0.94f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, ZoetBorderStrong),
        shadowElevation = 8.dp,
        modifier = modifier
            .navigationBarsPadding()
            .padding(end = 22.dp, bottom = bottomPad)
    ) {
        Column(modifier = Modifier.width(228.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("إلغاء", color = ZoetTextSecondary, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onNext,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZoetPrimary,
                        contentColor = ZoetOnPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(
                        text = if (secondsLeft != null && secondsLeft > 0) "التالية ($secondsLeft)" else "الحلقة التالية",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = ZoetPrimary,
                    trackColor = ZoetSurfaceVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }
        }
    }
}

@Composable
fun DoubleTapSeekIndicator(
    isForward: Boolean,
    accumulatedSeconds: Int,
    modifier: Modifier = Modifier
) {
    val padStart = if (isForward) 0.dp else 56.dp
    val padEnd = if (isForward) 56.dp else 0.dp
    Surface(
        color = Color.Black.copy(alpha = 0.62f),
        shape = CircleShape,
        modifier = modifier.padding(start = padStart, end = padEnd)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = if (isForward) Icons.Default.FastForward else Icons.Default.FastRewind,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = if (isForward) "+${accumulatedSeconds}ث" else "-${accumulatedSeconds}ث",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = Color.White
            )
        }
    }
}

@Composable
fun GestureHudPill(
    isBrightness: Boolean,
    fraction: Float,
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0f, 1f)
    val icon = when {
        isBrightness && clamped < 0.45f -> Icons.Default.BrightnessLow
        isBrightness -> Icons.Default.BrightnessHigh
        clamped <= 0.01f -> Icons.AutoMirrored.Filled.VolumeOff
        else -> Icons.AutoMirrored.Filled.VolumeUp
    }
    val pct = (clamped * 100).toInt()
    Surface(
        color = Color.Black.copy(alpha = 0.72f),
        shape = CircleShape,
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 56.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            LinearProgressIndicator(
                progress = { clamped },
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.22f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .width(88.dp)
                    .height(3.dp)
            )
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = Color.White,
                modifier = Modifier.width(30.dp),
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
fun BoxScope.PlayerErrorOverlay(
    message: String,
    canSwitchQuality: Boolean,
    onRetry: () -> Unit,
    onSwitchQuality: () -> Unit
) {
    Surface(
        color = ZoetSurfaceElevated.copy(alpha = 0.94f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, ZoetBorderStrong),
        modifier = Modifier
            .align(Alignment.Center)
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = ZoetError,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onRetry,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZoetPrimary,
                        contentColor = ZoetOnPrimary
                    )
                ) {
                    Text("إعادة المحاولة", style = MaterialTheme.typography.labelLarge)
                }
                if (canSwitchQuality) {
                    Surface(
                        color = ZoetSurfaceVariant,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, ZoetBorderStrong),
                        modifier = Modifier
                            .height(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onSwitchQuality)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text("تغيير الجودة", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

enum class PlayerSettingsTab { QUALITY, PLAYBACK, SUBTITLES }

/**
 * Unified AMOLED Player Settings sheet with animated sliding capsule tabs:
 * Quality, Playback (Speed / Aspect / Audio Boost), and Subtitles (Track / Size / Position).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSettingsSheet(
    initialTab: PlayerSettingsTab = PlayerSettingsTab.QUALITY,
    streams: List<StreamSource>,
    selectedStreamIndex: Int,
    onSelectStream: (Int, StreamSource) -> Unit,
    currentSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    resizeModeIndex: Int,
    onSelectResizeMode: (Int) -> Unit,
    audioBoostEnabled: Boolean,
    onToggleAudioBoost: (Boolean) -> Unit,
    subtitles: List<SubtitleTrack>,
    selectedSubtitleIndex: Int,
    subtitleSizePreset: Int,
    subtitlePositionPreset: Int,
    onSelectSubtitle: (Int) -> Unit,
    onChangeSubtitleSize: (Int) -> Unit,
    onChangeSubtitlePosition: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val hasSubs = subtitles.isNotEmpty()
    val hasQualities = streams.size > 1
    val tabs = remember(hasQualities, hasSubs) {
        buildList {
            if (hasQualities) add(CapsuleOption(PlayerSettingsTab.QUALITY, "الجودة"))
            add(CapsuleOption(PlayerSettingsTab.PLAYBACK, "التشغيل"))
            if (hasSubs) add(CapsuleOption(PlayerSettingsTab.SUBTITLES, "الترجمة"))
        }
    }
    var activeTab by rememberSaveable(tabs) {
        mutableStateOf(
            if (tabs.any { it.value == initialTab }) initialTab else tabs.first().value
        )
    }

    val isLandscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ZoetSurfaceElevated,
        sheetMaxWidth = if (isLandscape) 400.dp else BottomSheetDefaults.SheetMaxWidth,
        dragHandle = { BottomSheetDefaults.DragHandle(color = ZoetBorderStrong) },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (tabs.size > 1) {
                ZoetSegmentedCapsule(
                    options = tabs,
                    selected = activeTab,
                    onSelect = { activeTab = it },
                    style = ZoetCapsuleStyle.PRIMARY,
                    height = 40.dp,
                    containerColor = ZoetSurfaceVariant
                )
            }

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                label = "player_settings_tab"
            ) { tab ->
                when (tab) {
                    PlayerSettingsTab.QUALITY -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            streams.forEachIndexed { idx, source ->
                                val label = source.label.ifEmpty { "جودة ${idx + 1}" }
                                val kindTag = source.kind.uppercase(java.util.Locale.US)
                                    .takeIf { it == "HLS" || it == "MP4" }
                                SheetChoicePill(
                                    label = label,
                                    badge = kindTag,
                                    selected = idx == selectedStreamIndex,
                                    onClick = { onSelectStream(idx, source) }
                                )
                            }
                        }
                    }

                    PlayerSettingsTab.PLAYBACK -> {
                        val speedOptions = remember {
                            listOf(
                                CapsuleOption(0.5f, "0.5×"),
                                CapsuleOption(0.75f, "0.75×"),
                                CapsuleOption(1.0f, "1×"),
                                CapsuleOption(1.25f, "1.25×"),
                                CapsuleOption(1.5f, "1.5×"),
                                CapsuleOption(2.0f, "2×")
                            )
                        }
                        val resizeOptions = remember {
                            listOf(
                                CapsuleOption(0, "ملاءمة"),
                                CapsuleOption(1, "ملء"),
                                CapsuleOption(2, "تمديد")
                            )
                        }
                        val boostOptions = remember {
                            listOf(
                                CapsuleOption(false, "قياسي"),
                                CapsuleOption(true, "معزّز")
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SettingGroupLabel("السرعة")
                            ZoetSegmentedCapsule(
                                options = speedOptions,
                                selected = currentSpeed,
                                onSelect = onSelectSpeed,
                                style = ZoetCapsuleStyle.PRIMARY,
                                height = 40.dp,
                                containerColor = ZoetSurfaceVariant,
                                horizontalPadding = 2.dp
                            )
                            SettingGroupLabel("نسبة العرض")
                            ZoetSegmentedCapsule(
                                options = resizeOptions,
                                selected = resizeModeIndex.coerceIn(0, 2),
                                onSelect = onSelectResizeMode,
                                style = ZoetCapsuleStyle.PRIMARY,
                                height = 40.dp,
                                containerColor = ZoetSurfaceVariant
                            )
                            SettingGroupLabel("الصوت")
                            ZoetSegmentedCapsule(
                                options = boostOptions,
                                selected = audioBoostEnabled,
                                onSelect = onToggleAudioBoost,
                                style = ZoetCapsuleStyle.PRIMARY,
                                height = 40.dp,
                                containerColor = ZoetSurfaceVariant
                            )
                        }
                    }

                    PlayerSettingsTab.SUBTITLES -> {
                        val sizeOptions = remember {
                            listOf(
                                CapsuleOption(0, "صغير"),
                                CapsuleOption(1, "متوسط"),
                                CapsuleOption(2, "كبير")
                            )
                        }
                        val posOptions = remember {
                            listOf(
                                CapsuleOption(0, "عادي"),
                                CapsuleOption(1, "مرتفع")
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SettingGroupLabel("الحجم")
                            ZoetSegmentedCapsule(
                                options = sizeOptions,
                                selected = subtitleSizePreset.coerceIn(0, 2),
                                onSelect = onChangeSubtitleSize,
                                style = ZoetCapsuleStyle.PRIMARY,
                                height = 38.dp,
                                containerColor = ZoetSurfaceVariant
                            )
                            SettingGroupLabel("الموضع")
                            ZoetSegmentedCapsule(
                                options = posOptions,
                                selected = subtitlePositionPreset.coerceIn(0, 1),
                                onSelect = onChangeSubtitlePosition,
                                style = ZoetCapsuleStyle.PRIMARY,
                                height = 38.dp,
                                containerColor = ZoetSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            SheetChoicePill(
                                label = "إيقاف الترجمة",
                                selected = selectedSubtitleIndex < 0,
                                onClick = { onSelectSubtitle(-1) }
                            )
                            subtitles.forEachIndexed { idx, track ->
                                val label = track.label.ifBlank { track.lang.ifBlank { "ترجمة ${idx + 1}" } }
                                SheetChoicePill(
                                    label = label,
                                    badge = track.lang.takeIf { it.isNotBlank() && it.length <= 4 }?.uppercase(),
                                    selected = idx == selectedSubtitleIndex,
                                    onClick = { onSelectSubtitle(idx) }
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SettingGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Rtl),
        color = ZoetTextSecondary,
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * Kept for DetailScreen offline download quality selection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QualitySelectionSheet(
    streams: List<StreamSource>,
    selectedIndex: Int,
    onSelect: (Int, StreamSource) -> Unit,
    onDismiss: () -> Unit
) {
    val isLandscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ZoetSurfaceElevated,
        sheetMaxWidth = if (isLandscape) 400.dp else BottomSheetDefaults.SheetMaxWidth,
        dragHandle = { BottomSheetDefaults.DragHandle(color = ZoetBorderStrong) },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "اختر الجودة",
                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Rtl),
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            streams.forEachIndexed { idx, source ->
                val label = source.label.ifEmpty { "جودة ${idx + 1}" }
                SheetChoicePill(
                    label = label,
                    badge = ZoetBidi.extractQualityBadge(label),
                    selected = idx == selectedIndex,
                    onClick = { onSelect(idx, source) }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodesSelectionSheet(
    episodes: List<EpisodeItem>,
    currentEpisodeNumber: Int,
    episodeProgress: Map<String, Float> = emptyMap(),
    onSelect: (EpisodeItem) -> Unit,
    onDismiss: () -> Unit
) {
    val seasons = remember(episodes) { episodes.map { it.season }.distinct().sorted() }
    val initialSeason = remember(episodes, currentEpisodeNumber) {
        episodes.firstOrNull { it.number == currentEpisodeNumber }?.season
            ?: seasons.firstOrNull()
            ?: 1
    }
    var selectedSeason by rememberSaveable(seasons) { mutableIntStateOf(initialSeason) }
    val visible = remember(episodes, selectedSeason, seasons.size) {
        if (seasons.size > 1) episodes.filter { it.season == selectedSeason } else episodes
    }

    val isLandscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ZoetSurfaceElevated,
        sheetMaxWidth = if (isLandscape) 400.dp else BottomSheetDefaults.SheetMaxWidth,
        dragHandle = { BottomSheetDefaults.DragHandle(color = ZoetBorderStrong) },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "الحلقات (${visible.size})",
                style = MaterialTheme.typography.titleMedium.copy(
                    textDirection = TextDirection.Rtl,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            if (seasons.size > 1) {
                val seasonOpts = remember(seasons) { seasons.map { CapsuleOption(it, "الموسم $it") } }
                ZoetSlidingPillRow(
                    options = seasonOpts,
                    selected = selectedSeason,
                    onSelect = { selectedSeason = it },
                    style = ZoetCapsuleStyle.PRIMARY,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    pillHeight = 36.dp
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
            ) {
                items(visible, key = { it.url }) { ep ->
                    val isCurrent = ep.number == currentEpisodeNumber
                    val label = if (ep.title.isNotBlank()) ep.title else "الحلقة ${ep.number}"
                    val pct = (episodeProgress[ep.url] ?: 0f).coerceIn(0f, 1f)
                    val bg by animateColorAsState(
                        targetValue = if (isCurrent) ZoetPrimary else ZoetSurface,
                        animationSpec = tween(180),
                        label = "ep_sheet_bg"
                    )
                    val fg = if (isCurrent) ZoetOnPrimary else Color.White
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = if (isCurrent) null else BorderStroke(1.dp, ZoetBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(ep) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "م${ep.season} • $label",
                                    color = fg,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (pct > 0.02f) {
                                    Text(
                                        text = if (pct >= 0.92f) "✓" else "${(pct * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (isCurrent) ZoetOnPrimary.copy(alpha = 0.8f) else ZoetTextSecondary
                                    )
                                }
                            }
                            if (pct > 0.02f) {
                                LinearProgressIndicator(
                                    progress = { pct },
                                    color = if (isCurrent) ZoetOnPrimary else ZoetPrimary,
                                    trackColor = if (isCurrent) ZoetOnPrimary.copy(alpha = 0.2f) else ZoetSurfaceHighlight,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetChoicePill(
    label: String,
    selected: Boolean,
    badge: String? = null,
    onClick: () -> Unit
) {
    val view = LocalView.current
    val bg by animateColorAsState(
        targetValue = if (selected) Color(0xFF242424) else ZoetSurface,
        animationSpec = tween(180),
        label = "choice_bg"
    )
    val fg = Color(0xFFF2F2F0)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, if (selected) Color.White.copy(alpha = 0.24f) else ZoetBorder),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                performCrispTick(view)
                onClick()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!badge.isNullOrBlank()) {
                    ZoetBadgePill(
                        text = badge,
                        containerColor = if (selected) Color.White.copy(alpha = 0.16f) else ZoetSurfaceVariant,
                        contentColor = if (selected) Color(0xFFF2F2F0) else ZoetTextSecondary,
                        borderColor = null
                    )
                }
            }
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = ZoetOnPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
