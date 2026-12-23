package com.openjarvis.ui.theme

import androidx.compose.ui.graphics.Color

object VoidColor {
    val Void950 = Color(0xFF0A0A0F)
    val Void900 = Color(0xFF111118)
    val Void800 = Color(0xFF181820)
    val Void700 = Color(0xFF24242F)
    val Void600 = Color(0xFF34343F)
    val Violet = Color(0xFF9B59B6)
    val VioletDim = Violet.copy(alpha = 0.35f)
    val Cyan = Color(0xFF4DD4E7)
    val Green = Color(0xFF4CAF50)
    val Red = Color(0xFFEF5350)
    val Amber = Color(0xFFFFB74D)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFFB5B5C0)
    val TextDisabled = Color(0xFF777784)
    val BorderSubtle = Color(0x22FFFFFF)
    val BorderGlow = Violet.copy(alpha = 0.55f)
}


@androidx.compose.runtime.Composable
fun OpenJarvisTheme(content: @androidx.compose.runtime.Composable () -> Unit) {
    androidx.compose.material3.MaterialTheme(
        colorScheme = androidx.compose.material3.darkColorScheme(
            primary = VoidColor.Violet,
            secondary = VoidColor.Cyan,
            background = VoidColor.Void950,
            surface = VoidColor.Void900
        ),
        content = content
    )
}
