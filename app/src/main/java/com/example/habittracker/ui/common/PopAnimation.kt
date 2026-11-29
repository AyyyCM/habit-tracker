package com.example.habittracker.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

/**
 * Scale "pop" that plays whenever [trigger] changes for the same [dayKey] —
 * e.g. a day cell's entry/status changes after a tap or long-press. Skips the
 * animation on first composition and when the cell is reused for another day,
 * so scrolling doesn't pop every cell.
 */
@Composable
fun rememberPopScale(dayKey: Any?, trigger: Any?): Float {
    val scale = remember(dayKey) { Animatable(1f) }
    val firstRun = remember(dayKey) { mutableStateOf(true) }
    LaunchedEffect(dayKey, trigger) {
        if (firstRun.value) {
            firstRun.value = false
        } else {
            scale.snapTo(1.55f)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
            )
        }
    }
    return scale.value
}
