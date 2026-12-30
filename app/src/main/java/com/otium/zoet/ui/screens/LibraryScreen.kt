package com.otium.zoet.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import coil.compose.AsyncImage
import com.otium.zoet.data.AppUpdateInfo
import com.otium.zoet.data.CatalogueItem
import com.otium.zoet.data.DownloadMeta
import com.otium.zoet.data.HistoryEntry
import com.otium.zoet.data.OfflineDownloads
import com.otium.zoet.ui.components.CapsuleOption
import com.otium.zoet.ui.components.PosterCard
import com.otium.zoet.ui.components.QuickActionSheet
import com.otium.zoet.ui.components.SettingsSheet
import com.otium.zoet.ui.components.ZoetAnimatedPill
import com.otium.zoet.ui.components.ZoetBadgePill
import com.otium.zoet.ui.components.ZoetCapsuleStyle
import com.otium.zoet.ui.components.ZoetSegmentedCapsule
import com.otium.zoet.ui.components.ZoetStatusState
import com.otium.zoet.ui.theme.ZoetBorder
import com.otium.zoet.ui.theme.ZoetBorderStrong
import com.otium.zoet.ui.theme.ZoetError
import com.otium.zoet.ui.theme.ZoetPrimary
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
fun LibraryScreen(
    favourites: List<CatalogueItem>,
    history: List<HistoryEntry>,
    availableUpdate: AppUpdateInfo?,
    preferredQuality: String?,
    onUpdateFound: (AppUpdateInfo?) -> Unit,
    onSelectQuality: (String?) -> Unit = {},
    onResetQuality: () -> Unit,
    onClearHistory: () -> Unit = {},
    onExportBackup: suspend () -> String = { "" },
    onImportBackup: suspend (String) -> Boolean = { false },
    onToggleFavourite: (CatalogueItem) -> Unit = {},
    onRemoveHistory: (String) -> Unit = {},
    onExploreHome: () -> Unit = {},
    onPlayDownloaded: (DownloadMeta) -> Unit = {},
    onItemClick: (CatalogueItem) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var kindFilter by rememberSaveable { mutableStateOf("all") }
    var showSettings by remember { mutableStateOf(false) }
    var quickActionItem by remember { mutableStateOf<Pair<CatalogueItem, Boolean>?>(null) }

    var downloads by remember { mutableStateOf<List<Download>>(emptyList()) }
    var metaMap by remember { mutableStateOf<Map<String, DownloadMeta>>(emptyMap()) }
    var usedBytes by remember { mutableLongStateOf(0L) }
    var downloadsLoaded by remember { mutableStateOf(false) }
    var downloadsRefreshNonce by remember { mutableIntStateOf(0) }
    var showClearDownloadsConfirm by remember { mutableStateOf(false) }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPadding = 116.dp + navBottom

    val tabOptions = remember {
        listOf(
            CapsuleOption(0, "المفضلة"),
            CapsuleOption(1, "السجل"),
            CapsuleOption(2, "التنزيلات")
        )
    }

    val filterOptions = remember {
        listOf(
            CapsuleOption("all", "الكل"),
            CapsuleOption("series", "مسلسلات"),
            CapsuleOption("movies", "أفلام")
        )
    }

    // Load disk downloads/bytes off the main thread and poll only while active downloads exist.
    LaunchedEffect(selectedTab, downloadsRefreshNonce) {
        if (selectedTab != 2) return@LaunchedEffect
        while (true) {
            val (dlList, meta, bytes) = withContext(Dispatchers.IO) {
                Triple(
                    OfflineDownloads.listDownloads(context),
                    OfflineDownloads.loadAllMeta(context),
                    OfflineDownloads.usedBytes(context)
                )
            }
            downloads = dlList
            metaMap = meta
            usedBytes = bytes
            downloadsLoaded = true
            val hasActive = dlList.any {
                it.state == Download.STATE_DOWNLOADING || it.state == Download.STATE_QUEUED
            }
            if (!hasActive) break
            delay(1500)
        }
    }

    if (showClearDownloadsConfirm) {
        AlertDialog(
            onDismissRequest = { showClearDownloadsConfirm = false },
            containerColor = ZoetSurfaceElevated,
            title = {
                Text(
                    "حذف جميع التنزيلات؟",
                    style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Rtl)
                )
            },
            text = {
                Text(
                    "سيتم حذف ${downloads.size} عنصر وتحرير ${ZoetBidi.formatBytes(usedBytes)} من المساحة.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        textDirection = TextDirection.Rtl,
                        fontFeatureSettings = "tnum"
                    ),
                    color = ZoetTextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val toRemove = downloads.map { it.request.id }
                        showClearDownloadsConfirm = false
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                toRemove.forEach { OfflineDownloads.removeDownloadById(context, it) }
                            }
                            downloads = emptyList()
                            metaMap = emptyMap()
                            usedBytes = 0L
                        }
                    }
                ) { Text("حذف الكل", color = ZoetError) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDownloadsConfirm = false }) {
                    Text("إلغاء", color = ZoetPrimary)
                }
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp
        val minCardSize = if (isWide) 168.dp else 148.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar with Settings button on the left + signature sliding 3-tab capsule
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = ZoetSurface,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, ZoetBorder)
                ) {
                    IconButton(
                        onClick = { showSettings = true },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(modifier = Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "الإعدادات",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                            if (availableUpdate != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0E0E0E))
                                        .padding(1.5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF5FA69B))
                                )
                            }
                        }
                    }
                }

                ZoetSegmentedCapsule(
                    options = tabOptions,
                    selected = selectedTab,
                    onSelect = { selectedTab = it },
                    style = ZoetCapsuleStyle.PRIMARY,
                    height = 40.dp,
                    horizontalPadding = 6.dp,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 360.dp)
                )
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "library_tab",
                modifier = Modifier.fillMaxSize()
            ) { tab ->
                if (tab == 2) {
                    if (downloads.isEmpty() && downloadsLoaded) {
                        ZoetStatusState(
                            icon = Icons.Default.Download,
                            title = "لا توجد حلقات محمّلة بعد",
                            subtitle = "يمكنك تنزيل الحلقات من صفحة التفاصيل للمشاهدة بدون إنترنت",
                            actionLabel = "استكشف الرئيسية",
                            onAction = onExploreHome,
                            modifier = Modifier.padding(bottom = 96.dp)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = listBottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (downloads.isNotEmpty()) {
                                item(key = "storage_header") {
                                    Surface(
                                        color = ZoetSurface,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, ZoetBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "المساحة المستخدمة",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        textDirection = TextDirection.Rtl
                                                    ),
                                                    color = ZoetTextSecondary
                                                )
                                                Text(
                                                    text = "${ZoetBidi.formatBytes(usedBytes)} • ${downloads.size} عنصر",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White
                                                )
                                            }
                                            ZoetAnimatedPill(
                                                label = "حذف الكل",
                                                icon = Icons.Default.DeleteOutline,
                                                destructive = true,
                                                height = 34.dp,
                                                onClick = { showClearDownloadsConfirm = true }
                                            )
                                        }
                                    }
                                }
                            }
                            lazyItems(downloads, key = { it.request.id }) { dl ->
                                val meta = metaMap[dl.request.id]
                                val displayTitle = if (meta != null) {
                                    val epLabel = meta.episodeTitle.ifBlank {
                                        if (meta.episodeNumber > 0) "الحلقة ${meta.episodeNumber}" else ""
                                    }
                                    if (epLabel.isNotBlank()) "${meta.seriesTitle} — $epLabel" else meta.seriesTitle
                                } else {
                                    "عنصر #${dl.request.id.take(8)}"
                                }
                                val pct = dl.percentDownloaded.coerceAtLeast(0f).toInt().coerceIn(0, 100)
                                val stateLabel = when (dl.state) {
                                    Download.STATE_COMPLETED -> "مكتمل"
                                    Download.STATE_DOWNLOADING -> "جاري التنزيل $pct%"
                                    Download.STATE_QUEUED -> "في الانتظار"
                                    Download.STATE_FAILED -> "فشل التنزيل"
                                    else -> "متوقف"
                                }
                                val isArabicTitle = remember(displayTitle) { ZoetBidi.containsArabic(displayTitle) }
                                val playableMeta = meta?.takeIf { dl.state == Download.STATE_COMPLETED }
                                val canRetry = meta != null && dl.state == Download.STATE_FAILED
                                val posterUrl = meta?.poster.orEmpty()

                                Surface(
                                    color = ZoetSurfaceElevated,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, ZoetBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .then(
                                            if (playableMeta != null) {
                                                Modifier.clickable { onPlayDownloaded(playableMeta) }
                                            } else Modifier
                                        )
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 44.dp, height = 60.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(ZoetSurfaceVariant),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (posterUrl.isNotBlank()) {
                                                    AsyncImage(
                                                        model = posterUrl,
                                                        contentDescription = displayTitle,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(
                                                        Icons.Default.Download,
                                                        contentDescription = null,
                                                        tint = ZoetTextSecondary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                if (playableMeta != null) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(Color.Black.copy(alpha = 0.35f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            Icons.Default.PlayArrow,
                                                            contentDescription = "تشغيل",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = displayTitle,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        textDirection = if (isArabicTitle) TextDirection.Rtl else TextDirection.Ltr
                                                    ),
                                                    fontWeight = FontWeight.Medium,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    ZoetBadgePill(
                                                        text = stateLabel,
                                                        containerColor = when (dl.state) {
                                                            Download.STATE_FAILED -> Color(0xFF2E1414)
                                                            Download.STATE_COMPLETED -> Color.White.copy(alpha = 0.14f)
                                                            else -> ZoetSurfaceVariant
                                                        },
                                                        contentColor = if (dl.state == Download.STATE_FAILED) ZoetError else Color.White,
                                                        borderColor = null
                                                    )
                                                    if (meta != null && meta.quality.isNotBlank()) {
                                                        ZoetBadgePill(
                                                            text = meta.quality,
                                                            containerColor = ZoetSurfaceVariant,
                                                            borderColor = ZoetBorder
                                                        )
                                                    }
                                                    if (meta != null && meta.subtitleLocalPath.isNotBlank()) {
                                                        ZoetBadgePill(
                                                            text = "ترجمة",
                                                            containerColor = ZoetSurfaceVariant,
                                                            borderColor = ZoetBorder
                                                        )
                                                    }
                                                }
                                            }
                                            if (canRetry) {
                                                IconButton(
                                                    onClick = {
                                                        if (OfflineDownloads.retryDownload(context, dl.request.id)) {
                                                            downloadsRefreshNonce += 1
                                                        }
                                                    },
                                                    modifier = Modifier.size(44.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Refresh,
                                                        contentDescription = "إعادة المحاولة",
                                                        tint = ZoetPrimary
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    val id = dl.request.id
                                                    downloads = downloads.filterNot { it.request.id == id }
                                                    scope.launch {
                                                        val (newMeta, newBytes) = withContext(Dispatchers.IO) {
                                                            OfflineDownloads.removeDownloadById(context, id)
                                                            OfflineDownloads.loadAllMeta(context) to OfflineDownloads.usedBytes(context)
                                                        }
                                                        metaMap = newMeta
                                                        usedBytes = newBytes
                                                    }
                                                },
                                                modifier = Modifier.size(44.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "حذف التنزيل",
                                                    tint = ZoetTextSecondary
                                                )
                                            }
                                        }
                                        if (dl.state == Download.STATE_DOWNLOADING || dl.state == Download.STATE_QUEUED) {
                                            val frac = (dl.percentDownloaded / 100f).coerceIn(0f, 1f)
                                            if (dl.percentDownloaded >= 0f) {
                                                LinearProgressIndicator(
                                                    progress = { frac },
                                                    color = ZoetPrimary,
                                                    trackColor = ZoetSurfaceVariant,
                                                    strokeCap = StrokeCap.Round,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(2.5.dp)
                                                )
                                            } else {
                                                LinearProgressIndicator(
                                                    color = ZoetPrimary,
                                                    trackColor = ZoetSurfaceVariant,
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
                } else {
                    val rawItems = remember(tab, favourites, history) {
                        if (tab == 0) {
                            favourites
                        } else {
                            history.map {
                                CatalogueItem(
                                    id = it.id,
                                    title = it.title,
                                    poster = it.poster,
                                    url = it.url,
                                    kind = it.kind
                                )
                            }
                        }
                    }
                    val hasBothKinds = remember(rawItems) {
                        val kinds = rawItems.map { it.kind }.toSet()
                        "series" in kinds && "movies" in kinds
                    }
                    val itemsToShow = remember(rawItems, kindFilter, hasBothKinds) {
                        if (!hasBothKinds || kindFilter == "all") rawItems
                        else rawItems.filter { it.kind == kindFilter }
                    }

                    if (rawItems.isEmpty()) {
                        ZoetStatusState(
                            icon = if (tab == 0) Icons.Default.Bookmarks else Icons.Default.History,
                            title = if (tab == 0) "لا توجد عناصر في المفضلة" else "سجل المشاهدة فارغ",
                            subtitle = if (tab == 0) "احفظ أفلامك ومسلسلاتك للوصول إليها بسرعة" else "ستظهر هنا آخر الأعمال التي شاهدتها",
                            actionLabel = "استكشف الرئيسية",
                            onAction = onExploreHome,
                            modifier = Modifier.padding(bottom = 96.dp)
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (hasBothKinds) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 2.dp)
                                ) {
                                    ZoetSegmentedCapsule(
                                        options = filterOptions,
                                        selected = kindFilter,
                                        onSelect = { kindFilter = it },
                                        style = ZoetCapsuleStyle.TONAL,
                                        height = 36.dp,
                                        modifier = Modifier.widthIn(max = 280.dp)
                                    )
                                }
                            }
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = minCardSize),
                                contentPadding = PaddingValues(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = 8.dp,
                                    bottom = listBottomPadding
                                ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(itemsToShow, key = { it.url }, contentType = { "poster" }) { item ->
                                    PosterCard(
                                        item = item,
                                        onClick = { onItemClick(item) },
                                        onLongClick = { quickActionItem = item to (tab == 1) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            availableUpdate = availableUpdate,
            preferredQuality = preferredQuality,
            hasHistory = history.isNotEmpty(),
            onUpdateFound = onUpdateFound,
            onSelectQuality = onSelectQuality,
            onResetQuality = onResetQuality,
            onClearHistory = onClearHistory,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            onDismiss = { showSettings = false }
        )
    }

    quickActionItem?.let { (item, fromHistory) ->
        QuickActionSheet(
            item = item,
            isFavourite = favourites.any { it.url == item.url || it.id == item.id },
            showRemoveHistory = fromHistory,
            onToggleFavourite = { onToggleFavourite(item) },
            onRemoveHistory = { onRemoveHistory(item.url) },
            onDismiss = { quickActionItem = null }
        )
    }
}
