package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun CarthagicTheme(
    playerTheme: String = "Carthage Gold",
    content: @Composable () -> Unit
) {
    val themeGold = when (playerTheme) {
        "Cosmic Purple" -> Color(0xFFE040FB)
        "Ocean Teal" -> Color(0xFF00E5FF)
        "Sunset Glow" -> Color(0xFFFF9100)
        "Forest Emerald" -> Color(0xFF00E676)
        else -> Color(0xFFF3C34B)
    }

    val themeAccent = when (playerTheme) {
        "Cosmic Purple" -> Color(0xFFCE93D8)
        "Ocean Teal" -> Color(0xFF80DEEA)
        "Sunset Glow" -> Color(0xFFFFCC80)
        "Forest Emerald" -> Color(0xFFA5D6A7)
        else -> Color(0xFFFFD700)
    }

    val CarthagicColorScheme = darkColorScheme(
        primary = themeAccent,
        secondary = themeGold,
        tertiary = themeGold,
        background = CarthageBackground,
        surface = CarthageSurface,
        onPrimary = Color.Black,
        onSecondary = Color.White,
        onTertiary = Color.Black,
        onBackground = CarthageWhite,
        onSurface = CarthageWhite,
        surfaceVariant = CarthageSurfaceVariant,
        onSurfaceVariant = CarthageMuted
    )

    MaterialTheme(
        colorScheme = CarthagicColorScheme,
        typography = Typography,
        content = content
    )
}
