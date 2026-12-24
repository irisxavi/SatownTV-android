package io.satown.tv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MobileDarkColors = darkColorScheme(
    primary = AccentPurple,
    secondary = AccentBlue,
    background = Bg,
    surface = Color(0xFF111827),
    onPrimary = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
)

@Composable
fun SatownMobileTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MobileDarkColors, content = content)
}
