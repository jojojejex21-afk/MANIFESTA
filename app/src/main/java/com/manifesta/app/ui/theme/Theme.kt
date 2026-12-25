package com.manifesta.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Dark mode ditunda (keputusan produk): tema selalu terang.
private val ManifestaColorScheme = lightColorScheme(
    primary = LavenderDeep,
    onPrimary = White,
    primaryContainer = LavenderSoft,
    onPrimaryContainer = Ink,
    secondary = Lavender,
    onSecondary = Ink,
    secondaryContainer = BeigeDark,
    onSecondaryContainer = Ink,
    background = Beige,
    onBackground = Ink,
    surface = White,
    onSurface = Ink,
    surfaceVariant = BeigeDark,
    onSurfaceVariant = InkSoft,
    outline = Lavender,
    // Mencegah kartu ternoda warna primer saat diberi elevasi (tampilan lebih bersih).
    surfaceTint = Color.Transparent
)

private val ManifestaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun ManifestaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ManifestaColorScheme,
        typography = ManifestaTypography,
        shapes = ManifestaShapes,
        content = content
    )
}
