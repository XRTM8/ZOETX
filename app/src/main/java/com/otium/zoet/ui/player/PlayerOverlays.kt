package com.otium.zoet.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SubtitlesOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.otium.zoet.data.EpisodeItem
import com.otium.zoet.data.StreamSource
import com.otium.zoet.data.SubtitleTrack
import com.otium.zoet.ui.theme.ZoetSurface

@Composable
fun BoxScope.PlayerTopBar(
    title: String,
    audioBoostEnabled: Boolean,
    hasSubtitles: Boolean,
    subtitlesEnabled: Boolean,
    hasPreviousEpisode: Boolean,
    hasNextEpisode: Boolean,
    hasEpisodes: Boolean,
    hasMultipleQualities: Boolean,
    onBack: () -> Unit,
    onToggleAudioBoost: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenEpisodesSheet: () -> Unit,
    onCycleResize: () -> Unit,
    onOpenQualitySheet: () -> Unit,
    onEnterPip: () -> Unit,
    onLock: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.TopCenter)
            .background(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent))
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Row {
            IconButton(onClick = onToggleAudioBoost) {
                Icon(
                    Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "تعزيز الصوت",
                    tint = if (audioBoostEnabled) MaterialTheme.colorScheme.primary else Color.White
                )
            }
            if (hasSubtitles) {
                IconButton(onClick = onToggleSubtitles) {
                    Icon(
                        if (subtitlesEnabled) Icons.Default.Subtitles else Icons.Default.SubtitlesOff,
                        contentDescription = "الترجمة",
                        tint = Color.White
                    )
                }
            }
            if (hasPreviousEpisode) {
                IconButton(onClick = onPreviousEpisode) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "الحلقة السابقة", tint = Color.White)
                }
            }
            if (hasEpisodes) {
                IconButton(onClick = onOpenEpisodesSheet) {
                    Icon(Icons.AutoMirrored.Filled.List, contentDescription = "قائمة الحلقات", tint = Color.White)
                }
            }
            if (hasNextEpisode) {
                IconButton(onClick = onNextEpisode) {
                    Icon(Icons.Default.SkipNext, contentDescription = "الحلقة التالية", tint = Color.White)
                }
            }
            IconButton(onClick = onCycleResize) {
                Icon(Icons.Default.AspectRatio, contentDescription = "نسبة العرض", tint = Color.White)
            }
            if (hasMultipleQualities) {
                IconButton(onClick = onOpenQualitySheet) {
                    Icon(Icons.Default.Settings, contentDescription = "الجودة", tint = Color.White)
                }
            }
            IconButton(onClick = onEnterPip) {
                Icon(Icons.Default.PictureInPictureAlt, contentDescription = "صورة داخل صورة", tint = Color.White)
            }
            IconButton(onClick = onLock) {
                Icon(Icons.Default.LockOpen, contentDescription = "قفل الشاشة", tint = Color.White)
            }
        }
    }
}

@Composable
fun BoxScope.NextEpisodeOverlay(
    onNext: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = ZoetSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 20.dp, bottom = 72.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = Color.Gray)
            }
            Button(onClick = onNext) {
                Text("الحلقة التالية")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QualitySelectionSheet(
    streams: List<StreamSource>,
    selectedIndex: Int,
    onSelect: (Int, StreamSource) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = ZoetSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("اختر الجودة", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            streams.forEachIndexed { idx, source ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (idx == selectedIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(idx, source) }
                ) {
                    Text(
                        text = source.label.ifEmpty { "جودة ${idx + 1}" },
                        color = if (idx == selectedIndex) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitleSelectionSheet(
    subtitles: List<SubtitleTrack>,
    selectedIndex: Int,
    sizePreset: Int = 1,
    positionPreset: Int = 0,
    onChangeSize: (Int) -> Unit = {},
    onChangePosition: (Int) -> Unit = {},
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = ZoetSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("اختر الترجمة", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val sizeLabel = when (sizePreset) {
                    0 -> "الحجم: صغير"
                    2 -> "الحجم: كبير"
                    else -> "الحجم: متوسط"
                }
                val posLabel = if (positionPreset == 1) "الموقع: مرتفع" else "الموقع: عادي"
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onChangeSize((sizePreset + 1) % 3) }
                ) {
                    Text(sizeLabel, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(10.dp))
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onChangePosition(if (positionPreset == 0) 1 else 0) }
                ) {
                    Text(posLabel, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(10.dp))
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selectedIndex < 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(-1) }
            ) {
                Text(
                    text = "إيقاف الترجمة",
                    color = if (selectedIndex < 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp)
                )
            }
            subtitles.forEachIndexed { idx, track ->
                val isSelected = idx == selectedIndex
                val label = track.label.ifBlank { track.lang.ifBlank { "ترجمة ${idx + 1}" } }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(idx) }
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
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
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = ZoetSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("الحلقات", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            episodes.forEach { ep ->
                val isCurrent = ep.number == currentEpisodeNumber
                val label = if (ep.title.isNotBlank()) ep.title else "الحلقة ${ep.number}"
                val pct = (episodeProgress[ep.url] ?: 0f).coerceIn(0f, 1f)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(ep) }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "م${ep.season} • $label",
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (pct > 0.02f) {
                                Text(
                                    text = if (pct >= 0.95f) "✓" else "${(pct * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (pct > 0.02f) {
                            LinearProgressIndicator(
                                progress = { pct },
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                trackColor = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
