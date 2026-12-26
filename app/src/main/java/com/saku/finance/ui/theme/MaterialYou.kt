package com.saku.finance.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class SeedPreset(
    val id: String,
    val name: String,
    val hex: String,
)

object MaterialYouPalette {
    val PRESETS = listOf(
        SeedPreset("sage", "Hijau Sage", "#2E6A4F"),
        SeedPreset("ocean", "Biru Laut", "#0061A4"),
        SeedPreset("lavender", "Ungu Iris", "#6750A4"),
        SeedPreset("terracotta", "Bata Hangat", "#9C4132"),
        SeedPreset("teal", "Toska", "#006A6A"),
        SeedPreset("amber", "Kuning Madu", "#7D5800"),
    )

    fun generateColorScheme(seedHex: String, isDark: Boolean): ColorScheme {
        val (h, s, _) = hexToHsl(seedHex)
        val pSat = s.coerceIn(30f, 68f)
        val sSat = (pSat * 0.36f).coerceIn(10f, 26f)
        val tHue = (h + 52f) % 360f
        val tSat = (pSat * 0.62f).coerceIn(22f, 48f)
        val nSat = (pSat * 0.08f).coerceIn(3f, 6f)
        val nvSat = (pSat * 0.14f).coerceIn(5f, 10f)

        return if (!isDark) {
            val primary = hslToColor(h, pSat, 34f)
            val secondary = hslToColor(h, sSat, 37f)
            val tertiary = hslToColor(tHue, tSat, 35f)
            lightColorScheme(
                primary = primary,
                onPrimary = contrastOn(primary),
                primaryContainer = hslToColor(h, (pSat + 8f).coerceIn(30f, 74f), 87f),
                onPrimaryContainer = hslToColor(h, (pSat + 6f).coerceIn(30f, 70f), 14f),
                secondary = secondary,
                onSecondary = contrastOn(secondary),
                secondaryContainer = hslToColor(h, sSat + 8f, 88f),
                onSecondaryContainer = hslToColor(h, sSat + 6f, 15f),
                tertiary = tertiary,
                onTertiary = contrastOn(tertiary),
                tertiaryContainer = hslToColor(tHue, (tSat + 10f).coerceIn(25f, 65f), 88f),
                onTertiaryContainer = hslToColor(tHue, tSat + 6f, 14f),
                background = hslToColor(h, nSat, 97.5f),
                onBackground = hslToColor(h, nvSat, 11f),
                surface = hslToColor(h, nSat, 97.5f),
                onSurface = hslToColor(h, nvSat, 11f),
                surfaceVariant = hslToColor(h, nvSat, 90.8f),
                onSurfaceVariant = hslToColor(h, nvSat, 30f),
                surfaceDim = hslToColor(h, nSat, 88f),
                surfaceBright = hslToColor(h, nSat, 98.5f),
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = hslToColor(h, nSat, 95.5f),
                surfaceContainer = hslToColor(h, nSat, 93.2f),
                surfaceContainerHigh = hslToColor(h, nSat, 90.8f),
                surfaceContainerHighest = hslToColor(h, nSat, 88.2f),
                outline = hslToColor(h, nvSat, 48f),
                outlineVariant = hslToColor(h, nvSat, 81f),
                error = Color(0xFFBA1A1A),
                onError = Color.White,
                errorContainer = Color(0xFFFFDAD6),
                onErrorContainer = Color(0xFF410002),
            )
        } else {
            darkColorScheme(
                primary = hslToColor(h, (pSat + 10f).coerceIn(35f, 76f), 74f),
                onPrimary = hslToColor(h, (pSat + 8f).coerceIn(30f, 70f), 14f),
                primaryContainer = hslToColor(h, pSat.coerceIn(28f, 65f), 24f),
                onPrimaryContainer = hslToColor(h, (pSat + 8f).coerceIn(32f, 74f), 88f),
                secondary = hslToColor(h, sSat + 6f, 76f),
                onSecondary = hslToColor(h, sSat + 4f, 15f),
                secondaryContainer = hslToColor(h, sSat + 2f, 26f),
                onSecondaryContainer = hslToColor(h, sSat + 6f, 88f),
                tertiary = hslToColor(tHue, tSat + 8f, 76f),
                onTertiary = hslToColor(tHue, tSat + 6f, 14f),
                tertiaryContainer = hslToColor(tHue, tSat, 26f),
                onTertiaryContainer = hslToColor(tHue, tSat + 8f, 88f),
                background = hslToColor(h, nSat, 7.5f),
                onBackground = hslToColor(h, nvSat, 90f),
                surface = hslToColor(h, nSat, 7.5f),
                onSurface = hslToColor(h, nvSat, 90f),
                surfaceVariant = hslToColor(h, nvSat, 16.5f),
                onSurfaceVariant = hslToColor(h, nvSat, 76f),
                surfaceDim = hslToColor(h, nSat, 7f),
                surfaceBright = hslToColor(h, nSat, 22f),
                surfaceContainerLowest = hslToColor(h, nSat, 5.2f),
                surfaceContainerLow = hslToColor(h, nSat, 10.5f),
                surfaceContainer = hslToColor(h, nSat, 12.8f),
                surfaceContainerHigh = hslToColor(h, nSat, 16.5f),
                surfaceContainerHighest = hslToColor(h, nSat, 20.5f),
                outline = hslToColor(h, nvSat, 56f),
                outlineVariant = hslToColor(h, nvSat, 27f),
                error = Color(0xFFFFB4AB),
                onError = Color(0xFF690005),
                errorContainer = Color(0xFF93000A),
                onErrorContainer = Color(0xFFFFDAD6),
            )
        }
    }

    private fun contrastOn(bg: Color): Color {
        val lum = bg.luminance()
        val whiteContrast = 1.05f / (lum + 0.05f)
        val darkLum = Color(0xFF111412).luminance()
        val darkContrast = (lum + 0.05f) / (darkLum + 0.05f)
        return if (whiteContrast >= darkContrast) Color.White else Color(0xFF111412)
    }

    private fun hexToHsl(hex: String): Triple<Float, Float, Float> {
        val parsed = runCatching { android.graphics.Color.parseColor(hex) }
            .getOrDefault(android.graphics.Color.parseColor("#2E6A4F"))
        val r = android.graphics.Color.red(parsed) / 255f
        val g = android.graphics.Color.green(parsed) / 255f
        val b = android.graphics.Color.blue(parsed) / 255f
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        var h = 0f
        var s = 0f
        val l = (maxC + minC) / 2f
        if (maxC != minC) {
            val d = maxC - minC
            s = if (l > 0.5f) d / (2f - maxC - minC) else d / (maxC + minC)
            h = when (maxC) {
                r -> ((g - b) / d + if (g < b) 6f else 0f)
                g -> ((b - r) / d + 2f)
                else -> ((r - g) / d + 4f)
            } * 60f
        }
        return Triple(h, s * 100f, l * 100f)
    }

    private fun hslToColor(h: Float, s: Float, l: Float): Color {
        val hue = ((h % 360f) + 360f) % 360f
        val sat = s.coerceIn(0f, 100f) / 100f
        val lig = l.coerceIn(0f, 100f) / 100f
        val c = (1f - abs(2f * lig - 1f)) * sat
        val x = c * (1f - abs((hue / 60f) % 2f - 1f))
        val m = lig - c / 2f
        val (r, g, b) = when {
            hue < 60f -> Triple(c, x, 0f)
            hue < 120f -> Triple(x, c, 0f)
            hue < 180f -> Triple(0f, c, x)
            hue < 240f -> Triple(0f, x, c)
            hue < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color(
            red = ((r + m) * 255f).roundToInt().coerceIn(0, 255),
            green = ((g + m) * 255f).roundToInt().coerceIn(0, 255),
            blue = ((b + m) * 255f).roundToInt().coerceIn(0, 255),
        )
    }
}
