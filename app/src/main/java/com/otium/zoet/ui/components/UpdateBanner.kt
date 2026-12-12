package com.otium.zoet.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.otium.zoet.data.AppUpdateInfo
import com.otium.zoet.ui.theme.ZoetSurfaceVariant

@Composable
fun UpdateBanner(
    info: AppUpdateInfo,
    isDownloading: Boolean,
    onInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = ZoetSurfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "تحديث متاح (${info.versionName})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row {
                TextButton(onClick = onDismiss, enabled = !isDownloading) {
                    Text("لاحقاً")
                }
                TextButton(onClick = onInstall, enabled = !isDownloading) {
                    Text(if (isDownloading) "جاري التحميل..." else "تحديث")
                }
            }
        }
    }
}
