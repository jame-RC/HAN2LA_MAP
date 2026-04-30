package com.foodmap.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val FoodMapColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    surface = Surface,
    background = Background,
    onSurface = OnSurface
)

@Composable
fun FoodMapTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FoodMapColorScheme,
        content = content
    )
}
