package me.edu.unab.sirelambulancias.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CrueColorScheme = lightColorScheme(
    primary = CruePrimary,
    onPrimary = Color.White,
    primaryContainer = CruePrimaryContainer,
    onPrimaryContainer = Color.White,
    secondary = CrueSecondary,
    onSecondary = Color.White,
    secondaryContainer = CrueSecondaryContainer,
    onSecondaryContainer = CrueOnSecondaryContainer,
    tertiary = CrueTertiary,
    onTertiary = Color.White,
    tertiaryContainer = CrueTertiaryContainer,
    onTertiaryContainer = CrueOnTertiaryContainer,
    error = CrueError,
    onError = Color.White,
    errorContainer = CrueErrorContainer,
    onErrorContainer = CrueOnErrorContainer,
    background = CrueBackground,
    onBackground = CrueOnSurface,
    surface = CrueBackground,
    onSurface = CrueOnSurface,
    surfaceVariant = CrueSurfaceVariant,
    onSurfaceVariant = CrueOnSurfaceVariant,
    surfaceDim = CrueSurfaceDim,
    surfaceBright = CrueSurfaceContainerLowest,
    surfaceContainerLowest = CrueSurfaceContainerLowest,
    surfaceContainerLow = CrueSurfaceContainerLow,
    surfaceContainer = CrueSurfaceContainer,
    surfaceContainerHigh = CrueSurfaceContainerHigh,
    surfaceContainerHighest = CrueSurfaceContainerHighest,
    outline = CrueOutline,
    outlineVariant = CrueOutlineVariant,
    inverseSurface = CrueInverseSurface,
    inverseOnSurface = CrueInverseOnSurface,
    scrim = Color.Black,
)

/** Tema institucional CRUE Córdoba (claro, sin color dinámico para mantener la identidad visual). */
@Composable
fun SirelAmbulanciasTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CrueColorScheme,
        typography = Typography,
        content = content,
    )
}
