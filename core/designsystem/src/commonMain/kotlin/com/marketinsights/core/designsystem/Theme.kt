package com.marketinsights.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object MarketColors {
    val Up = Color(0xFF22C55E)
    val Down = Color(0xFFEF4444)
    val Neutral = Color(0xFF94A3B8)
}

private val TradingDark = darkColorScheme(
    primary = Color(0xFF7DD3FC),
    background = Color(0xFF0B1220),
    surface = Color(0xFF111A2E),
    surfaceVariant = Color(0xFF1A2440),
)

@Composable
fun MarketTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = TradingDark, content = content)
}
