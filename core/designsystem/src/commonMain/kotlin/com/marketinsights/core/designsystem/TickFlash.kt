package com.marketinsights.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color

@Stable
class TickFlashState internal constructor() {
    internal val intensity = Animatable(0f)
    internal var up by mutableStateOf(true)
}

/** Starts a short green/red flash whenever [value] changes. */
@Composable
fun rememberTickFlash(value: Long): TickFlashState {
    val state = remember { TickFlashState() }
    val previous = remember { longArrayOf(value) } // not state: reading it must not trigger recomposition
    LaunchedEffect(value) {
        val before = previous[0]
        previous[0] = value
        if (before == value) return@LaunchedEffect
        state.up = value > before
        state.intensity.snapTo(1f)
        state.intensity.animateTo(0f, tween(durationMillis = 450))
    }
    return state
}

/**
 * The animated value is read ONLY inside drawBehind, i.e. in the draw phase.
 * Each animation frame therefore skips composition and layout entirely and just re-draws
 * one rectangle. Passing the animated colour as a parameter instead would recompose the
 * row ~27 times per flash.
 */
fun Modifier.tickFlash(state: TickFlashState, up: Color = MarketColors.Up, down: Color = MarketColors.Down): Modifier =
    drawBehind {
        val intensity = state.intensity.value
        if (intensity > 0f) drawRect(color = if (state.up) up else down, alpha = 0.28f * intensity)
    }
