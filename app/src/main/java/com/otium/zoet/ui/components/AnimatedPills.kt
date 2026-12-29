package com.otium.zoet.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otium.zoet.ui.theme.ZoetBorder
import com.otium.zoet.ui.theme.ZoetBorderStrong
import com.otium.zoet.ui.theme.ZoetOnPrimary
import com.otium.zoet.ui.theme.ZoetPrimary
import com.otium.zoet.ui.theme.ZoetSurface
import com.otium.zoet.ui.theme.ZoetSurfaceElevated
import com.otium.zoet.ui.theme.ZoetSurfaceHighlight
import com.otium.zoet.ui.theme.ZoetSurfaceVariant
import com.otium.zoet.ui.theme.ZoetTextSecondary

enum class ZoetCapsuleStyle {
    /** White active pill with black label — primary tabs & high-emphasis choices. */
    PRIMARY,

    /** Elevated dark capsule with hairline border — secondary toggles & filters. */
    TONAL
}

@Immutable
data class CapsuleOption<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null
)

internal fun performCrispTick(view: android.view.View) {
    runCatching {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }
}

/**
 * Equal-width segmented capsule with a GPU-composited sliding spring indicator.
 * Deterministic on first frame with zero jump or relayout during animation.
 */
@Composable
fun <T> ZoetSegmentedCapsule(
    options: List<CapsuleOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    style: ZoetCapsuleStyle = ZoetCapsuleStyle.PRIMARY,
    height: Dp = 40.dp,
    containerColor: Color = ZoetSurface,
    borderColor: Color = ZoetBorder,
    horizontalPadding: Dp = 10.dp
) {
    if (options.isEmpty()) return
    val view = LocalView.current
    val selectedIndex = options.indexOfFirst { it.value == selected }.coerceAtLeast(0)
    val trackPadding = 3.dp
    val innerCorner = (height / 2) - 2.dp
    val indicatorFill = when (style) {
        ZoetCapsuleStyle.PRIMARY -> ZoetPrimary
        ZoetCapsuleStyle.TONAL -> ZoetSurfaceHighlight
    }
    val indicatorBorder = when (style) {
        ZoetCapsuleStyle.PRIMARY -> null
        ZoetCapsuleStyle.TONAL -> BorderStroke(1.dp, ZoetBorderStrong)
    }
    val activeContentColor = when (style) {
        ZoetCapsuleStyle.PRIMARY -> ZoetOnPrimary
        ZoetCapsuleStyle.TONAL -> ZoetPrimary
    }

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.80f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "capsule_index"
    )

    Surface(
        color = containerColor,
        shape = CircleShape,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .padding(trackPadding)
                .selectableGroup()
        ) {
            val density = LocalDensity.current
            val segmentWidthDp = maxWidth / options.size.toFloat()
            val segmentWidthPx = with(density) { segmentWidthDp.toPx() }

            // GPU-composited sliding capsule indicator
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = animatedIndex * segmentWidthPx
                    }
                    .width(segmentWidthDp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(innerCorner))
                    .background(indicatorFill)
                    .then(
                        if (indicatorBorder != null) {
                            Modifier.border(indicatorBorder, RoundedCornerShape(innerCorner))
                        } else Modifier
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                options.forEach { opt ->
                    val isSelected = opt.value == selected
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.94f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "capsule_press"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) activeContentColor else ZoetTextSecondary,
                        animationSpec = tween(durationMillis = 180),
                        label = "capsule_fg"
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(RoundedCornerShape(innerCorner))
                            .selectable(
                                selected = isSelected,
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (!isSelected) {
                                        performCrispTick(view)
                                        onSelect(opt.value)
                                    }
                                }
                            )
                            .padding(horizontal = horizontalPadding)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (opt.icon != null) {
                                Icon(
                                    imageVector = opt.icon,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = contentColor,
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

/**
 * Horizontally scrollable variable-width pill row with a smoothly gliding
 * spring capsule indicator tracking the measured bounds of the selected pill.
 */
@Composable
fun <T> ZoetSlidingPillRow(
    options: List<CapsuleOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    style: ZoetCapsuleStyle = ZoetCapsuleStyle.PRIMARY,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    pillHeight: Dp = 36.dp
) {
    if (options.isEmpty()) return
    val view = LocalView.current
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val optionKeys = remember(options) { options.map { it.value } }
    val bounds = remember(optionKeys) { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val selectedIndex = options.indexOfFirst { it.value == selected }.coerceAtLeast(0)

    val targetBounds = bounds[selectedIndex]
    val indicatorX by animateFloatAsState(
        targetValue = targetBounds?.first ?: 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "pill_row_x"
    )
    val indicatorW by animateFloatAsState(
        targetValue = targetBounds?.second ?: 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "pill_row_w"
    )

    // Gently keep the active pill visible inside horizontal scroll viewport.
    LaunchedEffect(selectedIndex, targetBounds) {
        val (left, width) = targetBounds ?: return@LaunchedEffect
        val padPx = with(density) { 28.dp.toPx() }.toInt()
        val start = (left - padPx).toInt().coerceAtLeast(0)
        val end = (left + width + padPx).toInt()
        val maxVisible = scrollState.value + scrollState.viewportSize
        if (start < scrollState.value) {
            scrollState.animateScrollTo(start)
        } else if (scrollState.viewportSize > 0 && end > maxVisible) {
            scrollState.animateScrollTo((end - scrollState.viewportSize).coerceAtLeast(0))
        }
    }

    val indicatorFill = if (style == ZoetCapsuleStyle.PRIMARY) ZoetPrimary else ZoetSurfaceHighlight
    val indicatorBorder = if (style == ZoetCapsuleStyle.PRIMARY) null else BorderStroke(1.dp, ZoetBorderStrong)
    val activeFg = if (style == ZoetCapsuleStyle.PRIMARY) ZoetOnPrimary else ZoetPrimary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(contentPadding)
            .selectableGroup()
    ) {
        // Inactive track outlines drawn behind the sliding active capsule
        if (indicatorW > 1f) {
            val wDp = with(density) { indicatorW.toDp() }
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = indicatorX }
                    .width(wDp)
                    .height(pillHeight)
                    .clip(CircleShape)
                    .background(indicatorFill)
                    .then(
                        if (indicatorBorder != null) {
                            Modifier.border(indicatorBorder, CircleShape)
                        } else Modifier
                    )
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { idx, opt ->
                val isSelected = idx == selectedIndex
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (pressed) 0.94f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "pill_row_press"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) activeFg else ZoetTextSecondary,
                    animationSpec = tween(180),
                    label = "pill_row_fg"
                )
                val borderAlpha by animateFloatAsState(
                    targetValue = if (isSelected && indicatorW > 1f) 0f else 1f,
                    animationSpec = tween(180),
                    label = "pill_row_border"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            val newPair = coords.positionInParent().x to coords.size.width.toFloat()
                            if (bounds[idx] != newPair) {
                                bounds[idx] = newPair
                            }
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .height(pillHeight)
                        .clip(CircleShape)
                        .background(
                            if (isSelected && indicatorW <= 1f) indicatorFill
                            else ZoetSurface.copy(alpha = 0.72f * borderAlpha)
                        )
                        .border(
                            width = 1.dp,
                            color = ZoetBorder.copy(alpha = borderAlpha),
                            shape = CircleShape
                        )
                        .selectable(
                            selected = isSelected,
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (!isSelected) {
                                    performCrispTick(view)
                                    onSelect(opt.value)
                                }
                            }
                        )
                        .padding(horizontal = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (opt.icon != null) {
                            Icon(
                                imageVector = opt.icon,
                                contentDescription = null,
                                tint = fgColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = opt.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = fgColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Standalone animated tactile pill for recent searches, actions, and toggles.
 */
@Composable
fun ZoetAnimatedPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    icon: ImageVector? = null,
    height: Dp = 36.dp,
    destructive: Boolean = false
) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "pill_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            destructive -> Color(0xFF281212)
            selected -> ZoetPrimary
            else -> ZoetSurfaceElevated
        },
        animationSpec = tween(180),
        label = "pill_bg"
    )
    val fgColor by animateColorAsState(
        targetValue = when {
            destructive -> Color(0xFFFF6B63)
            selected -> ZoetOnPrimary
            else -> MaterialTheme.colorScheme.onBackground
        },
        animationSpec = tween(180),
        label = "pill_fg"
    )
    val strokeColor by animateColorAsState(
        targetValue = when {
            destructive -> Color(0xFFFF453A).copy(alpha = 0.35f)
            selected -> ZoetPrimary
            else -> ZoetBorder
        },
        animationSpec = tween(180),
        label = "pill_border"
    )

    Surface(
        color = bgColor,
        shape = CircleShape,
        border = BorderStroke(1.dp, strokeColor),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(height)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    performCrispTick(view)
                    onClick()
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tiny crisp monochrome metadata badge pill (4K, HDR, dubbed, etc.).
 */
@Composable
fun ZoetBadgePill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Black.copy(alpha = 0.72f),
    contentColor: Color = Color.White,
    borderColor: Color? = Color.White.copy(alpha = 0.14f)
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(7.dp),
        border = borderColor?.let { BorderStroke(0.75.dp, it) },
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

/**
 * Calm, honest empty/error status view with one-tap capsule action.
 */
@Composable
fun ZoetStatusState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = ZoetSurfaceElevated,
                shape = CircleShape,
                border = BorderStroke(1.dp, ZoetBorder),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = ZoetTextSecondary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Rtl),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Rtl),
                    color = ZoetTextSecondary,
                    textAlign = TextAlign.Center
                )
            }
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onAction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZoetPrimary,
                        contentColor = ZoetOnPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                    modifier = Modifier.height(44.dp)
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * Lightweight AMOLED shimmer poster grid with a single shared animation transition.
 */
@Composable
fun ZoetPosterSkeletonGrid(
    modifier: Modifier = Modifier,
    minCardSize: Dp = 148.dp,
    count: Int = 9,
    contentPadding: PaddingValues = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 120.dp)
) {
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeleton_shift"
    )
    val base = ZoetSurfaceElevated
    val highlight = ZoetSurfaceVariant
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(progress * 900f - 450f, 0f),
        end = Offset(progress * 900f, 350f)
    )

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minCardSize),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize()
    ) {
        items(count) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(brush)
                        .border(0.75.dp, ZoetBorder.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(brush)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.32f)
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(brush)
                )
            }
        }
    }
}

/**
 * Lightweight skeleton for DetailScreen hero + episodes.
 */
@Composable
fun ZoetDetailSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "detail_skeleton")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "detail_shift"
    )
    val brush = Brush.linearGradient(
        colors = listOf(ZoetSurfaceElevated, ZoetSurfaceVariant, ZoetSurfaceElevated),
        start = Offset(progress * 900f - 450f, 0f),
        end = Offset(progress * 900f, 350f)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(brush)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(18.dp)
                        .clip(CircleShape)
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(brush)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(brush)
                )
            }
        }
        repeat(3) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (it == 2) 0.6f else 1f)
                    .height(12.dp)
                    .clip(CircleShape)
                    .background(brush)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        repeat(5) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(brush)
            )
        }
    }
}
