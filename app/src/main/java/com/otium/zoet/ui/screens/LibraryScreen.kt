package com.otium.zoet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import com.otium.zoet.data.OfflineDownloads
import java.util.Locale
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.otium.zoet.data.AppUpdateInfo
import com.otium.zoet.data.CatalogueItem
import com.otium.zoet.data.DownloadMeta
import com.otium.zoet.data.HistoryEntry
import com.otium.zoet.ui.components.PosterCard
import com.otium.zoet.ui.components.QuickActionSheet
import com.otium.zoet.ui.components.SettingsSheet
import com.otium.zoet.ui.theme.ZoetBorder
import com.otium.zoet.ui.theme.ZoetSurface
import com.otium.zoet.ui.theme.ZoetSurfaceVariant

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
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var quickActionItem by remember { mutableStateOf<Pair<CatalogueItem, Boolean>?>(null) }
    var downloads by remember(selectedTab) { mutableStateOf(OfflineDownloads.listDownloads(context)) }
    var metaMap by remember(selectedTab) { mutableStateOf(OfflineDownloads.loadAllMeta(context)) }
    var usedBytes by remember(selectedTab) { mutableStateOf(OfflineDownloads.usedBytes(context)) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = ZoetSurface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, ZoetBorder)
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    LibrarySegmentTab("المفضلة", selectedTab == 0) { selectedTab = 0 }
                    LibrarySegmentTab("السجل", selectedTab == 1) { selectedTab = 1 }
                    LibrarySegmentTab("التنزيلات", selectedTab == 2) { selectedTab = 2 }
                }
            }

            IconButton(onClick = { showSettings = true }) {
                BadgedBox(
                    badge = {
                        if (availableUpdate != null) {
                            Badge(containerColor = MaterialTheme.colorScheme.primary)
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "الإعدادات",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        if (selectedTab == 2) {
            if (downloads.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "لا توجد حلقات محمّلة بعد",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val mb = String.format(Locale.US, "%.1f", usedBytes / (1024.0 * 1024.0))
                var showClearDownloadsConfirm by remember { mutableStateOf(false) }
                if (showClearDownloadsConfirm) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showClearDownloadsConfirm = false },
                        title = { Text("حذف جميع التنزيلات؟") },
                        text = { Text("سيتم حذف ${downloads.size} عنصر وتحرير $mb MB من المساحة.") },
                        confirmButton = {
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    downloads.forEach { OfflineDownloads.removeDownloadById(context, it.request.id) }
                                    downloads = emptyList()
                                    metaMap = OfflineDownloads.loadAllMeta(context)
                                    usedBytes = OfflineDownloads.usedBytes(context)
                                    showClearDownloadsConfirm = false
                                }
                            ) { Text("حذف الكل", color = Color(0xFFFF6B6B)) }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(
                                onClick = { showClearDownloadsConfirm = false }
                            ) { Text("إلغاء") }
                        }
                    )
                }
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 96.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "المساحة المستخدمة: $mb MB (${downloads.size} عنصر)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            androidx.compose.material3.TextButton(
                                onClick = { showClearDownloadsConfirm = true }
                            ) {
                                Text(
                                    text = "حذف الكل",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFF6B6B)
                                )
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
                        val stateLabel = buildString {
                            append(
                                when (dl.state) {
                                    Download.STATE_COMPLETED -> "مكتمل"
                                    Download.STATE_DOWNLOADING -> "جاري التنزيل ${dl.percentDownloaded.coerceAtLeast(0f).toInt()}%"
                                    Download.STATE_QUEUED -> "في قائمة الانتظار"
                                    Download.STATE_FAILED -> "فشل التنزيل"
                                    else -> "متوقف"
                                }
                            )
                            if (meta != null && meta.quality.isNotBlank()) {
                                append(" • ${meta.quality}")
                            }
                            if (meta != null && meta.subtitleLocalPath.isNotBlank()) {
                                append(" • ترجمة أوفلاين")
                            }
                        }
                        Surface(
                            color = ZoetSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ZoetBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (meta != null && dl.state == Download.STATE_COMPLETED) {
                                        Modifier.clickable { onPlayDownloaded(meta) }
                                    } else Modifier
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = stateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (dl.state == Download.STATE_DOWNLOADING) {
                                        val frac = (dl.percentDownloaded / 100f).coerceIn(0f, 1f)
                                        androidx.compose.material3.LinearProgressIndicator(
                                            progress = { frac },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 6.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = {
                                    OfflineDownloads.removeDownloadById(context, dl.request.id)
                                    downloads = downloads.filterNot { it.request.id == dl.request.id }
                                    metaMap = OfflineDownloads.loadAllMeta(context)
                                    usedBytes = OfflineDownloads.usedBytes(context)
                                }) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "حذف التنزيل",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
        val itemsToShow = if (selectedTab == 0) {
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

        if (itemsToShow.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 80.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (selectedTab == 0) Icons.Default.Bookmarks else Icons.Default.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (selectedTab == 0) "لا توجد عناصر في المفضلة" else "سجل المشاهدة فارغ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(onClick = onExploreHome, shape = RoundedCornerShape(20.dp)) {
                        Text("استكشف الرئيسية")
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 4.dp,
                    bottom = 96.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(itemsToShow, key = { it.url }) { item ->
                    PosterCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongClick = { quickActionItem = item to (selectedTab == 1) }
                    )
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

@Composable
private fun LibrarySegmentTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (selected) ZoetSurfaceVariant else Color.Transparent,
        shape = RoundedCornerShape(20.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}
