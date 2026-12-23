package com.example.mob1.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private fun AppColors.toMaterial() =
    if (isDark) darkColorScheme(
        primary = primary, onPrimary = onPrimary,
        background = background, onBackground = textPrimary,
        surface = surface, onSurface = textPrimary,
        surfaceVariant = surfaceAlt, onSurfaceVariant = textSecondary,
        outline = border, error = danger
    ) else lightColorScheme(
        primary = primary, onPrimary = onPrimary,
        background = background, onBackground = textPrimary,
        surface = surface, onSurface = textPrimary,
        surfaceVariant = surfaceAlt, onSurfaceVariant = textSecondary,
        outline = border, error = danger
    )

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

/** Access design tokens: `MaterialTheme.app.primary` */
val MaterialTheme.app: AppColors
    @Composable get() = LocalAppColors.current

@Composable
fun MOB1Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkAppColors else LightAppColors
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toMaterial(),
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
