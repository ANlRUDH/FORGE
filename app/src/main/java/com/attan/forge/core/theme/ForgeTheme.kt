package com.attan.forge.core.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.attan.forge.R

enum class ThemeMode { OBSIDIAN, AMOLED, LIGHT, WORLD_FLAG }

@Immutable
data class ForgeColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHighlight: Color,
    val border: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val lime: Color,
    val onLime: Color,
    val pullCyan: Color,
    val pushOrange: Color,
    val legsViolet: Color,
    val restTeal: Color,
    val gold: Color,
    val danger: Color,
    val success: Color,
    val isDark: Boolean,
)

private val ObsidianPalette = ForgeColors(
    background = Color(0xFF0A0B0E),
    surface = Color(0xFF13151C),
    surfaceElevated = Color(0xFF1A1D27),
    surfaceHighlight = Color(0xFF232735),
    border = Color(0xFF282D3D),
    borderSubtle = Color(0xFF1C202B),
    textPrimary = Color(0xFFF4F6FA),
    textSecondary = Color(0xFFA0A8BC),
    textMuted = Color(0xFF667085),
    lime = Color(0xFFC8F135),
    onLime = Color(0xFF0A0C06),
    pullCyan = Color(0xFF38BDF8),
    pushOrange = Color(0xFFFB923C),
    legsViolet = Color(0xFFA78BFA),
    restTeal = Color(0xFF34D399),
    gold = Color(0xFFFBBF24),
    danger = Color(0xFFF43F5E),
    success = Color(0xFF22C55E),
    isDark = true,
)

private val AmoledPalette = ObsidianPalette.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF0A0C10),
    surfaceElevated = Color(0xFF12151D),
    surfaceHighlight = Color(0xFF1A1F2B),
    border = Color(0xFF202636),
    borderSubtle = Color(0xFF141822),
    lime = Color(0xFFCEFF3E),
)

private val LightPalette = ForgeColors(
    background = Color(0xFFF3F4F8),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEBEFF5),
    surfaceHighlight = Color(0xFFDFE5EF),
    border = Color(0xFFD0D7E4),
    borderSubtle = Color(0xFFE4E8F0),
    textPrimary = Color(0xFF0F1320),
    textSecondary = Color(0xFF475066),
    textMuted = Color(0xFF7B859B),
    lime = Color(0xFF658E00),
    onLime = Color(0xFFFFFFFF),
    pullCyan = Color(0xFF0284C7),
    pushOrange = Color(0xFFEA580C),
    legsViolet = Color(0xFF7C3AED),
    restTeal = Color(0xFF059669),
    gold = Color(0xFFD97706),
    danger = Color(0xFFE11D48),
    success = Color(0xFF16A34A),
    isDark = false,
)

val LocalForgeColors = staticCompositionLocalOf { ObsidianPalette }

object ForgeTheme {
    val colors: ForgeColors
        @Composable get() = LocalForgeColors.current
}

val OutfitFamily = FontFamily(
    Font(R.font.outfit_500, weight = FontWeight.Medium),
    Font(R.font.outfit_600, weight = FontWeight.SemiBold),
    Font(R.font.outfit_700, weight = FontWeight.Bold),
    Font(R.font.outfit_800, weight = FontWeight.ExtraBold),
)

val PlusJakartaFamily = FontFamily(
    Font(R.font.jakarta_400, weight = FontWeight.Normal),
    Font(R.font.jakarta_500, weight = FontWeight.Medium),
    Font(R.font.jakarta_600, weight = FontWeight.SemiBold),
    Font(R.font.jakarta_700, weight = FontWeight.Bold),
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jbmono_500, weight = FontWeight.Medium),
    Font(R.font.jbmono_600, weight = FontWeight.SemiBold),
    Font(R.font.jbmono_700, weight = FontWeight.Bold),
)

private val ForgeTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1.0).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.5.sp,
    ),
)

private val ForgeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private fun buildWorldFlagPalette(flagColors: Triple<Color, Color, Color>?): ForgeColors {
    val c1 = flagColors?.first ?: Color(0xFFFF9933)
    val c2 = flagColors?.second ?: Color(0xFFFFFFFF)
    val c3 = flagColors?.third ?: Color(0xFF138808)
    // Pick a vibrant, non-grayish flag color lifted for crisp dark-UI contrast
    val candidates = listOf(c1, c3, c2).filter { it.luminance() in 0.08f..0.88f }
    val rawAccent = candidates.firstOrNull() ?: Color(0xFFCEFF3E)
    val brightAccent = if (rawAccent.luminance() < 0.38f) lerp(rawAccent, Color.White, 0.38f) else rawAccent
    val tintSurface = lerp(Color(0xFF0A0C12), rawAccent, 0.10f).copy(alpha = 0.88f)
    val tintElevated = lerp(Color(0xFF141822), c3, 0.10f).copy(alpha = 0.90f)
    return AmoledPalette.copy(
        background = Color.Transparent, // lets WavingFlagBackground breathe through!
        surface = tintSurface,
        surfaceElevated = tintElevated,
        surfaceHighlight = lerp(Color(0xFF1F2433), brightAccent, 0.14f),
        border = lerp(Color(0xFF283044), brightAccent, 0.28f),
        borderSubtle = lerp(Color(0xFF181E2B), rawAccent, 0.16f),
        lime = brightAccent,
        onLime = if (brightAccent.luminance() > 0.45f) Color(0xFF06080A) else Color.White,
    )
}

@Composable
fun ForgeTheme(
    themeMode: ThemeMode = ThemeMode.AMOLED,
    flagColors: Triple<Color, Color, Color>? = null,
    content: @Composable () -> Unit,
) {
    val palette = when (themeMode) {
        ThemeMode.OBSIDIAN -> ObsidianPalette
        ThemeMode.AMOLED -> AmoledPalette
        ThemeMode.LIGHT -> LightPalette
        ThemeMode.WORLD_FLAG -> buildWorldFlagPalette(flagColors)
    }

    val materialScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.lime,
            onPrimary = palette.onLime,
            secondary = palette.pullCyan,
            tertiary = palette.pushOrange,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.danger,
        )
    } else {
        lightColorScheme(
            primary = palette.lime,
            onPrimary = palette.onLime,
            secondary = palette.pullCyan,
            tertiary = palette.pushOrange,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.danger,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !palette.isDark
            insetsController.isAppearanceLightNavigationBars = !palette.isDark
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.Transparent.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = Color.Transparent.toArgb()
        }
    }

    CompositionLocalProvider(LocalForgeColors provides palette) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = ForgeTypography,
            shapes = ForgeShapes,
            content = content,
        )
    }
}

fun splitAccentColor(splitKey: String, colors: ForgeColors): Color = when (splitKey.uppercase()) {
    "PULL" -> colors.pullCyan
    "PUSH" -> colors.pushOrange
    "LEGS" -> colors.legsViolet
    "REST" -> colors.restTeal
    else -> colors.lime
}
