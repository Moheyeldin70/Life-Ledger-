package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AccentPalette
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.CornerStyle

private val OceanTealDark = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = CrimsonErrorLight
)

private val OceanTealLight = lightColorScheme(
    primary = IndigoTealPrimary,
    onPrimary = IndigoTealOnPrimary,
    primaryContainer = IndigoTealContainer,
    onPrimaryContainer = IndigoTealOnContainer,
    secondary = WarmAmberSecondary,
    onSecondary = WarmAmberOnSecondary,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = WarmAmberOnContainer,
    tertiary = SlateTertiary,
    tertiaryContainer = SlateTertiaryContainer,
    onTertiaryContainer = SlateOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = CrimsonError
)

private fun colorSchemeFor(palette: AccentPalette, isDark: Boolean): ColorScheme {
    return when (palette) {
        AccentPalette.NAVY_ORANGE -> if (isDark) {
            OceanTealDark.copy(
                primary = NavyOrangePrimaryDark,
                onPrimary = NavyOrangeOnPrimaryDark,
                primaryContainer = NavyOrangeContainerDark,
                onPrimaryContainer = NavyOrangeOnContainerDark,
                secondary = Color(0xFFFDBA74),
                onSecondary = Color(0xFF431407),
                secondaryContainer = Color(0xFF7C2D12),
                onSecondaryContainer = Color(0xFFFFEDD5),
                tertiary = Color(0xFF60A5FA),
                tertiaryContainer = Color(0xFF1E3A8A),
                onTertiaryContainer = Color(0xFFDBEAFE),
                background = NavyOrangeBgDark,
                onBackground = Color(0xFFF8FAFC),
                surface = NavyOrangeSurfaceDark,
                onSurface = Color(0xFFF8FAFC),
                surfaceContainerLowest = NavyOrangeSurfaceLowestDark,
                surfaceContainerLow = NavyOrangeSurfaceLowDark,
                surfaceContainer = NavyOrangeSurfaceContainerDark,
                surfaceContainerHigh = NavyOrangeSurfaceHighDark,
                surfaceContainerHighest = NavyOrangeSurfaceHighestDark,
                surfaceVariant = NavyOrangeSurfaceVariantDark,
                onSurfaceVariant = Color(0xFFA8B7D0),
                outline = NavyOrangeOutlineDark,
                outlineVariant = NavyOrangeOutlineVariantDark
            )
        } else {
            OceanTealLight.copy(
                primary = NavyOrangePrimaryLight,
                onPrimary = Color.White,
                primaryContainer = NavyOrangePrimaryContainerLight,
                onPrimaryContainer = NavyOrangeOnContainerLight,
                secondary = NavyOrangeSecondaryLight,
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE2E8F0),
                onSecondaryContainer = Color(0xFF0F172A),
                tertiary = Color(0xFF2563EB),
                tertiaryContainer = Color(0xFFDBEAFE),
                onTertiaryContainer = Color(0xFF1E3A8A),
                background = NavyOrangeBgLight,
                onBackground = Color(0xFF0F172A),
                surface = NavyOrangeSurfaceLowestLight,
                onSurface = Color(0xFF0F172A),
                surfaceContainerLowest = NavyOrangeSurfaceLowestLight,
                surfaceContainerLow = NavyOrangeSurfaceLowLight,
                surfaceContainer = NavyOrangeSurfaceContainerLight,
                surfaceContainerHigh = NavyOrangeSurfaceHighLight,
                surfaceContainerHighest = NavyOrangeSurfaceHighestLight,
                surfaceVariant = NavyOrangeSurfaceVariantLight,
                onSurfaceVariant = Color(0xFF475569),
                outline = NavyOrangeOutlineLight,
                outlineVariant = NavyOrangeOutlineVariantLight
            )
        }
        AccentPalette.OCEAN_TEAL -> if (isDark) OceanTealDark else OceanTealLight
        AccentPalette.EMERALD_MINT -> if (isDark) {
            OceanTealDark.copy(
                primary = Color(0xFF34D399),
                onPrimary = Color(0xFF022C22),
                primaryContainer = Color(0xFF065F46),
                onPrimaryContainer = Color(0xFFD1FAE5),
                secondary = Color(0xFF38BDF8),
                onSecondary = Color(0xFF082F49),
                secondaryContainer = Color(0xFF075985),
                onSecondaryContainer = Color(0xFFE0F2FE)
            )
        } else {
            OceanTealLight.copy(
                primary = Color(0xFF047857),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFD1FAE5),
                onPrimaryContainer = Color(0xFF064E3B),
                secondary = Color(0xFF0284C7),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE0F2FE),
                onSecondaryContainer = Color(0xFF0C4A6E)
            )
        }
        AccentPalette.ROYAL_BLUE -> if (isDark) {
            OceanTealDark.copy(
                primary = Color(0xFF60A5FA),
                onPrimary = Color(0xFF1E3A8A),
                primaryContainer = Color(0xFF1D4ED8),
                onPrimaryContainer = Color(0xFFDBEAFE),
                secondary = Color(0xFFFBBF24),
                onSecondary = Color(0xFF451A03),
                secondaryContainer = Color(0xFF78350F),
                onSecondaryContainer = Color(0xFFFEF3C7)
            )
        } else {
            OceanTealLight.copy(
                primary = Color(0xFF1D4ED8),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFDBEAFE),
                onPrimaryContainer = Color(0xFF1E3A8A),
                secondary = Color(0xFFD97706),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFFEF3C7),
                onSecondaryContainer = Color(0xFF451A03)
            )
        }
        AccentPalette.AMETHYST -> if (isDark) {
            OceanTealDark.copy(
                primary = Color(0xFFC084FC),
                onPrimary = Color(0xFF3B0764),
                primaryContainer = Color(0xFF6B21A8),
                onPrimaryContainer = Color(0xFFF3E8FF),
                secondary = Color(0xFF2DD4BF),
                onSecondary = Color(0xFF042F2E),
                secondaryContainer = Color(0xFF115E59),
                onSecondaryContainer = Color(0xFFCCFBF1)
            )
        } else {
            OceanTealLight.copy(
                primary = Color(0xFF6D28D9),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFEDE9FE),
                onPrimaryContainer = Color(0xFF4C1D95),
                secondary = Color(0xFF0D9488),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFCCFBF1),
                onSecondaryContainer = Color(0xFF134E4A)
            )
        }
        AccentPalette.WARM_AMBER -> if (isDark) {
            OceanTealDark.copy(
                primary = Color(0xFFFBBF24),
                onPrimary = Color(0xFF451A03),
                primaryContainer = Color(0xFF92400E),
                onPrimaryContainer = Color(0xFFFEF3C7),
                secondary = Color(0xFFFB923C),
                onSecondary = Color(0xFF431407),
                secondaryContainer = Color(0xFF9A3412),
                onSecondaryContainer = Color(0xFFFFEDD5)
            )
        } else {
            OceanTealLight.copy(
                primary = Color(0xFFB45309),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFEF3C7),
                onPrimaryContainer = Color(0xFF78350F),
                secondary = Color(0xFF0F766E),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFCCFBF1),
                onSecondaryContainer = Color(0xFF134E4A)
            )
        }
        AccentPalette.CRIMSON_ROSE -> if (isDark) {
            OceanTealDark.copy(
                primary = Color(0xFFFB7185),
                onPrimary = Color(0xFF4C0519),
                primaryContainer = Color(0xFF9F1239),
                onPrimaryContainer = Color(0xFFFFE4E6),
                secondary = Color(0xFFFBBF24),
                onSecondary = Color(0xFF451A03),
                secondaryContainer = Color(0xFF78350F),
                onSecondaryContainer = Color(0xFFFEF3C7)
            )
        } else {
            OceanTealLight.copy(
                primary = Color(0xFFBE123C),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFFE4E6),
                onPrimaryContainer = Color(0xFF881337),
                secondary = Color(0xFF0284C7),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE0F2FE),
                onSecondaryContainer = Color(0xFF0C4A6E)
            )
        }
    }
}

private fun shapesFor(cornerStyle: CornerStyle): Shapes = when (cornerStyle) {
    CornerStyle.SHARP -> Shapes(
        small = RoundedCornerShape(4.dp),
        medium = RoundedCornerShape(6.dp),
        large = RoundedCornerShape(8.dp)
    )
    CornerStyle.ROUNDED -> Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(22.dp)
    )
    CornerStyle.PILL -> Shapes(
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(24.dp),
        large = RoundedCornerShape(28.dp)
    )
}

@Composable
fun LifeLedgerTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    language: AppLanguage = AppLanguage.EN,
    accentPalette: AccentPalette = AccentPalette.NAVY_ORANGE,
    cornerStyle: CornerStyle = CornerStyle.ROUNDED,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = colorSchemeFor(accentPalette, isDark),
        typography = typographyFor(language),
        shapes = shapesFor(cornerStyle),
        content = content
    )
}
