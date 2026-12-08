package com.hpl.voiceoperating.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Blue = Color(0xFF4F8CFF)
val Purple = Color(0xFF9B5CFF)
val Black = Color(0xFF05060B)
val Navy = Color(0xFF111833)
val Muted = Color(0xFF9AA4C7)
val Good = Color(0xFF3DDC97)
val Bad = Color(0xFFFF6B6B)

@Composable
fun HplTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Blue, secondary = Purple, tertiary = Good,
            background = Black, onBackground = Color.White,
            surface = Navy, onSurface = Color.White,
            surfaceVariant = Color(0xFF1B2448), onSurfaceVariant = Muted,
            onPrimary = Color.White, error = Bad
        ),
        shapes = Shapes(medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp)),
        content = content
    )
}
