package com.otium.zoet.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.otium.zoet.data.HistoryEntry
import com.otium.zoet.ui.theme.ZoetBorderStrong
import com.otium.zoet.ui.theme.ZoetOnPrimary
import com.otium.zoet.ui.theme.ZoetPrimary
import com.otium.zoet.ui.theme.ZoetSurfaceElevated
import com.otium.zoet.ui.theme.ZoetSurfaceVariant
import com.otium.zoet.ui.theme.ZoetTextSecondary
import com.otium.zoet.ui.util.ZoetBidi

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ResumeWatchPill(
    entry: HistoryEntry,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "resume_press"
    )
    val progress = remember(entry.positionMs, entry.durationMs) {
        if (entry.durationMs > 0L) (entry.positionMs.toFloat() / entry.durationMs.toFloat()).coerceIn(0f, 1f)
        else 0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "resume_progress"
    )
    val shape = RoundedCornerShape(18.dp)
    val isArabicTitle = remember(entry.title) { ZoetBidi.containsArabic(entry.title) }

    Surface(
        color = ZoetSurfaceElevated,
        shape = shape,
        border = BorderStroke(1.dp, ZoetBorderStrong.copy(alpha = 0.75f)),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
    ) {
        Column {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (entry.poster.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ZoetSurfaceVariant)
                        ) {
                            val req = remember(entry.poster) {
                                ImageRequest.Builder(context)
                                    .data(entry.poster)
                                    .size(120, 156)
                                    .crossfade(120)
                                    .build()
                            }
                            AsyncImage(
                                model = req,
                                contentDescription = entry.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        Surface(
                            color = ZoetPrimary,
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = "متابعة",
                                    tint = ZoetOnPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "متابعة المشاهدة",
                            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Rtl),
                            color = ZoetTextSecondary
                        )
                        val epSuffix = if (entry.episodeNumber > 0) " • ح ${entry.episodeNumber}" else ""
                        Text(
                            text = "${entry.title}$epSuffix",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDirection = if (isArabicTitle) TextDirection.Rtl else TextDirection.Ltr
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.positionMs > 0L) {
                            val label = if (entry.durationMs > entry.positionMs) {
                                "${ZoetBidi.formatTimestamp(entry.positionMs)} / ${ZoetBidi.formatTimestamp(entry.durationMs)}"
                            } else {
                                ZoetBidi.formatTimestamp(entry.positionMs)
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = ZoetTextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    color = ZoetPrimary,
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "تشغيل",
                            tint = ZoetOnPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            if (progress > 0.01f) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = ZoetPrimary,
                    trackColor = ZoetSurfaceVariant,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                )
            }
        }
    }
}
