package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val FiveGColorScheme = darkColorScheme(
    primary = BrandOrange,
    onPrimary = BrandBlack,
    primaryContainer = BrandOrangeDeep,
    onPrimaryContainer = BrandWhite,
    secondary = BrandAmber,
    onSecondary = BrandBlack,
    secondaryContainer = BrandAmberSoft,
    onSecondaryContainer = BrandAmber,
    tertiary = BrandWhite,
    onTertiary = BrandBlack,
    background = BrandBlack,
    onBackground = BrandWhite,
    surface = BrandSurface,
    onSurface = BrandWhite,
    surfaceVariant = BrandSurfaceCard,
    onSurfaceVariant = BrandTextSecondary,
    surfaceContainerLowest = BrandBlack,
    surfaceContainerLow = BrandObsidian,
    surfaceContainer = BrandSurface,
    surfaceContainerHigh = BrandSurfaceCard,
    surfaceContainerHighest = BrandSurfaceElevated,
    outline = BrandBorderBright,
    outlineVariant = BrandBorder,
    error = BrandOrangeDeep,
    onError = BrandWhite
)

private val FiveGShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FiveGDeliveryTheme(
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = FiveGColorScheme,
        typography = AppTypography,
        shapes = FiveGShapes,
        content = content
    )
}
