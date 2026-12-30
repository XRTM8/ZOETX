package com.otium.zoet.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.otium.zoet.ui.theme.ZoetRatingStar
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
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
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
    val kicker = if (entry.episodeNumber > 0) "المتابعة · ح ${entry.episodeNumber}" else "متابعة المشاهدة"
    val timeLabel = remember(entry.positionMs, entry.durationMs) {
        when {
            entry.durationMs > entry.positionMs && entry.positionMs > 0L -> {
                "متبقي ${ZoetBidi.formatTimestamp(entry.durationMs - entry.positionMs)}"
            }
            entry.positionMs > 0L -> ZoetBidi.formatTimestamp(entry.positionMs)
            else -> ""
        }
    }

    Surface(
        color = Color(0xFF0E0E0E),
        shape = shape,
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (pressed) 0.18f else 0.09f)),
        modifier = modifier
            .fillMaxWidth()
            .height(86.dp)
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
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle ambient cinema artwork bleeding cleanly from the start edge
            if (entry.poster.isNotBlank()) {
                val req = remember(entry.poster) {
                    ImageRequest.Builder(context)
                        .data(entry.poster)
                        .size(320, 180)
                        .crossfade(160)
                        .build()
                }
                AsyncImage(
                    model = req,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth(0.58f)
                        .fillMaxHeight()
                        .align(Alignment.CenterStart)
                        .graphicsLayer { alpha = 0.50f }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Color.Black.copy(alpha = 0.22f),
                                0.34f to Color(0xFF0C0C0C).copy(alpha = 0.86f),
                                0.56f to Color(0xFF101010),
                                1.0f to Color(0xFF101010)
                            )
                        )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Sleek translucent dark glass play trigger on the artwork side
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.58f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "متابعة",
                        tint = Color(0xFFF2F2F0),
                        modifier = Modifier.size(21.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = kicker,
                        style = MaterialTheme.typography.labelSmall.copy(
                            textDirection = TextDirection.Rtl,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color(0xFFA8BFB8),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            textDirection = if (isArabicTitle) TextDirection.Rtl else TextDirection.Ltr
                        ),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (timeLabel.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                                textDirection = TextDirection.Rtl
                            ),
                            color = Color(0xFFD6D6D2),
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            if (progress > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth(animatedProgress)
                            .height(3.dp)
                            .background(ZoetRatingStar)
                    )
                }
            }
        }
    }
}
