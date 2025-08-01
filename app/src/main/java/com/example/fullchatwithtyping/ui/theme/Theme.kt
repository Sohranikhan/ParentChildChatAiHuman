package com.example.myapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.example.fullchatwithtyping.ui.theme.BackgroundColor
import com.example.fullchatwithtyping.ui.theme.Primary

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    background = BackgroundColor,
)

@Composable
fun MyAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content
    )
}