package com.otium.zoet.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.otium.zoet.data.CatalogueItem
import com.otium.zoet.ui.theme.ZoetSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionSheet(
    item: CatalogueItem,
    isFavourite: Boolean,
    showRemoveHistory: Boolean,
    onToggleFavourite: () -> Unit,
    onRemoveHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ZoetSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(item.title, style = MaterialTheme.typography.titleMedium)
            Button(
                onClick = {
                    onToggleFavourite()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isFavourite) "إزالة من المفضلة" else "إضافة إلى المفضلة")
            }
            if (showRemoveHistory) {
                OutlinedButton(
                    onClick = {
                        onRemoveHistory()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("إزالة من متابعة المشاهدة")
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
