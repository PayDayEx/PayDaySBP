package xyz.paydaywebapp.sbp.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF3F5BEA),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDFE4FF),
    onPrimaryContainer = Color(0xFF0B1B66),
    secondary = Color(0xFF7A4DDF),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBDDFF),
    onSecondaryContainer = Color(0xFF2A0B6B),
    tertiaryContainer = Color(0xFFD5F5E3),
    onTertiaryContainer = Color(0xFF0B3D24),
    background = Color(0xFFF3F4F9),
    onBackground = Color(0xFF11131A),
    surface = Color(0xFFF3F4F9),
    onSurface = Color(0xFF11131A),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFECEEF6),
    surfaceContainerHigh = Color(0xFFE6E8F1),
    surfaceContainerHighest = Color(0xFFE0E3EC),
    onSurfaceVariant = Color(0xFF4A4F60),
    outline = Color(0xFF7A7F91),
    outlineVariant = Color(0xFFD3D6E2),
    errorContainer = Color(0xFFFFE1DE),
    onErrorContainer = Color(0xFF5C0B05),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFAFBDFF),
    onPrimary = Color(0xFF0D1F78),
    primaryContainer = Color(0xFF2B40B5),
    onPrimaryContainer = Color(0xFFDFE4FF),
    secondary = Color(0xFFCDB5FF),
    onSecondary = Color(0xFF3A1590),
    secondaryContainer = Color(0xFF4F2AB0),
    onSecondaryContainer = Color(0xFFEBDDFF),
    tertiaryContainer = Color(0xFF13402A),
    onTertiaryContainer = Color(0xFFC4F0D6),
    background = Color(0xFF05060A),
    onBackground = Color(0xFFE6E8F2),
    surface = Color(0xFF05060A),
    onSurface = Color(0xFFE6E8F2),
    surfaceContainerLowest = Color(0xFF020306),
    surfaceContainerLow = Color(0xFF0E1018),
    surfaceContainer = Color(0xFF131621),
    surfaceContainerHigh = Color(0xFF1A1D2A),
    surfaceContainerHighest = Color(0xFF222635),
    onSurfaceVariant = Color(0xFFB4B8C8),
    outline = Color(0xFF6F7487),
    outlineVariant = Color(0xFF2C3040),
    errorContainer = Color(0xFF5C1610),
    onErrorContainer = Color(0xFFFFDAD5),
)

@Composable
fun PayDayTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}
