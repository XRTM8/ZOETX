package com.otium.zoet.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.otium.zoet.data.DownloadMeta
import com.otium.zoet.data.EpisodeMedia
import com.otium.zoet.data.OfflineDownloads
import com.otium.zoet.data.ZoetRepository
import com.otium.zoet.ui.player.QualitySelectionSheet
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.otium.zoet.data.CatalogueItem
import com.otium.zoet.data.EpisodeItem
import com.otium.zoet.ui.DetailUiState
import com.otium.zoet.ui.components.EpisodeRow
import com.otium.zoet.ui.theme.ZoetSurface

@Composable
fun DetailScreen(
    state: DetailUiState,
    isFavourite: Boolean,
    lastWatchedEpisode: Int = 0,
    episodeProgress: Map<String, Float> = emptyMap(),
    onBack: () -> Unit,
    onRetry: () -> Unit = {},
    onToggleFavourite: (CatalogueItem) -> Unit,
    onPlayMovie: (CatalogueItem) -> Unit,
    onPlayEpisode: (CatalogueItem, EpisodeItem) -> Unit,
    onSelectSimilar: (CatalogueItem) -> Unit = {}
) {
    val item = state.item ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var downloadNotice by remember { mutableStateOf<String?>(null) }
    var pendingDownload by remember { mutableStateOf<Pair<EpisodeItem, EpisodeMedia>?>(null) }
    var downloadedIds by remember {
        mutableStateOf(OfflineDownloads.listDownloads(context).map { it.request.id }.toSet())
    }
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = androidx.compose.ui.graphics.Color.White
                )
            }
            IconButton(onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleFavourite(item)
            }) {
                Icon(
                    imageVector = if (isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "المفضلة",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.error != null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = state.error, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onRetry) {
                            Text("إعادة المحاولة")
                        }
                    }
                }
            }
            else -> {
                val detail = state.detail
                val episodes = detail?.episodes.orEmpty()
                val seasons = episodes.map { it.season }.distinct().sorted()
                var selectedSeason by rememberSaveable(seasons) { mutableIntStateOf(seasons.firstOrNull() ?: 1) }
                var sortDescending by rememberSaveable { mutableStateOf(false) }
                val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + navBottom),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AsyncImage(
                                model = detail?.poster?.ifEmpty { item.poster } ?: item.poster,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(110.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ZoetSurface)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = detail?.title?.ifEmpty { item.title } ?: item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val metaParts = buildList {
                                    val y = detail?.year?.ifEmpty { item.year } ?: item.year
                                    if (y.isNotEmpty()) add(y)
                                    val r = detail?.rating.orEmpty()
                                    if (r.isNotEmpty() && r != "0") add("★ $r")
                                    val d = detail?.duration.orEmpty()
                                    val formattedDur = com.otium.zoet.ui.util.ZoetBidi.formatDuration(d)
                                    if (formattedDur.isNotEmpty()) add(formattedDur)
                                }
                                if (metaParts.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = metaParts.joinToString("  •  "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val genres = detail?.genres.orEmpty()
                                if (genres.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = genres.take(3).joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                if (episodes.isEmpty()) {
                                    Button(onClick = { onPlayMovie(item) }) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("تشغيل")
                                    }
                                } else {
                                    val resumeEp = episodes.firstOrNull { it.number == lastWatchedEpisode } ?: episodes.first()
                                    val btnLabel = if (lastWatchedEpisode > 0) "متابعة الحلقة $lastWatchedEpisode" else "بدء المشاهدة"
                                    Button(onClick = { onPlayEpisode(item, resumeEp) }) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(btnLabel)
                                    }
                                }
                            }
                        }
                    }

                    val desc = detail?.description?.trim().orEmpty()
                    if (desc.isNotEmpty()) {
                        item {
                            var expanded by remember { mutableStateOf(false) }
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Right
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (expanded) Int.MAX_VALUE else 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expanded = !expanded }
                            )
                        }
                    }

                    val actors = detail?.actors.orEmpty()
                    if (actors.isNotEmpty()) {
                        item {
                            Text(
                                text = "طاقم العمل: ${actors.joinToString("، ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (seasons.size > 1) {
                        item {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(seasons) { s ->
                                    FilterChip(
                                        selected = selectedSeason == s,
                                        onClick = { selectedSeason = s },
                                        label = { Text("الموسم $s") },
                                        shape = RoundedCornerShape(18.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = ZoetSurface,
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }

                    val baseEpisodes = if (seasons.size > 1) {
                        episodes.filter { it.season == selectedSeason }
                    } else {
                        episodes
                    }
                    val visibleEpisodes = if (sortDescending) baseEpisodes.reversed() else baseEpisodes

                    if (visibleEpisodes.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الحلقات (${visibleEpisodes.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                IconButton(onClick = { sortDescending = !sortDescending }) {
                                    Icon(
                                        Icons.Default.SwapVert,
                                        contentDescription = "عكس الترتيب",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        downloadNotice?.let { msg ->
                            item {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                        }
                        items(visibleEpisodes, key = { it.url }) { ep ->
                            val epId = OfflineDownloads.downloadIdFor(ep.url)
                            val isDownloaded = epId in downloadedIds
                            EpisodeRow(
                                episode = ep,
                                progress = episodeProgress[ep.url] ?: 0f,
                                isCurrent = ep.number == lastWatchedEpisode,
                                isDownloaded = isDownloaded,
                                onDownloadClick = {
                                    if (isDownloaded) {
                                        OfflineDownloads.removeDownload(context, ep.url)
                                        downloadedIds = downloadedIds - epId
                                        downloadNotice = "تم حذف تنزيل الحلقة ${ep.number}"
                                    } else {
                                        scope.launch {
                                            if (!OfflineDownloads.hasEnoughStorage(context)) {
                                                downloadNotice = "المساحة الفارغة أقل من 500MB"
                                                return@launch
                                            }
                                            downloadNotice = "جاري تجهيز رابط الحلقة ${ep.number}..."
                                            ZoetRepository().fetchEpisodeMedia(ep.url)
                                                .onSuccess { media ->
                                                    if (media.streams.isEmpty()) {
                                                        downloadNotice = "لا يوجد مصدر متاح للتنزيل"
                                                    } else {
                                                        val sortedStreams = media.streams.sortedByDescending {
                                                            if (it.kind.equals("mp4", ignoreCase = true) ||
                                                                it.url.substringBefore('?').endsWith(".mp4", ignoreCase = true)
                                                            ) 1 else 0
                                                        }
                                                        pendingDownload = ep to media.copy(streams = sortedStreams)
                                                        downloadNotice = null
                                                    }
                                                }
                                                .onFailure {
                                                    downloadNotice = "تعذر الاتصال لجلب رابط التنزيل"
                                                }
                                        }
                                    }
                                },
                                onClick = { onPlayEpisode(item, ep) }
                            )
                        }
                    }

                    if (state.similar.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "أعمال مشابهة",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        item {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(state.similar, key = { it.url }) { sim ->
                                    Column(
                                        modifier = Modifier
                                            .width(116.dp)
                                            .clickable { onSelectSimilar(sim) }
                                    ) {
                                        AsyncImage(
                                            model = sim.poster,
                                            contentDescription = sim.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(2f / 3f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(ZoetSurface)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = sim.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDownload?.let { (ep, media) ->
        QualitySelectionSheet(
            streams = media.streams,
            selectedIndex = 0,
            onSelect = { _, source ->
                pendingDownload = null
                val epId = OfflineDownloads.downloadIdFor(ep.url)
                scope.launch {
                    val firstSub = media.subtitles.firstOrNull()
                    val localSubPath = if (firstSub != null) {
                        OfflineDownloads.downloadSubtitleFile(context, epId, firstSub.url)
                    } else ""
                    val meta = DownloadMeta(
                        id = epId,
                        seriesTitle = item.title,
                        episodeNumber = ep.number,
                        episodeTitle = ep.title,
                        episodeUrl = ep.url,
                        itemUrl = item.url,
                        poster = item.poster,
                        kind = item.kind,
                        quality = source.label,
                        streamUrl = source.url,
                        subtitleLocalPath = localSubPath,
                        subtitleLang = firstSub?.lang ?: "ar",
                        subtitleLabel = firstSub?.label ?: "العربية"
                    )
                    val ok = OfflineDownloads.startDownload(context, ep.url, source.url, meta)
                    if (ok) {
                        downloadedIds = downloadedIds + epId
                        downloadNotice = "بدأ تنزيل الحلقة ${ep.number} (${source.label})"
                    } else {
                        downloadNotice = "تعذر بدء تنزيل الحلقة ${ep.number}"
                    }
                }
            },
            onDismiss = { pendingDownload = null }
        )
    }
}
