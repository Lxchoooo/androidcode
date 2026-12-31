package com.androidcode.app.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.androidcode.app.R
import com.androidcode.app.data.Prefs

private val Light = lightColorScheme(
    primary = Color(0xFF006D3B), onPrimary = Color.White,
    primaryContainer = Color(0xFF98F7B5), onPrimaryContainer = Color(0xFF00210E),
    secondary = Color(0xFF4F6353), secondaryContainer = Color(0xFFD1E8D4), onSecondaryContainer = Color(0xFF0C1F13),
    tertiary = Color(0xFF3A646F), tertiaryContainer = Color(0xFFBEEAF6),
    background = Color(0xFFF6FBF4), surface = Color(0xFFF6FBF4),
    surfaceVariant = Color(0xFFDDE5DB), onSurfaceVariant = Color(0xFF414941),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF0F5EE),
    surfaceContainer = Color(0xFFEAEFE8), surfaceContainerHigh = Color(0xFFE5EAE3),
    surfaceContainerHighest = Color(0xFFDFE4DD),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF3DDC84), onPrimary = Color(0xFF00391B),
    primaryContainer = Color(0xFF00522A), onPrimaryContainer = Color(0xFF98F7B5),
    secondary = Color(0xFFB5CCB9), secondaryContainer = Color(0xFF374B3C), onSecondaryContainer = Color(0xFFD1E8D4),
    tertiary = Color(0xFFA2CEDA), tertiaryContainer = Color(0xFF214C57),
    background = Color(0xFF0D1420), surface = Color(0xFF0D1420),
    surfaceVariant = Color(0xFF3A4350), onSurfaceVariant = Color(0xFFBFC8D2),
    surfaceContainerLowest = Color(0xFF080D16), surfaceContainerLow = Color(0xFF131B28),
    surfaceContainer = Color(0xFF17202E), surfaceContainerHigh = Color(0xFF212A38),
    surfaceContainerHighest = Color(0xFF2C3543),
)

val seeds = listOf(
    0xFF4285F4.toInt() to "Azul",
    0xFF00897B.toInt() to "Turquesa",
    0xFF3DDC84.toInt() to "Verde Android",
    0xFF7CB342.toInt() to "Verde",
    0xFFF9AB00.toInt() to "Amarillo",
    0xFFF57C00.toInt() to "Naranja",
    0xFFE53935.toInt() to "Rojo",
    0xFFD81B60.toInt() to "Rosa",
    0xFF8E24AA.toInt() to "Morado",
    0xFF5E35B1.toInt() to "Índigo",
    0xFF6D4C41.toInt() to "Marrón",
    0xFF78909C.toInt() to "Gris",
)

val styles = listOf("tonal" to "Punto tonal", "vibrant" to "Vibrante", "expressive" to "Expresivo", "neutral" to "Neutral",
    "fidelity" to "Fidelidad", "rainbow" to "Arcoíris", "fruit" to "Ensalada de frutas", "mono" to "Monocromo")

fun schemeOf(seed: Int, style: String, dark: Boolean, contrast: Float = 0f): androidx.compose.material3.ColorScheme {
    val hct = com.google.android.material.color.utilities.Hct.fromInt(seed)
    val s: com.google.android.material.color.utilities.DynamicScheme = when (style) {
        "vibrant" -> com.google.android.material.color.utilities.SchemeVibrant(hct, dark, contrast.toDouble())
        "expressive" -> com.google.android.material.color.utilities.SchemeExpressive(hct, dark, contrast.toDouble())
        "neutral" -> com.google.android.material.color.utilities.SchemeNeutral(hct, dark, contrast.toDouble())
        "fidelity" -> com.google.android.material.color.utilities.SchemeFidelity(hct, dark, contrast.toDouble())
        "rainbow" -> com.google.android.material.color.utilities.SchemeRainbow(hct, dark, contrast.toDouble())
        "fruit" -> com.google.android.material.color.utilities.SchemeFruitSalad(hct, dark, contrast.toDouble())
        "mono" -> com.google.android.material.color.utilities.SchemeMonochrome(hct, dark, contrast.toDouble())
        else -> com.google.android.material.color.utilities.SchemeTonalSpot(hct, dark, contrast.toDouble())
    }
    val m = com.google.android.material.color.utilities.MaterialDynamicColors()
    fun c(d: com.google.android.material.color.utilities.DynamicColor) = Color(d.getArgb(s))
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = c(m.primary()), onPrimary = c(m.onPrimary()),
        primaryContainer = c(m.primaryContainer()), onPrimaryContainer = c(m.onPrimaryContainer()),
        inversePrimary = c(m.inversePrimary()),
        secondary = c(m.secondary()), onSecondary = c(m.onSecondary()),
        secondaryContainer = c(m.secondaryContainer()), onSecondaryContainer = c(m.onSecondaryContainer()),
        tertiary = c(m.tertiary()), onTertiary = c(m.onTertiary()),
        tertiaryContainer = c(m.tertiaryContainer()), onTertiaryContainer = c(m.onTertiaryContainer()),
        background = c(m.background()), onBackground = c(m.onBackground()),
        surface = c(m.surface()), onSurface = c(m.onSurface()),
        surfaceVariant = c(m.surfaceVariant()), onSurfaceVariant = c(m.onSurfaceVariant()),
        surfaceTint = c(m.surfaceTint()),
        inverseSurface = c(m.inverseSurface()), inverseOnSurface = c(m.inverseOnSurface()),
        error = c(m.error()), onError = c(m.onError()),
        errorContainer = c(m.errorContainer()), onErrorContainer = c(m.onErrorContainer()),
        outline = c(m.outline()), outlineVariant = c(m.outlineVariant()),
        scrim = c(m.scrim()),
        surfaceBright = c(m.surfaceBright()), surfaceDim = c(m.surfaceDim()),
        surfaceContainer = c(m.surfaceContainer()), surfaceContainerHigh = c(m.surfaceContainerHigh()),
        surfaceContainerHighest = c(m.surfaceContainerHighest()), surfaceContainerLow = c(m.surfaceContainerLow()),
        surfaceContainerLowest = c(m.surfaceContainerLowest()),
    )
}

@Composable
fun AppTheme(prefs: Prefs, content: @Composable () -> Unit) {
    val dark = when (prefs.theme) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val picked = androidx.compose.runtime.remember(prefs.dynamic, prefs.seed, prefs.style, prefs.highContrast, dark) {
        when {
            prefs.dynamic && Build.VERSION.SDK_INT >= 31 ->
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            prefs.dynamic -> if (dark) Dark else Light
            else -> runCatching { schemeOf(prefs.seed, prefs.style, dark, if (prefs.highContrast) 1f else 0f) }.getOrElse { if (dark) Dark else Light }
        }
    }
    val colours = if (dark && prefs.amoled) picked.copy(
        background = Color.Black, surface = Color.Black, surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0B0B0B), surfaceContainer = Color(0xFF121212),
        surfaceContainerHigh = Color(0xFF1A1A1A), surfaceContainerHighest = Color(0xFF222222),
    ) else picked
    val typography = remember(prefs.fontFamily) { typographyFor(prefs.fontFamily) }
    val density = LocalDensity.current
    val scale = prefs.fontScale.coerceIn(0.85f, 1.3f)
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * scale)) {
        MaterialTheme(colorScheme = colours, typography = typography, content = content)
    }
}

val appFonts = listOf(
    "system" to "Predeterminada",
    "gsflex" to "Google Sans Flex",
    "sans" to "Sans",
    "serif" to "Serif",
    "mono" to "Monoespaciada",
)

private val displayFlex = FontFamily(
    Font(R.font.google_sans_flex_display_regular, FontWeight.Normal),
    Font(R.font.google_sans_flex_display_medium, FontWeight.Medium),
)

private val headlineFlex = FontFamily(
    Font(R.font.google_sans_flex_headline_regular, FontWeight.Normal),
    Font(R.font.google_sans_flex_headline_medium, FontWeight.Medium),
)

private val titleFlex = FontFamily(
    Font(R.font.google_sans_flex_title_regular, FontWeight.Normal),
    Font(R.font.google_sans_flex_title_medium, FontWeight.Medium),
    Font(R.font.google_sans_flex_title_bold, FontWeight.Bold),
)

private val bodyFlex = FontFamily(
    Font(R.font.google_sans_flex_body_regular, FontWeight.Normal),
    Font(R.font.google_sans_flex_body_medium, FontWeight.Medium),
    Font(R.font.google_sans_flex_body_bold, FontWeight.Bold),
)

private fun googleSansFlexTypography(): Typography {
    val t = Typography()
    return t.copy(
        displayLarge = t.displayLarge.copy(fontFamily = displayFlex, fontWeight = FontWeight.Normal),
        displayMedium = t.displayMedium.copy(fontFamily = displayFlex, fontWeight = FontWeight.Normal),
        displaySmall = t.displaySmall.copy(fontFamily = displayFlex, fontWeight = FontWeight.Normal),
        headlineLarge = t.headlineLarge.copy(fontFamily = headlineFlex, fontWeight = FontWeight.Normal),
        headlineMedium = t.headlineMedium.copy(fontFamily = headlineFlex, fontWeight = FontWeight.Normal),
        headlineSmall = t.headlineSmall.copy(fontFamily = headlineFlex, fontWeight = FontWeight.Normal),
        titleLarge = t.titleLarge.copy(fontFamily = titleFlex, fontWeight = FontWeight.Normal),
        titleMedium = t.titleMedium.copy(fontFamily = titleFlex, fontWeight = FontWeight.Medium),
        titleSmall = t.titleSmall.copy(fontFamily = titleFlex, fontWeight = FontWeight.Medium),
        bodyLarge = t.bodyLarge.copy(fontFamily = bodyFlex, fontWeight = FontWeight.Normal),
        bodyMedium = t.bodyMedium.copy(fontFamily = bodyFlex, fontWeight = FontWeight.Normal),
        bodySmall = t.bodySmall.copy(fontFamily = bodyFlex, fontWeight = FontWeight.Normal),
        labelLarge = t.labelLarge.copy(fontFamily = bodyFlex, fontWeight = FontWeight.Medium),
        labelMedium = t.labelMedium.copy(fontFamily = bodyFlex, fontWeight = FontWeight.Medium),
        labelSmall = t.labelSmall.copy(fontFamily = bodyFlex, fontWeight = FontWeight.Medium),
    )
}

private fun typographyFor(family: String): Typography {
    if (family == "gsflex") return googleSansFlexTypography()
    val f = when (family) {
        "sans" -> FontFamily.SansSerif
        "serif" -> FontFamily.Serif
        "mono" -> FontFamily.Monospace
        else -> return Typography()
    }
    val t = Typography()
    return t.copy(
        displayLarge = t.displayLarge.copy(fontFamily = f),
        displayMedium = t.displayMedium.copy(fontFamily = f),
        displaySmall = t.displaySmall.copy(fontFamily = f),
        headlineLarge = t.headlineLarge.copy(fontFamily = f),
        headlineMedium = t.headlineMedium.copy(fontFamily = f),
        headlineSmall = t.headlineSmall.copy(fontFamily = f),
        titleLarge = t.titleLarge.copy(fontFamily = f),
        titleMedium = t.titleMedium.copy(fontFamily = f),
        titleSmall = t.titleSmall.copy(fontFamily = f),
        bodyLarge = t.bodyLarge.copy(fontFamily = f),
        bodyMedium = t.bodyMedium.copy(fontFamily = f),
        bodySmall = t.bodySmall.copy(fontFamily = f),
        labelLarge = t.labelLarge.copy(fontFamily = f),
        labelMedium = t.labelMedium.copy(fontFamily = f),
        labelSmall = t.labelSmall.copy(fontFamily = f),
    )
}

data class WallpaperPreset(val name: String, val colors: List<Color>)

val wallpaperPresets = listOf(
    WallpaperPreset("Aurora", listOf(Color(0xFF0F766E), Color(0xFF2563EB), Color(0xFF7C3AED))),
    WallpaperPreset("Atardecer", listOf(Color(0xFFF97316), Color(0xFFDB2777), Color(0xFF7C3AED))),
    WallpaperPreset("Océano", listOf(Color(0xFF0EA5E9), Color(0xFF2563EB), Color(0xFF0F172A))),
    WallpaperPreset("Bosque", listOf(Color(0xFF16A34A), Color(0xFF0D9488), Color(0xFF365314))),
    WallpaperPreset("Lavanda", listOf(Color(0xFF8B5CF6), Color(0xFFD946EF), Color(0xFFF472B6))),
    WallpaperPreset("Melocotón", listOf(Color(0xFFFB7185), Color(0xFFFDBA74), Color(0xFFFDE68A))),
    WallpaperPreset("Noche", listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF0F172A))),
    WallpaperPreset("Grafito", listOf(Color(0xFF64748B), Color(0xFF475569), Color(0xFF1E293B))),
)

val wallTints: List<Pair<Int, String>> = listOf(
    0 to "Sin tinte",
    0xFF2563EB.toInt() to "Azul",
    0xFF0D9488.toInt() to "Turquesa",
    0xFF16A34A.toInt() to "Verde",
    0xFFF59E0B.toInt() to "Ámbar",
    0xFFEA580C.toInt() to "Naranja",
    0xFFDC2626.toInt() to "Rojo",
    0xFFDB2777.toInt() to "Rosa",
    0xFF7C3AED.toInt() to "Morado",
    0xFF1E293B.toInt() to "Grafito",
    0xFFFFFFFF.toInt() to "Blanco",
)
