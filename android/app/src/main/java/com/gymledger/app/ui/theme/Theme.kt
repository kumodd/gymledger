package com.gymledger.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.gymledger.app.domain.model.AppTheme
import com.gymledger.app.domain.model.ThemePalette

data class GymLedgerColors(
    val completedSetSurface: Color,
    val completedSetAccent: Color,
    val warmupAmber: Color,
    val skippedGray: Color,
    val prGold: Color,
    val dangerRed: Color,
    val surfaceElevated: Color,
    val cardBorder: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val demoStudioBg: Color,
    val demoStudioGrid: Color,
    val isDark: Boolean
)

data class ThemeBundle(
    val palette: ThemePalette,
    val colorScheme: ColorScheme,
    val gymColors: GymLedgerColors
)

private val ObsidianElectricScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF042233),
    primaryContainer = Color(0xFF0D3A58),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF022C22),
    secondaryContainer = Color(0xFF14382C),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF2B1C00),
    background = Color(0xFF0B1016),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF131B24),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1C2735),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF2A384A),
    error = Color(0xFFF87171),
    onError = Color(0xFF3B0909)
)

private val ObsidianElectricGym = GymLedgerColors(
    completedSetSurface = Color(0xFF143528),
    completedSetAccent = Color(0xFF34D399),
    warmupAmber = Color(0xFFF59E0B),
    skippedGray = Color(0xFF64748B),
    prGold = Color(0xFFFBBF24),
    dangerRed = Color(0xFFEF4444),
    surfaceElevated = Color(0xFF1A2533),
    cardBorder = Color(0xFF243244),
    heroGradientStart = Color(0xFF0D3B5E),
    heroGradientEnd = Color(0xFF102A3A),
    demoStudioBg = Color(0xFF0E1621),
    demoStudioGrid = Color(0xFF1C2C40),
    isDark = true
)

private val CarbonEmeraldScheme = darkColorScheme(
    primary = Color(0xFF10B981),
    onPrimary = Color(0xFF02241A),
    primaryContainer = Color(0xFF0A3A2B),
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF103734),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFFACC15),
    onTertiary = Color(0xFF282000),
    background = Color(0xFF050807),
    onBackground = Color(0xFFECFDF5),
    surface = Color(0xFF0E1412),
    onSurface = Color(0xFFECFDF5),
    surfaceVariant = Color(0xFF17221E),
    onSurfaceVariant = Color(0xFF8AA39B),
    outline = Color(0xFF243630),
    error = Color(0xFFFB7185),
    onError = Color(0xFF3B0812)
)

private val CarbonEmeraldGym = GymLedgerColors(
    completedSetSurface = Color(0xFF0D3326),
    completedSetAccent = Color(0xFF34D399),
    warmupAmber = Color(0xFFF59E0B),
    skippedGray = Color(0xFF6B7F79),
    prGold = Color(0xFFFACC15),
    dangerRed = Color(0xFFFB7185),
    surfaceElevated = Color(0xFF141E1B),
    cardBorder = Color(0xFF1E2F29),
    heroGradientStart = Color(0xFF0A3B2B),
    heroGradientEnd = Color(0xFF0D2322),
    demoStudioBg = Color(0xFF09120F),
    demoStudioGrid = Color(0xFF162922),
    isDark = true
)

private val IronForgeScheme = darkColorScheme(
    primary = Color(0xFFFB7148),
    onPrimary = Color(0xFF2C0D03),
    primaryContainer = Color(0xFF4D1F11),
    onPrimaryContainer = Color(0xFFFFE4DA),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF2B1C00),
    secondaryContainer = Color(0xFF3A2B0D),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF052030),
    background = Color(0xFF100C0B),
    onBackground = Color(0xFFF7F0EC),
    surface = Color(0xFF1A1412),
    onSurface = Color(0xFFF7F0EC),
    surfaceVariant = Color(0xFF261D1A),
    onSurfaceVariant = Color(0xFFB39D95),
    outline = Color(0xFF3D2E29),
    error = Color(0xFFFF5F5F),
    onError = Color(0xFF3B0909)
)

private val IronForgeGym = GymLedgerColors(
    completedSetSurface = Color(0xFF2C2612),
    completedSetAccent = Color(0xFFFBBF24),
    warmupAmber = Color(0xFFFB923C),
    skippedGray = Color(0xFF7A6D68),
    prGold = Color(0xFFFDE047),
    dangerRed = Color(0xFFEF4444),
    surfaceElevated = Color(0xFF241B18),
    cardBorder = Color(0xFF362823),
    heroGradientStart = Color(0xFF562011),
    heroGradientEnd = Color(0xFF2A1512),
    demoStudioBg = Color(0xFF140E0C),
    demoStudioGrid = Color(0xFF2A1E1A),
    isDark = true
)

private val HyperVioletScheme = darkColorScheme(
    primary = Color(0xFFA78BFA),
    onPrimary = Color(0xFF1E0E45),
    primaryContainer = Color(0xFF2E1E5E),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF04262E),
    secondaryContainer = Color(0xFF103442),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = Color(0xFFF472B6),
    onTertiary = Color(0xFF380923),
    background = Color(0xFF0D0B18),
    onBackground = Color(0xFFF3F0FF),
    surface = Color(0xFF161329),
    onSurface = Color(0xFFF3F0FF),
    surfaceVariant = Color(0xFF221D3D),
    onSurfaceVariant = Color(0xFFA69CC4),
    outline = Color(0xFF352E5A),
    error = Color(0xFFFB7185),
    onError = Color(0xFF3A0912)
)

private val HyperVioletGym = GymLedgerColors(
    completedSetSurface = Color(0xFF142E38),
    completedSetAccent = Color(0xFF22D3EE),
    warmupAmber = Color(0xFFFBBF24),
    skippedGray = Color(0xFF726B8A),
    prGold = Color(0xFFFDE047),
    dangerRed = Color(0xFFFB7185),
    surfaceElevated = Color(0xFF1E1938),
    cardBorder = Color(0xFF2E2752),
    heroGradientStart = Color(0xFF38206E),
    heroGradientEnd = Color(0xFF182442),
    demoStudioBg = Color(0xFF100D20),
    demoStudioGrid = Color(0xFF221C3F),
    isDark = true
)

private val DaylightSlateScheme = lightColorScheme(
    primary = Color(0xFF0369A1),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF082F49),
    secondary = Color(0xFF047857),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFFB45309),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF4F7FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE6ECF4),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

private val DaylightSlateGym = GymLedgerColors(
    completedSetSurface = Color(0xFFDCFCE7),
    completedSetAccent = Color(0xFF059669),
    warmupAmber = Color(0xFFD97706),
    skippedGray = Color(0xFF64748B),
    prGold = Color(0xFFB45309),
    dangerRed = Color(0xFFDC2626),
    surfaceElevated = Color(0xFFEDF2F7),
    cardBorder = Color(0xFFD8E1EC),
    heroGradientStart = Color(0xFFDBEAFE),
    heroGradientEnd = Color(0xFFE0F2FE),
    demoStudioBg = Color(0xFF0F172A),
    demoStudioGrid = Color(0xFF1E293B),
    isDark = false
)

private val WarmSandScheme = lightColorScheme(
    primary = Color(0xFFC2410C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFEDD5),
    onPrimaryContainer = Color(0xFF431407),
    secondary = Color(0xFF3F6212),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECFCCB),
    onSecondaryContainer = Color(0xFF1A2E05),
    tertiary = Color(0xFFA16207),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFAF6F0),
    onBackground = Color(0xFF231B14),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF231B14),
    surfaceVariant = Color(0xFFEFE7DC),
    onSurfaceVariant = Color(0xFF665649),
    outline = Color(0xFFD8CCC0),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF)
)

private val WarmSandGym = GymLedgerColors(
    completedSetSurface = Color(0xFFECFCCB),
    completedSetAccent = Color(0xFF4D7C0F),
    warmupAmber = Color(0xFFB45309),
    skippedGray = Color(0xFF78716C),
    prGold = Color(0xFFA16207),
    dangerRed = Color(0xFFB91C1C),
    surfaceElevated = Color(0xFFF3ECE2),
    cardBorder = Color(0xFFE1D6C8),
    heroGradientStart = Color(0xFFFFE4C4),
    heroGradientEnd = Color(0xFFFAF0E1),
    demoStudioBg = Color(0xFF231B14),
    demoStudioGrid = Color(0xFF382C22),
    isDark = false
)

val AllThemeBundles: List<ThemeBundle> = listOf(
    ThemeBundle(ThemePalette.DAYLIGHT_SLATE, DaylightSlateScheme, DaylightSlateGym),
    ThemeBundle(ThemePalette.OBSIDIAN_ELECTRIC, ObsidianElectricScheme, ObsidianElectricGym),
    ThemeBundle(ThemePalette.CRIMSON_IRON, IronForgeScheme, IronForgeGym),
    ThemeBundle(ThemePalette.MIDNIGHT_EMERALD, CarbonEmeraldScheme, CarbonEmeraldGym),
    ThemeBundle(ThemePalette.ROYAL_AMETHYST, HyperVioletScheme, HyperVioletGym),
    ThemeBundle(ThemePalette.WARM_SAND, WarmSandScheme, WarmSandGym)
)

fun themeBundleFor(palette: ThemePalette): ThemeBundle =
    AllThemeBundles.firstOrNull { it.palette == palette } ?: AllThemeBundles.first()

val LocalGymColors = staticCompositionLocalOf { DaylightSlateGym }

@Composable
fun GymLedgerTheme(
    appTheme: AppTheme = AppTheme.LIGHT,
    themePalette: ThemePalette = ThemePalette.DAYLIGHT_SLATE,
    content: @Composable () -> Unit
) {
    val selected = themeBundleFor(themePalette)
    val resolved = when (appTheme) {
        AppTheme.SYSTEM -> {
            val sysDark = isSystemInDarkTheme()
            if (selected.palette.isDark == sysDark) selected
            else if (sysDark) themeBundleFor(ThemePalette.OBSIDIAN_ELECTRIC)
            else themeBundleFor(ThemePalette.DAYLIGHT_SLATE)
        }
        AppTheme.DARK -> if (selected.palette.isDark) selected else themeBundleFor(ThemePalette.OBSIDIAN_ELECTRIC)
        AppTheme.LIGHT -> if (!selected.palette.isDark) selected else themeBundleFor(ThemePalette.DAYLIGHT_SLATE)
    }

    CompositionLocalProvider(LocalGymColors provides resolved.gymColors) {
        MaterialTheme(
            colorScheme = resolved.colorScheme,
            typography = GymLedgerTypography,
            content = content
        )
    }
}
