package com.kaamtrack.todo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val TealPrimary = Color(0xFF0F766E)
val TealBright = Color(0xFF14B8A6)
val TealContainerLight = Color(0xFFD6F2EE)
val TealOnContainerLight = Color(0xFF063B36)

val TealPrimaryDark = Color(0xFF5EEAD4)
val TealContainerDark = Color(0xFF134E4A)
val TealOnContainerDark = Color(0xFFCCFBF1)

val AmberAlert = Color(0xFFD97706)
val DangerRed = Color(0xFFDC2626)
val DangerSoftLight = Color(0xFFFEE2E2)
val DangerSoftDark = Color(0xFF451A1A)

val SuccessGreen = Color(0xFF15803D)
val SuccessSoftLight = Color(0xFFDCFCE7)
val SuccessSoftDark = Color(0xFF143522)

private val LightColors = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = TealOnContainerLight,
    secondary = Color(0xFF475569),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF1E293B),
    background = Color(0xFFF5F7F6),
    onBackground = Color(0xFF0F1716),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F1716),
    surfaceVariant = Color(0xFFEDF2F0),
    onSurfaceVariant = Color(0xFF4A5B57),
    outline = Color(0xFFD2DDD9),
    error = DangerRed,
    errorContainer = DangerSoftLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColors = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = Color(0xFF042F2E),
    primaryContainer = TealContainerDark,
    onPrimaryContainer = TealOnContainerDark,
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF243230),
    onSecondaryContainer = Color(0xFFE2E8F0),
    background = Color(0xFF0D1413),
    onBackground = Color(0xFFF0F5F4),
    surface = Color(0xFF16201E),
    onSurface = Color(0xFFF0F5F4),
    surfaceVariant = Color(0xFF1F2D2A),
    onSurfaceVariant = Color(0xFF9EB3AE),
    outline = Color(0xFF2D403C),
    error = Color(0xFFF87171),
    errorContainer = DangerSoftDark,
    onErrorContainer = Color(0xFFFECACA)
)

@Composable
fun KaamTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
