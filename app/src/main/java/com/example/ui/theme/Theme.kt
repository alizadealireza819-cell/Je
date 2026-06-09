package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    appThemeColor: AppThemeColor = AppThemeColor.PURPLE,
    content: @Composable () -> Unit,
) {
    val primaryColor = appThemeColor.primary
    val secondaryColor = appThemeColor.secondary

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primaryColor,
            secondary = secondaryColor,
            background = Color(0xFF121212),
            surface = Color(0xFF1E1E1E),
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = Color(0xFFEEEEEE),
            onSurface = Color(0xFFEEEEEE),
            surfaceVariant = Color(0xFF2C2C2C),
            onSurfaceVariant = Color(0xFFCCCCCC)
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            secondary = secondaryColor,
            background = Color(0xFFF9F9F9),
            surface = Color(0xFFFFFFFF),
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = Color(0xFF121212),
            onSurface = Color(0xFF121212),
            surfaceVariant = Color(0xFFF1F1F1),
            onSurfaceVariant = Color(0xFF444444)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
