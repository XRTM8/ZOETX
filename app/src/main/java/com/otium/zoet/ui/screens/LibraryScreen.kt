package com.otium.zoet.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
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
import com.otium.zoet.data.HistoryEntry
import com.otium.zoet.ui.components.PosterCard
import com.otium.zoet.ui.components.QuickActionSheet
import com.otium.zoet.ui.components.SettingsSheet
import com.otium.zoet.ui.theme.ZoetBorder
import com.otium.zoet.ui.theme.ZoetSurface
import com.otium.zoet.ui.theme.ZoetSurfaceVariant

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
    onItemClick: (CatalogueItem) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var quickActionItem by remember { mutableStateOf<Pair<CatalogueItem, Boolean>?>(null) }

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
