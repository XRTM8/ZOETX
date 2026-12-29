package com.otium.zoet.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.otium.zoet.data.CatalogueItem
import com.otium.zoet.ui.theme.ZoetBorder
import com.otium.zoet.ui.theme.ZoetBorderStrong
import com.otium.zoet.ui.theme.ZoetSurfaceElevated
import com.otium.zoet.ui.theme.ZoetSurfaceVariant
import com.otium.zoet.ui.theme.ZoetTextSecondary
import com.otium.zoet.ui.util.ZoetBidi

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
    val isArabic = ZoetBidi.containsArabic(item.title)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ZoetSurfaceElevated,
        dragHandle = { BottomSheetDefaults.DragHandle(color = ZoetBorderStrong) },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 68.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ZoetSurfaceVariant)
                ) {
                    if (item.poster.isNotBlank()) {
                        AsyncImage(
                            model = item.poster,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDirection = if (isArabic) TextDirection.Rtl else TextDirection.Ltr
                        ),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = buildList {
                        if (item.year.isNotBlank()) add(item.year)
                        if (item.rating.isNotBlank() && item.rating != "0") add("★ ${item.rating}")
                        add(if (item.kind == "movies") "فيلم" else "مسلسل")
                    }
                    Surface(
                        color = ZoetSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ZoetBorder)
                    ) {
                        Text(
                            text = meta.joinToString("  •  "),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = ZoetTextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = ZoetBorder)

            ZoetAnimatedPill(
                label = if (isFavourite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                icon = if (isFavourite) Icons.Default.BookmarkRemove else Icons.Default.BookmarkAdd,
                selected = !isFavourite,
                height = 48.dp,
                onClick = {
                    onToggleFavourite()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (showRemoveHistory) {
                ZoetAnimatedPill(
                    label = "إزالة من متابعة المشاهدة",
                    icon = Icons.Default.DeleteOutline,
                    destructive = true,
                    height = 48.dp,
                    onClick = {
                        onRemoveHistory()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
