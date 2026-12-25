package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StickReelDarkColorScheme = darkColorScheme(
    primary = Vermilion,
    onPrimary = PaperCream,
    primaryContainer = VermilionSoft,
    onPrimaryContainer = Vermilion,
    secondary = DraftingCyan,
    onSecondary = InkVoid,
    secondaryContainer = DraftingCyanSoft,
    onSecondaryContainer = DraftingCyan,
    tertiary = SignalAmber,
    onTertiary = InkVoid,
    tertiaryContainer = SignalAmberSoft,
    onTertiaryContainer = SignalAmber,
    background = InkVoid,
    onBackground = PaperCream,
    surface = InkSurface,
    onSurface = PaperCream,
    surfaceVariant = InkCard,
    onSurfaceVariant = PaperMuted,
    surfaceContainerLowest = InkVoid,
    surfaceContainerLow = InkSurface,
    surfaceContainer = InkCard,
    surfaceContainerHigh = InkCardElevated,
    surfaceContainerHighest = InkOutline,
    outline = InkOutline,
    outlineVariant = InkOutlineSubtle,
    error = RoseError,
    onError = InkVoid,
    errorContainer = RoseErrorSoft,
    onErrorContainer = RoseError,
)

private val StickReelLightColorScheme = lightColorScheme(
    primary = Vermilion,
    onPrimary = LightPaperSurface,
    primaryContainer = Vermilion.copy(alpha = 0.14f),
    onPrimaryContainer = VermilionDark,
    secondary = DraftingCyan,
    onSecondary = LightInkText,
    secondaryContainer = DraftingCyan.copy(alpha = 0.15f),
    onSecondaryContainer = InkVoid,
    tertiary = SignalAmber,
    onTertiary = LightInkText,
    background = LightPaperBg,
    onBackground = LightInkText,
    surface = LightPaperSurface,
    onSurface = LightInkText,
    surfaceVariant = LightPaperVariant,
    onSurfaceVariant = LightInkMuted,
    outline = LightOutline,
    error = RoseError,
    onError = LightPaperSurface,
)

val StickReelShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun StickReelTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) StickReelDarkColorScheme else StickReelLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = StickReelTypography,
        shapes = StickReelShapes,
        content = content,
    )
}
