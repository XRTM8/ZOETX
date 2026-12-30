package com.otium.zoet.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.otium.zoet.ui.theme.ZoetBorderStrong
import com.otium.zoet.ui.theme.ZoetError
import com.otium.zoet.ui.theme.ZoetOnPrimary
import com.otium.zoet.ui.theme.ZoetPrimary
import com.otium.zoet.ui.theme.ZoetSurfaceElevated
import com.otium.zoet.ui.theme.ZoetTextSecondary

enum class ZoetTab { HOME, SEARCH, LIBRARY }

private data class NavTabSpec(
    val tab: ZoetTab,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
)

private val navTabs = listOf(
    NavTabSpec(ZoetTab.LIBRARY, "مكتبتي", Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks),
    NavTabSpec(ZoetTab.SEARCH, "البحث", Icons.Filled.Search, Icons.Outlined.Search),
    NavTabSpec(ZoetTab.HOME, "الرئيسية", Icons.Filled.Home, Icons.Outlined.Home)
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BoxScope.FloatingNavBar(
    currentTab: ZoetTab,
    hasUpdateBadge: Boolean,
    onSelectTab: (ZoetTab) -> Unit,
    onHomeReselect: () -> Unit,
    onSearchLongPress: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val selectedIndex = navTabs.indexOfFirst { it.tab == currentTab }.coerceAtLeast(0)

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "floating_nav_indicator"
    )

    // Smooth bottom fade scrim so posters glide cleanly under the floating dock
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(104.dp)
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(
                        androidx.compose.ui.graphics.Color.Transparent,
                        androidx.compose.ui.graphics.Color(0xFF050505).copy(alpha = 0.72f),
                        androidx.compose.ui.graphics.Color(0xFF050505)
                    )
                )
            )
    )

    Surface(
        color = ZoetSurfaceElevated.copy(alpha = 0.96f),
        shape = CircleShape,
        border = BorderStroke(1.dp, ZoetBorderStrong.copy(alpha = 0.85f)),
        shadowElevation = 14.dp,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(5.dp)
                .selectableGroup()
        ) {
            val density = LocalDensity.current
            val tabWidthDp = maxWidth / navTabs.size.toFloat()
            val tabWidthPx = with(density) { tabWidthDp.toPx() }

            // Signature GPU-composited sliding white capsule indicator.
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = animatedIndex * tabWidthPx
                    }
                    .width(tabWidthDp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(ZoetPrimary)
            )

            Row(modifier = Modifier.fillMaxSize()) {
                navTabs.forEach { spec ->
                    val selected = spec.tab == currentTab
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed) 0.93f else 1f,
                        animationSpec = spring(
                            dampingRatio = 0.72f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "nav_press_${spec.tab.name}"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) ZoetOnPrimary else ZoetTextSecondary,
                        animationSpec = tween(durationMillis = 190),
                        label = "nav_tint_${spec.tab.name}"
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(CircleShape)
                            .combinedClickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = {
                                    performCrispTick(view)
                                    if (spec.tab == ZoetTab.HOME && currentTab == ZoetTab.HOME) {
                                        onHomeReselect()
                                    } else {
                                        onSelectTab(spec.tab)
                                    }
                                },
                                onLongClick = if (spec.tab == ZoetTab.SEARCH) {
                                    {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onSearchLongPress()
                                    }
                                } else null
                            )
                            .padding(horizontal = 6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                                Crossfade(
                                    targetState = selected,
                                    animationSpec = tween(160),
                                    label = "nav_icon_${spec.tab.name}"
                                ) { active ->
                                    Icon(
                                        imageVector = if (active) spec.activeIcon else spec.inactiveIcon,
                                        contentDescription = spec.label,
                                        tint = tint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                if (spec.tab == ZoetTab.LIBRARY && hasUpdateBadge) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) ZoetPrimary else ZoetSurfaceElevated)
                                            .padding(1.5.dp)
                                            .clip(CircleShape)
                                            .background(androidx.compose.ui.graphics.Color(0xFF5FA69B))
                                    )
                                }
                            }
                            Text(
                                text = spec.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
