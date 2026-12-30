package com.otium.zoet.ui.components

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.imageLoader
import com.krmzi.app.RustApi
import com.otium.zoet.BuildConfig
import com.otium.zoet.data.AppUpdateInfo
import com.otium.zoet.data.CrashLog
import com.otium.zoet.data.NewEpisodeWorker
import com.otium.zoet.data.NotificationHelper
import com.otium.zoet.data.UpdateChecker
import com.otium.zoet.ui.theme.ZoetBorder
import com.otium.zoet.ui.theme.ZoetBorderStrong
import com.otium.zoet.ui.theme.ZoetError
import com.otium.zoet.ui.theme.ZoetOnPrimary
import com.otium.zoet.ui.theme.ZoetPrimary
import com.otium.zoet.ui.theme.ZoetSurface
import com.otium.zoet.ui.theme.ZoetSurfaceElevated
import com.otium.zoet.ui.theme.ZoetSurfaceVariant
import com.otium.zoet.ui.theme.ZoetTextSecondary
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    availableUpdate: AppUpdateInfo?,
    preferredQuality: String?,
    hasHistory: Boolean,
    onUpdateFound: (AppUpdateInfo?) -> Unit,
    onSelectQuality: (String?) -> Unit = {},
    onResetQuality: () -> Unit,
    onClearHistory: () -> Unit,
    onExportBackup: suspend () -> String = { "" },
    onImportBackup: suspend (String) -> Boolean = { false },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var lastCrash by remember { mutableStateOf(CrashLog.read(context)) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }

    val prefs = remember(context) {
        context.getSharedPreferences(NewEpisodeWorker.PREFS_NAME, Context.MODE_PRIVATE)
    }
    var notifEnabled by remember {
        mutableStateOf(
            prefs.getBoolean(NewEpisodeWorker.KEY_ENABLED, false) &&
                NotificationHelper.hasPermission(context)
        )
    }

    var isChecking by remember { mutableStateOf(false) }
    val downloadState by UpdateChecker.downloadState.collectAsState()
    val isDownloading = downloadState.isDownloading
    val downloadProgress = downloadState.progress
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notifEnabled = true
            prefs.edit().putBoolean(NewEpisodeWorker.KEY_ENABLED, true).apply()
            NotificationHelper.ensureChannels(context)
            NewEpisodeWorker.schedule(context)
            statusMessage = "تم تفعيل إشعارات الحلقات"
        } else {
            notifEnabled = false
            prefs.edit().putBoolean(NewEpisodeWorker.KEY_ENABLED, false).apply()
            statusMessage = "يرجى السماح بالإشعارات من إعدادات النظام"
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(NonCancellable) {
                    runCatching {
                        val data = onExportBackup()
                        val stream = context.contentResolver.openOutputStream(uri)
                            ?: error("تعذر فتح ملف التصدير")
                        stream.use { it.write(data.toByteArray(Charsets.UTF_8)) }
                    }.isSuccess
                }
                statusMessage = if (ok) "تم حفظ النسخة الاحتياطية" else "تعذر حفظ النسخة الاحتياطية"
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(NonCancellable) {
                    val raw = runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                    if (raw != null) onImportBackup(raw) else false
                }
                statusMessage = if (ok) "تمت استعادة المكتبة بنجاح" else "ملف النسخة الاحتياطية غير صالح"
            }
        }
    }

    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            containerColor = ZoetSurfaceElevated,
            title = {
                Text(
                    "مسح سجل المشاهدة؟",
                    style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Rtl)
                )
            },
            text = {
                Text(
                    "سيتم حذف جميع العناصر من سجل المشاهدة ومتابعة الحلقات.",
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Rtl),
                    color = ZoetTextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearHistoryConfirm = false
                        statusMessage = "تم مسح سجل المشاهدة"
                    }
                ) {
                    Text("مسح", color = ZoetError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirm = false }) {
                    Text("إلغاء", color = ZoetPrimary)
                }
            }
        )
    }

    val qualityOptions = remember {
        listOf(
            CapsuleOption<String?>(null, "تلقائي"),
            CapsuleOption<String?>("1080p", "1080p"),
            CapsuleOption<String?>("720p", "720p"),
            CapsuleOption<String?>("480p", "480p"),
            CapsuleOption<String?>("360p", "360p")
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ZoetSurfaceElevated,
        dragHandle = { BottomSheetDefaults.DragHandle(color = ZoetBorderStrong) },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = ZoetSurfaceVariant,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, ZoetBorder)
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = ZoetTextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    "الإعدادات",
                    style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Rtl),
                    color = ZoetPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            // Update card
            Surface(
                color = ZoetSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, if (availableUpdate != null) ZoetBorderStrong else ZoetBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = ZoetPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    "تحديثات التطبيق",
                                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "الإصدار الحالي: ${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        textDirection = TextDirection.Rtl,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = ZoetTextSecondary
                                )
                            }
                        }
                        if (availableUpdate != null && !isDownloading) {
                            Surface(
                                color = ZoetPrimary,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "v${availableUpdate.versionName}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = ZoetOnPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        } else if (availableUpdate == null) {
                            Surface(
                                color = ZoetSurfaceVariant,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, ZoetBorderStrong),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(enabled = !isChecking) {
                                        isChecking = true
                                        statusMessage = null
                                        scope.launch {
                                            val result = UpdateChecker.checkForUpdateResult()
                                            isChecking = false
                                            result
                                                .onSuccess { info ->
                                                    onUpdateFound(info)
                                                    if (info == null) statusMessage = "أنت تستخدم أحدث إصدار"
                                                }
                                                .onFailure { err ->
                                                    statusMessage = "تعذر الفحص: ${err.message ?: "تحقق من الإنترنت"}"
                                                }
                                        }
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    if (isChecking) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = ZoetPrimary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("فحص...", style = MaterialTheme.typography.labelMedium, color = ZoetPrimary)
                                    } else {
                                        Text("فحص", style = MaterialTheme.typography.labelMedium, color = ZoetPrimary)
                                    }
                                }
                            }
                        }
                    }

                    if (availableUpdate == null && statusMessage == "أنت تستخدم أحدث إصدار") {
                        Text(
                            text = "أنت تستخدم أحدث إصدار",
                            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Rtl),
                            color = androidx.compose.ui.graphics.Color(0xFFF2F2F0)
                        )
                    }

                    if (availableUpdate != null) {
                        if (availableUpdate.releaseNotes.isNotEmpty()) {
                            Text(
                                text = availableUpdate.releaseNotes,
                                style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Rtl),
                                color = ZoetTextSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isDownloading) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val label = if (downloadProgress >= 0f) {
                                        "جاري التحميل ${(downloadProgress * 100).toInt()}%"
                                    } else "جاري بدء التحميل..."
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = ZoetPrimary
                                    )
                                    TextButton(
                                        onClick = { UpdateChecker.cancelDownload() },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text("إلغاء", color = ZoetTextSecondary, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                if (downloadProgress >= 0f) {
                                    LinearProgressIndicator(
                                        progress = { downloadProgress.coerceIn(0f, 1f) },
                                        color = ZoetPrimary,
                                        trackColor = ZoetSurfaceVariant,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        color = ZoetPrimary,
                                        trackColor = ZoetSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        } else {
                            val sizeLabel = if (availableUpdate.sizeBytes > 0L) {
                                val mb = availableUpdate.sizeBytes / (1024.0 * 1024.0)
                                " (${String.format(Locale.US, "%.1f", mb)} MB)"
                            } else ""
                            Button(
                                onClick = {
                                    statusMessage = null
                                    UpdateChecker.startDownload(
                                        context = context,
                                        url = availableUpdate.downloadUrl,
                                        expectedSha256 = availableUpdate.sha256,
                                        expectedSizeBytes = availableUpdate.sizeBytes
                                    )
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ZoetPrimary,
                                    contentColor = ZoetOnPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                            ) {
                                Text("تنزيل وتثبيت$sizeLabel", style = MaterialTheme.typography.labelLarge)
                            }
                            downloadState.statusMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Rtl),
                                    color = ZoetError
                                )
                            }
                        }
                    }
                }
            }

            // Preferred quality sliding capsule selector
            Surface(
                color = ZoetSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ZoetBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.HighQuality,
                                contentDescription = null,
                                tint = ZoetTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "الجودة المفضلة",
                                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                                color = ZoetPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    ZoetSegmentedCapsule(
                        options = qualityOptions,
                        selected = preferredQuality,
                        onSelect = { onSelectQuality(it) },
                        style = ZoetCapsuleStyle.PRIMARY,
                        height = 38.dp,
                        containerColor = ZoetSurfaceVariant,
                        horizontalPadding = 4.dp
                    )
                }
            }

            // Notifications + Data + Maintenance
            Surface(
                color = ZoetSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ZoetBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    val notifOptions = remember {
                        listOf(
                            CapsuleOption(false, "إيقاف"),
                            CapsuleOption(true, "مفعّل")
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (notifEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                contentDescription = null,
                                tint = if (notifEnabled) ZoetPrimary else ZoetTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "إشعارات الحلقات",
                                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl)
                                )
                                Text(
                                    "فحص كل 6 ساعات للمفضلة",
                                    style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Rtl),
                                    color = ZoetTextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = notifEnabled,
                            onCheckedChange = { enable ->
                                if (!enable) {
                                    notifEnabled = false
                                    prefs.edit().putBoolean(NewEpisodeWorker.KEY_ENABLED, false).apply()
                                    NewEpisodeWorker.cancel(context)
                                    statusMessage = "تم إيقاف إشعارات الحلقات"
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationHelper.hasPermission(context)
                                ) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else if (!NotificationHelper.hasPermission(context)) {
                                    statusMessage = "الإشعارات معطّلة من إعدادات النظام"
                                } else {
                                    notifEnabled = true
                                    prefs.edit().putBoolean(NewEpisodeWorker.KEY_ENABLED, true).apply()
                                    NotificationHelper.ensureChannels(context)
                                    NewEpisodeWorker.schedule(context)
                                    statusMessage = "تم تفعيل إشعارات الحلقات"
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ZoetOnPrimary,
                                checkedTrackColor = ZoetPrimary,
                                uncheckedThumbColor = ZoetTextSecondary,
                                uncheckedTrackColor = ZoetSurfaceVariant,
                                uncheckedBorderColor = ZoetBorderStrong
                            )
                        )
                    }

                    HorizontalDivider(color = ZoetBorder)
                    SettingsRow(
                        icon = Icons.Default.Upload,
                        title = "تصدير نسخة احتياطية",
                        subtitle = "حفظ المفضلة والسجل في ملف JSON",
                        onClick = { exportLauncher.launch("zoet-backup.json") }
                    )
                    HorizontalDivider(color = ZoetBorder)
                    SettingsRow(
                        icon = Icons.Default.Download,
                        title = "استعادة نسخة احتياطية",
                        subtitle = "استيراد المفضلة والسجل من ملف",
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }
                    )
                    HorizontalDivider(color = ZoetBorder)
                    SettingsRow(
                        icon = Icons.Default.CleaningServices,
                        title = "تنظيف الكاش",
                        subtitle = "تحرير الذاكرة المؤقتة للصور والبيانات",
                        onClick = {
                            runCatching { RustApi.clearMemoryCache() }
                            context.imageLoader.memoryCache?.clear()
                            statusMessage = "تم تنظيف الذاكرة المؤقتة"
                        }
                    )
                    if (hasHistory) {
                        HorizontalDivider(color = ZoetBorder)
                        SettingsRow(
                            icon = Icons.Default.DeleteOutline,
                            title = "مسح سجل المشاهدة",
                            subtitle = "حذف جميع العناصر من متابعة المشاهدة والسجل",
                            tint = ZoetError,
                            onClick = { showClearHistoryConfirm = true }
                        )
                    }
                    lastCrash?.let { crash ->
                        var showDiagnostics by remember { mutableStateOf(false) }
                        HorizontalDivider(color = ZoetBorder)
                        SettingsRow(
                            icon = Icons.Default.BugReport,
                            title = "تشخيص المشاكل",
                            subtitle = if (showDiagnostics) crash.lines().firstOrNull().orEmpty().take(72) else "يتوفر تقرير تقني للمساعدة في الإصلاح",
                            trailing = {
                                TextButton(onClick = {
                                    clipboard.setText(AnnotatedString(crash))
                                    statusMessage = "تم نسخ تقرير الخطأ"
                                }) {
                                    Text("نسخ", color = androidx.compose.ui.graphics.Color(0xFFF2F2F0))
                                }
                            },
                            onClick = { showDiagnostics = !showDiagnostics }
                        )
                        if (showDiagnostics) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = {
                                    CrashLog.clear(context)
                                    lastCrash = null
                                    statusMessage = "تم مسح التقرير"
                                }) {
                                    Text("مسح التقرير", color = ZoetError)
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = statusMessage != null && statusMessage != "أنت تستخدم أحدث إصدار",
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                statusMessage?.let { msg ->
                    Surface(
                        color = ZoetSurfaceVariant,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, ZoetBorderStrong),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Rtl),
                            color = ZoetPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: androidx.compose.ui.graphics.Color = ZoetTextSecondary,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                    color = if (tint == ZoetError) ZoetError else MaterialTheme.colorScheme.onBackground
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Rtl),
                    color = ZoetTextSecondary
                )
            }
        }
        trailing?.invoke()
    }
}
