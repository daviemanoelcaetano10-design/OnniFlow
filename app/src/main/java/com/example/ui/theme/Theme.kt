package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.example.customization.AccentColorOption
import com.example.customization.ThemeColorFactory
import com.example.customization.ThemePreset
import com.example.customization.UserCustomization

@Composable
fun OnniFlowTheme(
    customization: UserCustomization = UserCustomization(),
    content: @Composable () -> Unit
) {
    val colorScheme: ColorScheme = ThemeColorFactory.createColorScheme(
        preset = customization.themePreset,
        accent = customization.customAccent
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    OnniFlowTheme(content = content)
}

