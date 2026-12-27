package org.pianojockl.cccplayer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF38BA8),
    onPrimary = Color(0xFF3A0B14),
    primaryContainer = Color(0xFF5A1E2C),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFFA6E3A1),
    onSecondary = Color(0xFF0E2A10),
    secondaryContainer = Color(0xFF214424),
    onSecondaryContainer = Color(0xFFC8F5C2),
    tertiary = Color(0xFFFAB387),
    onTertiary = Color(0xFF3A1F00),
    tertiaryContainer = Color(0xFF5A3000),
    onTertiaryContainer = Color(0xFFFFDDB3),
    background = Color(0xFF11111B),
    onBackground = Color(0xFFCDD6F4),
    surface = Color(0xFF181825),
    onSurface = Color(0xFFCDD6F4),
    surfaceVariant = Color(0xFF313244),
    onSurfaceVariant = Color(0xFFBAC2DE),
    surfaceContainer = Color(0xFF1E1E2E),
    surfaceContainerHigh = Color(0xFF262637),
    outline = Color(0xFF9399B2),
    error = Color(0xFFF38BA8),
    onError = Color(0xFF3A0B14),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFFB4233F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9DF),
    onPrimaryContainer = Color(0xFF3F0014),
    secondary = Color(0xFF2E6B35),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFB0F2B2),
    onSecondaryContainer = Color(0xFF00210A),
    tertiary = Color(0xFF8A4F00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDDB3),
    onTertiaryContainer = Color(0xFF2D1600),
    background = Color(0xFFFDF6F6),
    onBackground = Color(0xFF201A1B),
    surface = Color(0xFFFFF8F7),
    onSurface = Color(0xFF201A1B),
    surfaceVariant = Color(0xFFF4DDE0),
    onSurfaceVariant = Color(0xFF524345),
    surfaceContainer = Color(0xFFF8ECEC),
    surfaceContainerHigh = Color(0xFFF2E6E6),
    outline = Color(0xFF857376),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
)

@Composable
fun CccPlayerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
