package com.trippool.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

// The app's colours and text styles are all here, so they are easy to change.
private val Colors = lightColorScheme(
    primary = Color(0xFF1F5C46),
    onPrimary = Color.White,
    background = Color(0xFFFAF8F4),
    onBackground = Color(0xFF1E1D1A),
    surface = Color(0xFFFAF8F4),
    onSurface = Color(0xFF1E1D1A),
    onSurfaceVariant = Color(0xFF66625A),
    outline = Color(0xFFBEB8AC),
    outlineVariant = Color(0xFFE4DFD5),
)

private val Base = Typography()

private val AppType = Base.copy(
    // A serif font for headings only. Everything else stays easy to read.
    headlineLarge = Base.headlineLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold),
    titleLarge = Base.titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold),
)

@Composable
fun TripPoolStyle(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = AppType, content = content)
}
