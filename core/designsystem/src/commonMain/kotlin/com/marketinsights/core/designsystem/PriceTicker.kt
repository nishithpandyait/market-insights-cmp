package com.marketinsights.core.designsystem

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle

/**
 * Custom layout for a rapidly changing number.
 *
 * Problem: "999.95" -> "1000.00" changes the text width, which re-lays-out the whole row and
 * makes neighbouring columns jitter at 20 updates/s.
 * Fix: tabular figures (every digit has equal width) plus a width that only ever grows,
 * so the slot is stable and the number is right-aligned inside it.
 *
 * The max width is kept in a plain IntArray, NOT in Compose state: writing state during
 * measurement would schedule another layout pass (a measure → invalidate loop).
 */
@Composable
fun PriceTicker(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
) {
    val widestSoFar = remember { IntArray(1) }
    Layout(
        modifier = modifier,
        content = { Text(text, color = color, style = style.copy(fontFeatureSettings = "tnum"), maxLines = 1) },
    ) { measurables, constraints ->
        val placeable = measurables.single().measure(constraints.copy(minWidth = 0))
        val width = maxOf(widestSoFar[0], placeable.width).coerceIn(constraints.minWidth, constraints.maxWidth)
        widestSoFar[0] = width
        layout(width, placeable.height) { placeable.place(width - placeable.width, 0) }
    }
}
