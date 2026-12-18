package com.albertodavalos.showstream.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val Night = darkColorScheme(
    primary = Mint, onPrimary = Ink, background = Ink, onBackground = Paper,
    surface = Ink, onSurface = Paper
)
private val Day = lightColorScheme(
    primary = Lagoon, onPrimary = Paper, background = Paper, onBackground = Ink,
    surface = Paper, onSurface = Ink
)
private val ShowShapes = Shapes(medium = RoundedCornerShape(16.dp))

@Composable
fun ShowStreamTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) Night else Day,
        typography = Typography,
        shapes = ShowShapes,
        content = content
    )
}
