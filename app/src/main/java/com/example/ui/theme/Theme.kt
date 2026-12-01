package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkForensicColorScheme = darkColorScheme(
    primary = CobaltLight,
    onPrimary = Color(0xFF041434),
    primaryContainer = CobaltContainerDark,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = CyanLight,
    onSecondary = Color(0xFF042630),
    secondaryContainer = CyanContainerDark,
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = EmeraldRiskLow,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = Color(0xFFD1FAE5),
    error = CrimsonRiskHigh,
    onError = Color(0xFF450A0A),
    errorContainer = CrimsonContainerDark,
    onErrorContainer = Color(0xFFFEE2E2),
    background = ObsidianBackground,
    onBackground = InkOnDark,
    surface = ObsidianSurface,
    onSurface = InkOnDark,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = InkMutedOnDark,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1E293B)
)

private val LightForensicColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltContainerLight,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = CyanSecondary,
    onSecondary = Color.White,
    secondaryContainer = CyanContainerLight,
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = EmeraldRiskLow,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = Color(0xFF064E3B),
    error = CrimsonRiskHigh,
    onError = Color.White,
    errorContainer = CrimsonContainerLight,
    onErrorContainer = Color(0xFF7F1D1D),
    background = IvoryBackground,
    onBackground = InkOnLight,
    surface = IvorySurface,
    onSurface = InkOnLight,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = InkMutedOnLight,
    outline = IvoryOutline,
    outlineVariant = Color(0xFFE2E8F0)
)

val AuditGuardShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AuditGuardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkForensicColorScheme else LightForensicColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AuditGuardTypography,
        shapes = AuditGuardShapes,
        content = content
    )
}
