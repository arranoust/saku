package com.saku.finance.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.finance.data.model.CornerStyle
import com.saku.finance.data.model.ThemeMode

@Immutable
data class SakuSemanticColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
)

private val LightSemanticColors = SakuSemanticColors(
    income = Color(0xFF186A42),
    incomeContainer = Color(0xFFD1F2E0),
    expense = Color(0xFFB3261E),
    expenseContainer = Color(0xFFF9DEDC),
    warning = Color(0xFF8F5600),
    warningContainer = Color(0xFFFFDDB3),
)

private val DarkSemanticColors = SakuSemanticColors(
    income = Color(0xFF7CDAAB),
    incomeContainer = Color(0xFF12402A),
    expense = Color(0xFFF2B8B5),
    expenseContainer = Color(0xFF601410),
    warning = Color(0xFFFFBA6B),
    warningContainer = Color(0xFF5C3600),
)

val LocalSakuColors = staticCompositionLocalOf { LightSemanticColors }

private val SakuTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

fun shapesForCornerStyle(cornerStyle: CornerStyle): Shapes = when (cornerStyle) {
    CornerStyle.MINIMAL -> Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(8.dp),
        large = RoundedCornerShape(12.dp),
        extraLarge = RoundedCornerShape(16.dp),
    )
    CornerStyle.STANDARD -> Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(22.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )
    CornerStyle.EXPRESSIVE -> Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(34.dp),
    )
}

@Composable
fun SakuTheme(
    themeMode: ThemeMode,
    useDynamicColor: Boolean,
    seedColorHex: String,
    cornerStyle: CornerStyle,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val context = LocalContext.current
    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(isDark) {
            val window = (context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
            onDispose {}
        }
    }

    val supportsWallpaperColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = remember(isDark, useDynamicColor, seedColorHex, supportsWallpaperColor) {
        when {
            useDynamicColor && supportsWallpaperColor && isDark -> dynamicDarkColorScheme(context)
            useDynamicColor && supportsWallpaperColor && !isDark -> dynamicLightColorScheme(context)
            else -> MaterialYouPalette.generateColorScheme(seedColorHex, isDark)
        }
    }

    val semanticColors = if (isDark) DarkSemanticColors else LightSemanticColors
    val shapes = remember(cornerStyle) { shapesForCornerStyle(cornerStyle) }

    CompositionLocalProvider(LocalSakuColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SakuTypography,
            shapes = shapes,
            content = content,
        )
    }
}
