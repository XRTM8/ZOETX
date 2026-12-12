package com.otium.zoet.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.imageLoader
import com.krmzi.app.RustApi
import com.otium.zoet.BuildConfig
import com.otium.zoet.data.AppUpdateInfo
import com.otium.zoet.data.CatalogueItem
import com.otium.zoet.data.HistoryEntry
import com.otium.zoet.data.UpdateChecker
import com.otium.zoet.ui.components.PosterCard
import com.otium.zoet.ui.theme.ZoetSurface
import com.otium.zoet.ui.theme.ZoetSurfaceVariant
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    favourites: List<CatalogueItem>,
    history: List<HistoryEntry>,
    onClearHistory: () -> Unit = {},
    onItemClick: (CatalogueItem) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var foundUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("المفضلة") },
                    shape = RoundedCornerShape(20.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = ZoetSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("السجل") },
                    shape = RoundedCornerShape(20.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = ZoetSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
            IconButton(onClick = { showSettings = true }) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "الإعدادات",
                    tint = MaterialTheme.colorScheme.onBackground
                )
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
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (selectedTab == 0) "لا توجد عناصر في المفضلة" else "سجل المشاهدة فارغ",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(itemsToShow, key = { it.url }) { item ->
                    PosterCard(item = item, onClick = { onItemClick(item) })
                }
            }
        }
    }

    if (showSettings) {
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            containerColor = ZoetSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("الإعدادات", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "الإصدار الحالي: ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val pending = foundUpdate
                if (pending != null) {
                    Button(
                        onClick = {
                            isBusy = true
                            updateStatus = "جاري تحميل التحديث..."
                            scope.launch {
                                val ok = UpdateChecker.downloadAndInstall(context, pending.downloadUrl)
                                isBusy = false
                                if (!ok) updateStatus = "فشل تحميل التحديث"
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تثبيت التحديث (${pending.versionName})")
                    }
                } else {
                    Button(
                        onClick = {
                            isBusy = true
                            updateStatus = "جاري الفحص..."
                            scope.launch {
                                val info = UpdateChecker.checkForUpdate()
                                isBusy = false
                                foundUpdate = info
                                updateStatus = if (info == null) {
                                    "أنت تستخدم أحدث إصدار"
                                } else {
                                    "يتوفر إصدار جديد: ${info.versionName}"
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("التحقق من التحديثات")
                    }
                }

                updateStatus?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = {
                        runCatching { RustApi.clearMemoryCache() }
                        context.imageLoader.memoryCache?.clear()
                        updateStatus = "تم تنظيف الذاكرة المؤقتة"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("تنظيف الكاش")
                }

                if (history.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            onClearHistory()
                            updateStatus = "تم مسح سجل المشاهدة"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("مسح سجل المشاهدة")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
