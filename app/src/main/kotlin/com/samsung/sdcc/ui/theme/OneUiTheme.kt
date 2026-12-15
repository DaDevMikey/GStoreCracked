package com.samsung.sdcc.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.samsung.sdcc.R

@Immutable
data class OneUiPalette(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfacePill: Color,
    val surfaceGlass: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val rimStart: Color,
    val rimEnd: Color,
    val success: Color,
    val error: Color,
    val cornerDp: Dp = 22.dp,
    val buttonCornerDp: Dp = 26.dp,
    val dialogCornerDp: Dp = 28.dp,
) {
    fun toMaterialColorScheme(): ColorScheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = surfacePill,
            onSecondary = textPrimary,
            secondaryContainer = surfacePill,
            onSecondaryContainer = textPrimary,
            tertiary = accent,
            onTertiary = onAccent,
            tertiaryContainer = surfaceElevated,
            onTertiaryContainer = textPrimary,
            background = bg,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = textSecondary,
            surfaceContainerLowest = bg,
            surfaceContainerLow = surface,
            surfaceContainer = surface,
            surfaceContainerHigh = surfacePill,
            surfaceContainerHighest = surfaceElevated,
            outline = divider,
            outlineVariant = divider,
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onAccentContainer,
            secondary = surfacePill,
            onSecondary = textPrimary,
            secondaryContainer = surfacePill,
            onSecondaryContainer = textPrimary,
            tertiary = accent,
            onTertiary = onAccent,
            tertiaryContainer = surfaceElevated,
            onTertiaryContainer = textPrimary,
            background = bg,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = textSecondary,
            surfaceContainerLowest = surface,
            surfaceContainerLow = bg,
            surfaceContainer = surface,
            surfaceContainerHigh = surfacePill,
            surfaceContainerHighest = surfaceElevated,
            outline = divider,
            outlineVariant = divider,
        )
    }

    companion object {
        val Dark = OneUiPalette(
            isDark = true,
            bg = Color(0xFF010102),
            surface = Color(0xFF17171A),
            surfaceElevated = Color(0xFF252528),
            surfacePill = Color(0xFF303033),
            surfaceGlass = Color(0xE61F1F24),
            accent = Color(0xFF387AFF),
            onAccent = Color.White,
            accentContainer = Color(0x2E387AFF),
            onAccentContainer = Color(0xFFB5D4FF),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFA3A3A7),
            divider = Color(0xFF3A3A3D),
            rimStart = Color.White.copy(alpha = 0.14f),
            rimEnd = Color.White.copy(alpha = 0.02f),
            success = Color(0xFF67C582),
            error = Color(0xFFFF6B6B),
        )

        val Light = OneUiPalette(
            isDark = false,
            bg = Color(0xFFF1F1F3),
            surface = Color(0xFFFCFCFF),
            surfaceElevated = Color(0xFFEAEAEA),
            surfacePill = Color(0xFFE5E5E9),
            surfaceGlass = Color(0xEBFCFCFF),
            accent = Color(0xFF0381FE),
            onAccent = Color.White,
            accentContainer = Color(0x260381FE),
            onAccentContainer = Color(0xFF00408F),
            textPrimary = Color(0xFF010102),
            textSecondary = Color(0xFF727276),
            divider = Color(0xFFE4E4E6),
            rimStart = Color.White.copy(alpha = 0.80f),
            rimEnd = Color.Black.copy(alpha = 0.06f),
            success = Color(0xFF3B9B55),
            error = Color(0xFFE53935),
        )
    }
}

val LocalOneUiPalette = staticCompositionLocalOf { OneUiPalette.Light }

@OptIn(ExperimentalTextApi::class)
val OneUiSans: FontFamily = FontFamily(
    listOf(300, 400, 500, 600, 700).map { weight ->
        Font(
            resId = R.font.one_ui_sans,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
        )
    }
)

val OneUiTypography: Typography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = OneUiSans, fontWeight = FontWeight.Bold),
        displayMedium = base.displayMedium.copy(fontFamily = OneUiSans),
        displaySmall = base.displaySmall.copy(fontFamily = OneUiSans),
        headlineLarge = base.headlineLarge.copy(fontFamily = OneUiSans, fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.copy(fontFamily = OneUiSans, fontWeight = FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.copy(fontFamily = OneUiSans, fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontFamily = OneUiSans, fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontFamily = OneUiSans, fontWeight = FontWeight.Medium),
        titleSmall = base.titleSmall.copy(fontFamily = OneUiSans, fontWeight = FontWeight.Medium),
        bodyLarge = base.bodyLarge.copy(fontFamily = OneUiSans, fontSize = 16.sp, letterSpacing = 0.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = OneUiSans, letterSpacing = 0.sp),
        bodySmall = base.bodySmall.copy(fontFamily = OneUiSans, letterSpacing = 0.sp),
        labelLarge = base.labelLarge.copy(fontFamily = OneUiSans, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        labelMedium = base.labelMedium.copy(fontFamily = OneUiSans, letterSpacing = 0.sp),
        labelSmall = base.labelSmall.copy(fontFamily = OneUiSans, letterSpacing = 0.sp),
    )
}

val OneUiShapes: Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun OneUiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) OneUiPalette.Dark else OneUiPalette.Light
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !palette.isDark
                isAppearanceLightNavigationBars = !palette.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalOneUiPalette provides palette,
        LocalContentColor provides palette.textPrimary,
        LocalTextStyle provides OneUiTypography.bodyLarge,
    ) {
        MaterialTheme(
            colorScheme = palette.toMaterialColorScheme(),
            typography = OneUiTypography,
            shapes = OneUiShapes,
            content = content,
        )
    }
}
