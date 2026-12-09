package com.hpl.voiceoperating.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Colour pairs the user can choose from. */
val Accents = listOf(
    Color(0xFF4F7CFF) to Color(0xFF9B5CFF),
    Color(0xFF00A98F) to Color(0xFF39C463),
    Color(0xFFFF7A45) to Color(0xFFFF3D77),
    Color(0xFFE0409A) to Color(0xFF6A5AE0)
)

@Composable
fun HplTheme(dark: Boolean, accent: Int, content: @Composable () -> Unit) {
    val (first, second) = Accents[accent.coerceIn(0, Accents.lastIndex)]
    val colors = if (dark) {
        darkColorScheme(
            primary = first, secondary = second, onPrimary = Color.White,
            primaryContainer = first.copy(alpha = 0.35f), onPrimaryContainer = Color.White,
            secondaryContainer = first.copy(alpha = 0.35f), onSecondaryContainer = Color.White,
            background = Color(0xFF070912), onBackground = Color(0xFFF1F3FF),
            surface = Color(0xFF141A30), onSurface = Color(0xFFF1F3FF),
            surfaceVariant = Color(0xFF1F2745), onSurfaceVariant = Color(0xFFAAB3D6),
            surfaceContainer = Color(0xFF10152A), surfaceContainerHigh = Color(0xFF1B2240)
        )
    } else {
        lightColorScheme(
            primary = first, secondary = second, onPrimary = Color.White,
            primaryContainer = first.copy(alpha = 0.18f), onPrimaryContainer = Color(0xFF10142A),
            secondaryContainer = first.copy(alpha = 0.18f), onSecondaryContainer = Color(0xFF10142A),
            background = Color(0xFFF5F6FC), onBackground = Color(0xFF10142A),
            surface = Color.White, onSurface = Color(0xFF10142A),
            surfaceVariant = Color(0xFFE9ECF8), onSurfaceVariant = Color(0xFF5A6282),
            surfaceContainer = Color.White, surfaceContainerHigh = Color.White
        )
    }
    MaterialTheme(
        colorScheme = colors,
        shapes = Shapes(medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(26.dp)),
        content = content
    )
}
