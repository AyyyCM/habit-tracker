package com.example.habittracker.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.habittracker.ui.theme.SuccessGreen
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val SparkleGold = Color(0xFFFFD54F)

/** One sparkle particle: flies out from the bar's leading edge at [angle] and fades as [t] goes 0→1. */
private class Sparkle(val angle: Float, val maxDist: Float, val size: Float, val t: Animatable<Float, AnimationVector1D>)

/**
 * Cuphead-style boot bar: an M3 linear progress indicator that, every time the
 * app opens, shoots from the left (0) up to [progress] (progress through the
 * whole year). Whenever [progress] later improves or declines, a burst of
 * sparkles fires at the bar's leading edge.
 */
@Composable
fun ProgressShootBar(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val animated = remember { Animatable(0f) }
    val sparkles = remember { mutableStateListOf<Sparkle>() }
    val prev = remember { mutableFloatStateOf(Float.NaN) }
    val density = LocalDensity.current

    LaunchedEffect(progress) {
        val target = progress.coerceIn(0f, 1f)
        animated.animateTo(target, tween(durationMillis = 700, easing = FastOutSlowInEasing))
        if (!prev.value.isNaN() && prev.value != target) {
            // Progress moved (up or down): sparkle burst at the leading edge.
            val burst = List(14) {
                Sparkle(
                    angle = Random.nextFloat() * 2f * Math.PI.toFloat(),
                    maxDist = with(density) { (10 + Random.nextInt(14)).dp.toPx() },
                    size = with(density) { (2.5f + Random.nextFloat() * 3f).dp.toPx() },
                    t = Animatable(0f),
                )
            }
            sparkles.addAll(burst)
            burst.forEach { s ->
                launch {
                    s.t.animateTo(
                        1f,
                        tween(durationMillis = 450 + Random.nextInt(350), easing = LinearOutSlowInEasing),
                    )
                    sparkles.remove(s)
                }
            }
        }
        prev.value = target
    }

    // Read in composition so the canvas redraws while the bar/sparkles animate.
    val edge = animated.value
    val sparkleSnapshot = sparkles.map { it to it.t.value }

    Box(
        modifier
            .height(20.dp)
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
    ) {
        LinearProgressIndicator(
            progress = { animated.value },
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            color = SuccessGreen,
        )
        Canvas(Modifier.fillMaxSize()) {
            val edgeX = edge * size.width
            val cy = size.height / 2f
            for ((s, t) in sparkleSnapshot) {
                val dist = s.maxDist * t
                val cx = edgeX + cos(s.angle) * dist
                val cyy = cy + sin(s.angle) * dist * 0.5f
                val r = s.size * (1f - t) + 1f
                val alpha = 1f - t
                val path = Path().apply {
                    moveTo(cx, cyy - r)
                    lineTo(cx + r * 0.28f, cyy - r * 0.28f)
                    lineTo(cx + r, cyy)
                    lineTo(cx + r * 0.28f, cyy + r * 0.28f)
                    lineTo(cx, cyy + r)
                    lineTo(cx - r * 0.28f, cyy + r * 0.28f)
                    lineTo(cx - r, cyy)
                    lineTo(cx - r * 0.28f, cyy - r * 0.28f)
                    close()
                }
                drawPath(path, color = SparkleGold.copy(alpha = alpha))
            }
        }
    }
}
