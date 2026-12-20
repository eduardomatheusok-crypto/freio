package com.eduardo.freio

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Paleta preto e branco. A única cor é o verde: aparece só quando você vence. */
object C {
    val Bg = Color(0xFF0B0D12)
    val Bar = Color(0xFF11131A)
    val Card = Color(0xFF151821)
    val Line = Color(0xFF1E2230)
    val Track = Color(0xFF232734)
    val Off = Color(0xFF2A2E3A)
    val Chip = Color(0xFF2E323B)
    val Text = Color(0xFFF2F3F7)
    val Soft = Color(0xFFB7BCC8)
    val Muted = Color(0xFF9AA0AE)
    val Dim = Color(0xFF8A90A0)
    val Bright = Color(0xFFD5D8E0)
    val Green = Color(0xFF5FD39A)
    val GreenDim = Color(0xFF3C8F68)
    val GreenBtn = Color(0xFF1F8F5F)
}

@Composable
fun FreioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = C.Text,
            onPrimary = C.Bg,
            background = C.Bg,
            onBackground = C.Text,
            surface = C.Card,
            onSurface = C.Text,
            surfaceVariant = C.Card,
            onSurfaceVariant = C.Muted,
            secondaryContainer = C.Chip,
            onSecondaryContainer = C.Text,
            outline = C.Off,
        ),
        content = content,
    )
}
