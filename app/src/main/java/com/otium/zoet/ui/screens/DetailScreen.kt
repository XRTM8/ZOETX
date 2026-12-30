package com.otium.zoet.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import coil.compose.AsyncImage
import com.otium.zoet.data.CatalogueItem
import com.otium.zoet.data.DownloadMeta
import com.otium.zoet.data.EpisodeItem
import com.otium.zoet.data.EpisodeMedia
import com.otium.zoet.data.OfflineDownloads
import com.otium.zoet.data.ZoetRepository
import com.otium.zoet.ui.DetailUiState
import com.otium.zoet.ui.components.CapsuleOption
import com.otium.zoet.ui.components.EpisodeRow
import com.otium.zoet.ui.components.ZoetAnimatedPill
import com.otium.zoet.ui.components.ZoetBadgePill
import com.otium.zoet.ui.components.ZoetCapsuleStyle
import com.otium.zoet.ui.components.ZoetDetailSkeleton
import com.otium.zoet.ui.components.ZoetSlidingPillRow
import com.otium.zoet.ui.components.ZoetStatusState
import com.otium.zoet.ui.player.QualitySelectionSheet
import com.otium.zoet.ui.theme.ZoetBackground
import com.otium.zoet.ui.theme.ZoetBorder
import com.otium.zoet.ui.theme.ZoetBorderStrong
import com.otium.zoet.ui.theme.ZoetOnPrimary
import com.otium.zoet.ui.theme.ZoetPrimary
import com.otium.zoet.ui.theme.ZoetRatingStar
import com.otium.zoet.ui.theme.ZoetSurface
import com.otium.zoet.ui.theme.ZoetSurfaceElevated
import com.otium.zoet.ui.theme.ZoetSurfaceVariant
import com.otium.zoet.ui.theme.ZoetTextSecondary
import com.otium.zoet.ui.util.ZoetBidi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@androidx.annotation.OptIn(UnstableApi::class)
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
    var downloadStateMap by remember { mutableStateOf<Map<String, Pair<Int, Float>>>(emptyMap()) }
    var favPop by remember { mutableStateOf(false) }

    val favScale by animateFloatAsState(
        targetValue = if (favPop) 1.24f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "fav_pop"
    )

    LaunchedEffect(favPop) {
        if (favPop) {
            delay(180)
            favPop = false
        }
    }

    LaunchedEffect(downloadNotice) {
        if (downloadNotice != null) {
            delay(2800)
            downloadNotice = null
        }
    }

    // Load download states on IO and poll lightly only while downloads are active.
    LaunchedEffect(item.url) {
        while (true) {
            val map = withContext(Dispatchers.IO) {
                OfflineDownloads.listDownloads(context).associate { dl ->
                    dl.request.id to (dl.state to (dl.percentDownloaded / 100f).coerceIn(0f, 1f))
                }
            }
            downloadStateMap = map
            val hasActive = map.values.any { (st, _) ->
                st == Download.STATE_DOWNLOADING || st == Download.STATE_QUEUED
            }
            if (!hasActive) break
            delay(1500)
        }
    }

    BackHandler(onBack = onBack)

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val backdropUrl = state.detail?.poster?.ifEmpty { item.poster } ?: item.poster

    Box(modifier = Modifier.fillMaxSize().background(ZoetBackground)) {
        // Ambient cinema poster wash (zero RenderEffect blur cost)
        if (backdropUrl.isNotBlank()) {
            AsyncImage(
                model = backdropUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .align(Alignment.TopCenter)
                    .graphicsLayer { alpha = 0.30f }
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.35f),
                                Color.Black.copy(alpha = 0.72f),
                                ZoetBackground
                            )
                        )
                    )
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Translucent floating header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = Color.White
                        )
                    }
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            favPop = true
                            onToggleFavourite(item)
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "المفضلة",
                            tint = ZoetPrimary,
                            modifier = Modifier.graphicsLayer {
                                scaleX = favScale
                                scaleY = favScale
                            }
                        )
                    }
                }
            }

            when {
                state.isLoading -> {
                    ZoetDetailSkeleton()
                }
                state.error != null -> {
                    ZoetStatusState(
                        icon = Icons.Default.CloudOff,
                        title = "تعذر تحميل التفاصيل",
                        subtitle = state.error,
                        actionLabel = "إعادة المحاولة",
                        onAction = onRetry
                    )
                }
                else -> {
                    val detail = state.detail
                    val episodes = detail?.episodes.orEmpty()
                    val seasons = remember(episodes) { episodes.map { it.season }.distinct().sorted() }
                    var selectedSeason by rememberSaveable(seasons) {
                        mutableIntStateOf(
                            episodes.firstOrNull { it.number == lastWatchedEpisode }?.season
                                ?: seasons.firstOrNull()
                                ?: 1
                        )
                    }
                    var sortDescending by rememberSaveable { mutableStateOf(false) }

                    val displayTitle = detail?.title?.ifEmpty { item.title } ?: item.title
                    val isArabicTitle = remember(displayTitle) { ZoetBidi.containsArabic(displayTitle) }
                    val realBadges = remember(item.edition, detail?.streams) {
                        buildList {
                            when (item.edition.trim().lowercase()) {
                                "dubbed", "دبلجة", "مدبلج" -> add("مدبلج")
                                "subbed", "مترجم" -> add("مترجم")
                            }
                            val topStream = detail?.streams?.firstOrNull()?.label.orEmpty()
                            ZoetBidi.extractQualityBadge(topStream)?.let { if (it !in this) add(it) }
                        }.distinct().take(3)
                    }

                    val baseEpisodes = remember(episodes, seasons, selectedSeason) {
                        if (seasons.size > 1) episodes.filter { it.season == selectedSeason } else episodes
                    }
                    val visibleEpisodes = remember(baseEpisodes, sortDescending) {
                        if (sortDescending) baseEpisodes.reversed() else baseEpisodes
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = 28.dp + navBottom
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Hero section
                        item(key = "hero") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                AsyncImage(
                                    model = backdropUrl,
                                    contentDescription = displayTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(122.dp)
                                        .aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ZoetSurfaceElevated)
                                        .border(1.dp, ZoetBorderStrong, RoundedCornerShape(14.dp))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = displayTitle,
                                        color = ZoetPrimary,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            textDirection = if (isArabicTitle) TextDirection.Rtl else TextDirection.Ltr
                                        ),
                                        textAlign = if (isArabicTitle) TextAlign.Right else TextAlign.Left,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    // Compact metadata pills row
                                    val year = detail?.year?.ifEmpty { item.year } ?: item.year
                                    val rating = detail?.rating?.ifEmpty { item.rating }.orEmpty()
                                    val duration = ZoetBidi.formatDuration(detail?.duration.orEmpty())
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (year.isNotEmpty()) {
                                            ZoetBadgePill(
                                                text = year,
                                                containerColor = ZoetSurfaceVariant,
                                                borderColor = ZoetBorder
                                            )
                                        }
                                        if (rating.isNotEmpty() && rating != "0" && rating != "0.0") {
                                            Surface(
                                                color = ZoetSurfaceVariant,
                                                shape = RoundedCornerShape(7.dp),
                                                border = BorderStroke(0.75.dp, ZoetBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Star,
                                                        contentDescription = null,
                                                        tint = ZoetRatingStar,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = rating,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                        if (duration.isNotEmpty()) {
                                            ZoetBadgePill(
                                                text = duration,
                                                containerColor = ZoetSurfaceVariant,
                                                borderColor = ZoetBorder
                                            )
                                        }
                                    }

                                    if (realBadges.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            realBadges.forEach { badge ->
                                                ZoetBadgePill(
                                                    text = badge,
                                                    containerColor = Color.White.copy(alpha = 0.12f),
                                                    contentColor = Color.White,
                                                    borderColor = Color.White.copy(alpha = 0.22f)
                                                )
                                            }
                                        }
                                    }

                                    val genres = detail?.genres.orEmpty()
                                    if (genres.isNotEmpty()) {
                                        Text(
                                            text = genres.take(3).joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                textDirection = TextDirection.Rtl
                                            ),
                                            color = ZoetTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    if (episodes.isEmpty()) {
                                        Button(
                                            onClick = { onPlayMovie(item) },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ZoetPrimary,
                                                contentColor = ZoetOnPrimary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                                            modifier = Modifier.height(44.dp)
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("تشغيل", style = MaterialTheme.typography.labelLarge)
                                        }
                                    } else {
                                        val resumeEp = episodes.firstOrNull { it.number == lastWatchedEpisode } ?: episodes.first()
                                        val btnLabel = if (lastWatchedEpisode > 0) "متابعة ح $lastWatchedEpisode" else "بدء المشاهدة"
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Button(
                                                onClick = { onPlayEpisode(item, resumeEp) },
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = ZoetPrimary,
                                                    contentColor = ZoetOnPrimary
                                                ),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .height(44.dp)
                                                    .weight(1f, fill = false)
                                            ) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(19.dp))
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = btnLabel,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            state.counterpart?.let { cp ->
                                                val cpIsDubbed = cp.edition.equals("dubbed", ignoreCase = true) ||
                                                    cp.audioLang.equals("ar", ignoreCase = true) ||
                                                    cp.title.contains("مدبلج") || cp.title.contains("دبلجة")
                                                Surface(
                                                    color = Color(0xFF141414),
                                                    shape = CircleShape,
                                                    border = BorderStroke(1.dp, Color(0xFFF2F2F0).copy(alpha = 0.36f)),
                                                    modifier = Modifier
                                                        .height(44.dp)
                                                        .clip(CircleShape)
                                                        .clickable { onSelectSimilar(cp) }
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(horizontal = 14.dp)
                                                    ) {
                                                        Text(
                                                            text = if (cpIsDubbed) "مدبلج" else "مترجم",
                                                            style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Rtl),
                                                            color = Color(0xFFC4C4C0),
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Expandable description
                        val desc = detail?.description?.trim().orEmpty()
                        if (desc.isNotEmpty()) {
                            item(key = "synopsis") {
                                var expanded by remember { mutableStateOf(false) }
                                var hasOverflow by remember { mutableStateOf(false) }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            textDirection = TextDirection.Rtl,
                                            textAlign = TextAlign.Right
                                        ),
                                        color = ZoetTextSecondary,
                                        maxLines = if (expanded) Int.MAX_VALUE else 3,
                                        overflow = TextOverflow.Ellipsis,
                                        onTextLayout = { result ->
                                            if (!expanded) hasOverflow = result.hasVisualOverflow
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                                            .clickable { expanded = !expanded }
                                    )
                                    if (hasOverflow || expanded) {
                                        Text(
                                            text = if (expanded) "عرض أقل" else "المزيد",
                                            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Rtl),
                                            color = androidx.compose.ui.graphics.Color(0xFFF2F2F0),
                                            modifier = Modifier
                                                .align(Alignment.End)
                                                .clickable { expanded = !expanded }
                                                .padding(vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Cast pills
                        val actors = detail?.actors.orEmpty()
                        if (actors.isNotEmpty()) {
                            item(key = "cast") {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(actors.take(12), key = { it }) { actor ->
                                        Surface(
                                            color = ZoetSurface,
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, ZoetBorder)
                                        ) {
                                            Text(
                                                text = actor,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    textDirection = TextDirection.Rtl
                                                ),
                                                color = ZoetTextSecondary,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Season sliding capsule switcher
                        if (seasons.size > 1) {
                            item(key = "seasons") {
                                val seasonOptions = remember(seasons) {
                                    seasons.map { CapsuleOption(it, "الموسم $it") }
                                }
                                ZoetSlidingPillRow(
                                    options = seasonOptions,
                                    selected = selectedSeason,
                                    onSelect = { selectedSeason = it },
                                    style = ZoetCapsuleStyle.PRIMARY,
                                    contentPadding = PaddingValues(0.dp),
                                    pillHeight = 36.dp
                                )
                            }
                        }

                        if (visibleEpisodes.isNotEmpty()) {
                            item(key = "episodes_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "الحلقات (${visibleEpisodes.size})",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    ZoetAnimatedPill(
                                        label = if (sortDescending) "الأحدث أولاً" else "الأقدم أولاً",
                                        icon = Icons.Default.SwapVert,
                                        selected = sortDescending,
                                        height = 34.dp,
                                        onClick = { sortDescending = !sortDescending }
                                    )
                                }
                            }
                            items(visibleEpisodes, key = { it.url }, contentType = { "episode" }) { ep ->
                                val epId = OfflineDownloads.downloadIdFor(ep.url)
                                val dlInfo = downloadStateMap[epId]
                                val isDownloaded = dlInfo?.first == Download.STATE_COMPLETED
                                val dlProgress = if (dlInfo?.first == Download.STATE_DOWNLOADING || dlInfo?.first == Download.STATE_QUEUED) {
                                    dlInfo.second
                                } else null

                                EpisodeRow(
                                    episode = ep,
                                    progress = episodeProgress[ep.url] ?: 0f,
                                    isCurrent = ep.number == lastWatchedEpisode,
                                    isDownloaded = isDownloaded,
                                    downloadProgress = dlProgress,
                                    onDownloadClick = {
                                        if (isDownloaded || dlProgress != null) {
                                            OfflineDownloads.removeDownload(context, ep.url)
                                            downloadStateMap = downloadStateMap - epId
                                            downloadNotice = "تم حذف تنزيل الحلقة ${ep.number}"
                                        } else {
                                            scope.launch {
                                                val enough = withContext(Dispatchers.IO) {
                                                    OfflineDownloads.hasEnoughStorage(context)
                                                }
                                                if (!enough) {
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
                            item(key = "similar_divider") {
                                HorizontalDivider(
                                    color = ZoetBorder,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            item(key = "similar_header") {
                                Text(
                                    text = "أعمال مشابهة",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        textDirection = TextDirection.Rtl
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            item(key = "similar_row") {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(state.similar, key = { it.url }) { sim ->
                                        val simArabic = remember(sim.title) { ZoetBidi.containsArabic(sim.title) }
                                        Column(
                                            modifier = Modifier
                                                .width(120.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onSelectSimilar(sim) }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(2f / 3f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(ZoetSurfaceElevated)
                                                    .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                            ) {
                                                AsyncImage(
                                                    model = sim.poster,
                                                    contentDescription = sim.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                if (sim.rating.isNotBlank() && sim.rating != "0") {
                                                    ZoetBadgePill(
                                                        text = "★ ${sim.rating}",
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .padding(6.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = sim.title,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    textDirection = if (simArabic) TextDirection.Rtl else TextDirection.Ltr
                                                ),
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

        // Animated floating download notice pill
        AnimatedVisibility(
            visible = downloadNotice != null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp + navBottom, start = 20.dp, end = 20.dp)
        ) {
            downloadNotice?.let { msg ->
                Surface(
                    color = ZoetSurfaceElevated,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, ZoetBorderStrong),
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Rtl),
                        color = ZoetPrimary,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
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
                        downloadStateMap = downloadStateMap + (epId to (Download.STATE_QUEUED to 0f))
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
