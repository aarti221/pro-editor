package com.lighteditor.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.MaterialColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val LightEditorTheme: ThemeType
    get() = ThemeType(
        colorScheme = lightColorScheme(
            primary = Color(0xFF6750A4),    // Purple - Capcut inspired
            secondary = Color(0xFFC885d5),   // Light purple
            tertiary = Color(0xFF4A90E2),    // Blue
            surface = Color(0xFFFFFFFF),
            background = Color(0xFFF5F5F5),
            error = Color(0xFFCF6679),
            onPrimary = Color(0xFFFFFFFF),
            onSecondary = Color(0xFF212121),
            onTertiary = Color(0xFFFFFFFF),
            onSurface = Color(0xFF212121),
            onBackground = Color(0xFF212121),
            surfaceVariant = Color(0xFFF5F5F5),
            onSurfaceVariant = Color(0xFF757575)
        )
    )