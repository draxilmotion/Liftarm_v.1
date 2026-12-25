package com.draxilmotion.liftarm.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.ui.SettingsViewModel

val LocalLiftColors = staticCompositionLocalOf { DarkLiftColors }
val LocalLiftType = staticCompositionLocalOf { liftType(1f) }

val LocalLiftSection = staticCompositionLocalOf { LiftSection.Home }

object LiftTheme {
    val colors: LiftColors
        @Composable @ReadOnlyComposable get() = LocalLiftColors.current
    val type: LiftType
        @Composable @ReadOnlyComposable get() = LocalLiftType.current
    val section: LiftSection
        @Composable @ReadOnlyComposable get() = LocalLiftSection.current

    val accent: Color
        @Composable @ReadOnlyComposable get() = LocalLiftSection.current.fill

    val accentInk: Color
        @Composable @ReadOnlyComposable get() = LocalLiftSection.current.ink(LocalLiftColors.current.isDark)
}

object LiftShapes {
    val small = RoundedCornerShape(12.dp)
    val card = RoundedCornerShape(24.dp)
    val pill = RoundedCornerShape(percent = 50)
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun materialColors(c: LiftColors) = if (c.isDark) darkColorScheme(
    primary = LiftYellow, onPrimary = c.onAccent,
    secondary = c.text, onSecondary = c.bg,
    background = c.bg, onBackground = c.text,
    surface = c.card, onSurface = c.text,
    surfaceVariant = c.card2, onSurfaceVariant = c.muted,
    surfaceContainer = c.card, surfaceContainerHigh = c.card2, surfaceContainerHighest = c.card2,
    outline = c.muted.copy(alpha = 0.5f), outlineVariant = c.rim,
    error = c.error, onError = Color.White
) else lightColorScheme(
    primary = LiftYellow, onPrimary = c.onAccent,
    secondary = c.text, onSecondary = c.bg,
    background = c.bg, onBackground = c.text,
    surface = c.card, onSurface = c.text,
    surfaceVariant = c.card2, onSurfaceVariant = c.muted,
    surfaceContainer = c.card, surfaceContainerHigh = c.card2, surfaceContainerHighest = c.card2,
    outline = c.muted.copy(alpha = 0.5f), outlineVariant = c.rim,
    error = c.error, onError = Color.White
)

@Composable
fun LiftarmTheme(
    settingsViewModel: SettingsViewModel,
    content: @Composable () -> Unit
) {
    val multiplier = settingsViewModel.fontSizeMultiplier
    val colors = if (settingsViewModel.isDarkMode) DarkLiftColors else LightLiftColors
    val base = Typography

    val scaledTypography = androidx.compose.material3.Typography(
        bodyLarge = base.bodyLarge.copy(fontSize = base.bodyLarge.fontSize * multiplier),
        bodyMedium = base.bodyMedium.copy(fontSize = base.bodyMedium.fontSize * multiplier),
        bodySmall = base.bodySmall.copy(fontSize = base.bodySmall.fontSize * multiplier),
        titleLarge = base.titleLarge.copy(fontSize = base.titleLarge.fontSize * multiplier),
        titleMedium = base.titleMedium.copy(fontSize = base.titleMedium.fontSize * multiplier),
        titleSmall = base.titleSmall.copy(fontSize = base.titleSmall.fontSize * multiplier),
        labelLarge = base.labelLarge.copy(fontSize = base.labelLarge.fontSize * multiplier),
        labelMedium = base.labelMedium.copy(fontSize = base.labelMedium.fontSize * multiplier),
        labelSmall = base.labelSmall.copy(fontSize = base.labelSmall.fontSize * multiplier),
        headlineLarge = base.headlineLarge.copy(fontSize = base.headlineLarge.fontSize * multiplier),
        headlineMedium = base.headlineMedium.copy(fontSize = base.headlineMedium.fontSize * multiplier),
        headlineSmall = base.headlineSmall.copy(fontSize = base.headlineSmall.fontSize * multiplier),
        displayLarge = base.displayLarge, displayMedium = base.displayMedium, displaySmall = base.displaySmall
    )
    CompositionLocalProvider(
        LocalLiftColors provides colors,

        LocalLiftType provides liftType(multiplier / 0.9f)
    ) {
        MaterialTheme(colorScheme = materialColors(colors), shapes = AppShapes, typography = scaledTypography, content = content)
    }
}
