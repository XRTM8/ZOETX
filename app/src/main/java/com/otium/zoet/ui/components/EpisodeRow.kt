package com.otium.zoet.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.otium.zoet.data.EpisodeItem
import com.otium.zoet.ui.theme.ZoetBorder
import com.otium.zoet.ui.theme.ZoetBorderStrong
import com.otium.zoet.ui.theme.ZoetOnPrimary
import com.otium.zoet.ui.theme.ZoetPrimary
import com.otium.zoet.ui.theme.ZoetSurface
import com.otium.zoet.ui.theme.ZoetSurfaceElevated
import com.otium.zoet.ui.theme.ZoetSurfaceHighlight
import com.otium.zoet.ui.theme.ZoetSurfaceVariant
import com.otium.zoet.ui.theme.ZoetTextSecondary
import com.otium.zoet.ui.util.ZoetBidi

@Composable
fun EpisodeRow(
    episode: EpisodeItem,
    progress: Float,
    isCurrent: Boolean = false,
    isDownloaded: Boolean = false,
    downloadProgress: Float? = null,
    onDownloadClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val isDone = progress >= 0.9f
    val clampedProgress = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "ep_progress"
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "ep_press"
    )
    val shape = RoundedCornerShape(14.dp)
    val epLabel = episode.title.ifEmpty { "الحلقة ${episode.number}" }
    val isArabic = remember(epLabel) { ZoetBidi.containsArabic(epLabel) }
    val numText = remember(episode.number) {
        if (episode.number in 1..9) "0${episode.number}" else episode.number.toString()
    }

    Surface(
        shape = shape,
        color = if (isCurrent) ZoetSurfaceElevated else ZoetSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCurrent) ZoetBorderStrong else ZoetBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 36.dp, height = 34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isCurrent) ZoetPrimary else ZoetSurfaceVariant)
                ) {
                    Text(
                        text = numText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (isCurrent) ZoetOnPrimary else ZoetTextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = epLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDirection = if (isArabic) TextDirection.Rtl else TextDirection.Ltr
                        ),
                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isCurrent) {
                        Text(
                            text = "آخر حلقة شاهدتها",
                            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Rtl),
                            color = ZoetTextSecondary,
                            maxLines = 1
                        )
                    } else if (isDone) {
                        Text(
                            text = "تمت المشاهدة",
                            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Rtl),
                            color = ZoetTextSecondary,
                            maxLines = 1
                        )
                    }
                }
                if (onDownloadClick != null) {
                    IconButton(
                        onClick = onDownloadClick,
                        modifier = Modifier.size(48.dp)
                    ) {
                        when {
                            downloadProgress != null -> {
                                CircularProgressIndicator(
                                    progress = { downloadProgress.coerceIn(0f, 1f) },
                                    strokeWidth = 2.dp,
                                    color = ZoetPrimary,
                                    trackColor = ZoetSurfaceHighlight,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            isDownloaded -> {
                                Icon(
                                    imageVector = Icons.Default.DownloadDone,
                                    contentDescription = "محمّلة",
                                    tint = ZoetPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "تنزيل أوفلاين",
                                    tint = ZoetTextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isCurrent) ZoetPrimary else ZoetSurfaceVariant)
                ) {
                    Icon(
                        imageVector = if (isDone && !isCurrent) Icons.Default.Check else Icons.Default.PlayArrow,
                        contentDescription = "تشغيل",
                        tint = when {
                            isCurrent -> ZoetOnPrimary
                            isDone -> ZoetTextSecondary
                            else -> ZoetPrimary
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (clampedProgress > 0.02f && !isDone) {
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
