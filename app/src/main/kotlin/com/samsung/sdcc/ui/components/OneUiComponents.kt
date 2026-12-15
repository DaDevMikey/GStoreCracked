package com.samsung.sdcc.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.samsung.sdcc.R
import com.samsung.sdcc.ui.theme.LocalOneUiPalette
import com.samsung.sdcc.ui.theme.OneUiTypography
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect

@Composable
fun OneUiSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(LocalOneUiPalette.current.cornerDp),
    color: Color = LocalOneUiPalette.current.surface,
    contentColor: Color = LocalOneUiPalette.current.textPrimary,
    border: BorderStroke? = null,
    content: @Composable () -> Unit,
) {
    val palette = LocalOneUiPalette.current
    val outline = if (border == null && shape != RectangleShape) {
        remember(palette.rimStart, palette.rimEnd) {
            BorderStroke(1.dp, Brush.verticalGradient(listOf(palette.rimStart, palette.rimEnd)))
        }
    } else {
        border
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(color, shape)
            .then(if (outline != null) Modifier.border(outline, shape) else Modifier),
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

@Composable
fun OneUiCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = LocalOneUiPalette.current.cornerDp,
    containerColor: Color = LocalOneUiPalette.current.surface,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    OneUiSurface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(),
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
    }
}

enum class OneUiButtonStyle {
    ContainedPrimary,
    ContainedNeutral,
    TextColored,
}

@Composable
fun OneUiButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: OneUiButtonStyle = OneUiButtonStyle.ContainedPrimary,
    enabled: Boolean = true,
    minHeight: Dp = 44.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val palette = LocalOneUiPalette.current
    val shape = RoundedCornerShape(palette.buttonCornerDp)
    val bgColor = when (style) {
        OneUiButtonStyle.ContainedPrimary -> palette.accent
        OneUiButtonStyle.ContainedNeutral -> palette.surfacePill
        OneUiButtonStyle.TextColored -> Color.Transparent
    }
    val fgColor = when (style) {
        OneUiButtonStyle.ContainedPrimary -> palette.onAccent
        OneUiButtonStyle.ContainedNeutral -> palette.textPrimary
        OneUiButtonStyle.TextColored -> palette.accent
    }
    val border: BorderStroke? = when (style) {
        OneUiButtonStyle.ContainedPrimary -> remember(palette.isDark) {
            BorderStroke(
                1.dp,
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.04f)),
                ),
            )
        }
        OneUiButtonStyle.ContainedNeutral -> remember(palette.rimStart, palette.rimEnd) {
            BorderStroke(1.dp, Brush.verticalGradient(listOf(palette.rimStart, palette.rimEnd)))
        }
        OneUiButtonStyle.TextColored -> null
    }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .background(bgColor, shape)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = fgColor),
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides fgColor,
            LocalTextStyle provides OneUiTypography.labelLarge.copy(
                color = fgColor,
                fontWeight = FontWeight.SemiBold,
            ),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

@Composable
fun OneUiSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit,
    hint: String = "Search apps",
    modifier: Modifier = Modifier,
) {
    val palette = LocalOneUiPalette.current
    val shape = RoundedCornerShape(26.dp)
    OneUiSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = shape,
        color = palette.surfacePill,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_oui_search),
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(20.dp),
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = hint,
                        style = OneUiTypography.bodyLarge,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = OneUiTypography.bodyLarge.copy(color = palette.textPrimary),
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

data class GalaxyNavItem(
    val id: Int,
    val label: String,
    @param:DrawableRes val iconRes: Int,
    @param:DrawableRes val selectedIconRes: Int = iconRes,
    val badgeCount: Int = 0,
)

/**
 * Floating One UI 9.5 pill bottom navigation bar with live frosted-glass backdrop blur.
 */
@Composable
fun OneUiFloatingBottomBar(
    items: List<GalaxyNavItem>,
    selectedId: Int,
    onSelect: (Int) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOneUiPalette.current
    val pillShape = RoundedCornerShape(34.dp)
    val rimBorder = remember(palette.rimStart, palette.rimEnd) {
        BorderStroke(1.dp, Brush.verticalGradient(listOf(palette.rimStart, palette.rimEnd)))
    }
    val blurTint = if (palette.isDark) {
        Color(0xFF1C1C22).copy(alpha = 0.68f)
    } else {
        Color(0xFFF6F6FA).copy(alpha = 0.72f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = 0.28f),
                    spotColor = Color.Black.copy(alpha = 0.28f),
                )
                .clip(pillShape)
                .hazeEffect(
                    state = hazeState,
                    style = HazeDefaults.style(
                        backgroundColor = blurTint,
                        blurRadius = 24.dp,
                        noiseFactor = 0.02f,
                    ),
                )
                .background(blurTint, pillShape)
                .border(rimBorder, pillShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val selected = item.id == selectedId
                val itemBg = if (selected) {
                    if (palette.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
                } else {
                    Color.Transparent
                }
                val contentColor = if (selected) palette.accent else palette.textPrimary.copy(alpha = 0.75f)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(itemBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = palette.accent),
                            onClick = { onSelect(item.id) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box {
                            Icon(
                                painter = painterResource(if (selected) item.selectedIconRes else item.iconRes),
                                contentDescription = item.label,
                                tint = contentColor,
                                modifier = Modifier.size(22.dp),
                            )
                            if (item.badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 7.dp, y = (-3).dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (item.badgeCount > 9) "9+" else item.badgeCount.toString(),
                                        color = palette.onAccent,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = OneUiTypography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * One UI 9.5 circular loading indicator (smooth sweeping arc + subtle track).
 */
@Composable
fun OneUiLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    primaryColor: Color = LocalOneUiPalette.current.accent,
    secondaryColor: Color = LocalOneUiPalette.current.divider.copy(alpha = 0.35f),
) {
    val transition = rememberInfiniteTransition(label = "OneUiSpinner")
    val baseRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "BaseRotation",
    )
    val sweep by transition.animateFloat(
        initialValue = 28f,
        targetValue = 260f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "Sweep",
    )

    Canvas(modifier = modifier.size(size)) {
        val strokeWidth = (this.size.minDimension * 0.11f).coerceAtLeast(2.5.dp.toPx())
        val inset = strokeWidth / 2f
        val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = secondaryColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
        drawArc(
            color = primaryColor,
            startAngle = baseRotation - 90f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
    }
}
