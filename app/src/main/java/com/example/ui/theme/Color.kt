package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Default Purple Theme
val PurplePrimary = Color(0xFF8E24AA)
val PurpleSecondary = Color(0xFFAB47BC)
val PurpleDarkBg = Color(0xFF1E1026)
val PurpleLightBg = Color(0xFFFAEFFE)

// Dark/Light defaults
val Purple80 = Color(0xFFE1BEE7)
val PurpleGrey80 = Color(0xFFD1C4E9)
val Pink80 = Color(0xFFF8BBD0)

val Purple40 = Color(0xFF7B1FA2)
val PurpleGrey40 = Color(0xFF512DA8)
val Pink40 = Color(0xFFC2185B)

// Color definitions for Theme selector
enum class AppThemeColor(val displayName: String, val primary: Color, val secondary: Color) {
    PURPLE("بنفش", Color(0xFF8E24AA), Color(0xFFAB47BC)),
    BLUE("آبی", Color(0xFF1E88E5), Color(0xFF42A5F5)),
    TEAL("سبزآبی", Color(0xFF00897B), Color(0xFF26A69A)),
    AMBER("کهربایی/نارنجی", Color(0xFFFF8F00), Color(0xFFFFB300)),
    FOREST("جنگلی", Color(0xFF2E7D32), Color(0xFF4CAF50)),
    RED("یاقوتی", Color(0xFFE53935), Color(0xFFEF5350))
}
