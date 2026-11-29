package com.example.habittracker.ui.graph

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habittracker.data.CalendarMath
import com.example.habittracker.data.CumulativeSeries
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.HabitKind
import com.example.habittracker.data.unitLabel
import com.example.habittracker.ui.theme.colorFromHex
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min

private val DotGreen = Color(0xFF16A34A)
private val StepPurple = Color(0xFF7C3AED)
private val GoalRed = Color(0xFFDC2626)
private val BufferGreen = Color(0xFF15803D)
private val ParallelYellow = Color(0xFFFACC15)
private val HorizonBlue = Color(0xFF2563EB)
private val ShadeYellow = Color(0xFFFEF08A)

private fun formatNum(v: Double): String =
    if (v == v.toLong().toDouble()) v.toLong().toString() else "%.1f".format(v)

private fun niceStep(raw: Double): Double {
    if (raw <= 0) return 1.0
    val pow = Math.pow(10.0, floor(log10(raw)))
    val f = raw / pow
    return when {
        f < 1.5 -> 1.0
        f < 3.5 -> 2.0
        f < 7.5 -> 5.0
        else -> 10.0
    } * pow
}

private val DAY_STEPS = listOf(1, 2, 7, 14, 30, 60, 90, 180, 365, 730, 1460)

/**
 * Cumulative graph page (beeminder-style): cumulative total over time as a
 * step line with a dot per logged day, a red goal line with the habit's daily
 * goal slope, faint yellow parallels, and a dashed blue "akrasia horizon"
 * [CumulativeSeries.HORIZON_DAYS] days past today. Drag to pan, +/- to zoom.
 */
@Composable
fun GraphScreen(
    habit: Habit,
    entries: Map<String, HabitEntry>,
) {
    val today = LocalDate.now().toEpochDay()
    val from = CumulativeSeries.graphStart(habit, entries)
    val to = today + CumulativeSeries.HORIZON_DAYS + 14

    val pts = remember(habit.id, entries) { CumulativeSeries.points(habit.id, entries, from, to) }
    val cumAt = remember(pts) { pts.associate { it.epochDay to it.cumulative } }
    val entryByDay = remember(habit.id, entries) {
        entries.values.filter { it.habitId == habit.id }.associateBy { it.epochDay }
    }

    var zoom by remember { mutableFloatStateOf(1f) }
    var offsetDays by remember { mutableFloatStateOf(0f) }
    var viewWidth by remember { mutableFloatStateOf(0f) }

    val habitColor = colorFromHex(habit.colorHex)
    val total = CumulativeSeries.total(entries, habit.id)
    val startCum = cumAt[from] ?: 0.0
    val todayCum = cumAt[today] ?: 0.0
    val goalToday = CumulativeSeries.goalAt(habit, from, startCum, today)
    val onTrack = CumulativeSeries.isOnTrack(habit, from, startCum, today, todayCum)

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                )
                Text(
                    "total ${formatNum(total)} ${habit.unitLabel} · goal today ${formatNum(goalToday)} · rate ${formatNum(habit.dailyGoal)}/day",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AssistChip(
                onClick = {},
                label = { Text(if (onTrack) "On track" else "Off track") },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (onTrack) DotGreen.copy(alpha = 0.18f) else GoalRed.copy(alpha = 0.18f),
                    labelColor = if (onTrack) BufferGreen else GoalRed,
                ),
            )
            IconButton(onClick = { zoom = (zoom / 1.6f).coerceAtLeast(1f); offsetDays = 0f }) {
                Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out")
            }
            IconButton(onClick = { zoom = (zoom * 1.6f).coerceAtMost(80f) }) {
                Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in")
            }
            IconButton(onClick = { zoom = 1f; offsetDays = 0f }) {
                Icon(Icons.Default.RestartAlt, contentDescription = "Reset zoom")
            }
        }

        val textMeasurer = rememberTextMeasurer()
        val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
        val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        val axisColor = MaterialTheme.colorScheme.onSurface

        Canvas(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { viewWidth = it.size.width.toFloat() }
                .pointerInput(zoom, viewWidth) {
                    detectDragGestures { change, drag ->
                        val plotW = size.width - 100.dp.toPx()
                        val pxPerDay = if (viewWidth <= 0f || plotW <= 0f) 1f else (plotW / (to - from + 1)) * zoom
                        if (pxPerDay > 0f) offsetDays += drag.x / pxPerDay
                        change.consume()
                    }
                },
        ) {
            if (viewWidth <= 0f) return@Canvas
            val w = size.width
            val h = size.height
            val mL = 56.dp.toPx()
            val mR = 48.dp.toPx()
            val mT = 36.dp.toPx()
            val mB = 46.dp.toPx()
            val plotW = w - mL - mR
            val plotH = h - mT - mB
            if (plotW <= 0 || plotH <= 0) return@Canvas

            val fitPx = plotW / (to - from + 1)
            val pxPerDay = fitPx * zoom
            val maxOffset = max(0f, (to - from + 1) - plotW / pxPerDay)
            val off = offsetDays.coerceIn(0f, maxOffset)
            val right = to - off
            val left = right - plotW / pxPerDay

            val maxCum = max(CumulativeSeries.maxCumulative(pts), CumulativeSeries.goalAt(habit, from, startCum, to))
            val yMax = max(1.0, maxCum * 1.08)

            fun X(day: Number): Float = mL + (day.toFloat() - left) * pxPerDay
            fun Y(v: Number): Float = mT + plotH - (v.toFloat() / yMax.toFloat()) * plotH

            fun label(
                text: String,
                x: Float,
                y: Float,
                color: Color = labelColor,
                sizeSp: Float = 11f,
                align: TextAlign = TextAlign.Center,
                rotation: Float = 0f,
            ) {
                val layout = textMeasurer.measure(
                    text,
                    TextStyle(fontSize = sizeSp.sp, color = color, textAlign = align),
                )
                drawIntoCanvas { canvas ->
                    canvas.save()
                    canvas.translate(x, y)
                    if (rotation != 0f) canvas.rotate(rotation)
                    val tx = when (align) {
                        TextAlign.Right -> -layout.size.width.toFloat()
                        TextAlign.Center -> -layout.size.width / 2f
                        else -> 0f
                    }
                    drawText(layout, topLeft = Offset(tx, -layout.size.height / 2f))
                    canvas.restore()
                }
            }

            // Shaded region beyond the akrasia horizon.
            val horizonDay = today + CumulativeSeries.HORIZON_DAYS
            val shadeLeft = max(X(horizonDay), mL)
            if (shadeLeft < mL + plotW) {
                drawRect(
                    color = ShadeYellow.copy(alpha = 0.35f),
                    topLeft = Offset(shadeLeft, mT),
                    size = androidx.compose.ui.geometry.Size(mL + plotW - shadeLeft, plotH),
                )
            }

            // Grid + ticks.
            val dayStep = DAY_STEPS.first { (right - left) / it <= 9 }
            val dateFmt = if (dayStep >= 60) {
                DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())
            } else {
                DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
            }
            var tick = ceil(left / dayStep) * dayStep
            while (tick <= right) {
                val x = X(tick)
                if (x in mL..(mL + plotW)) {
                    drawLine(gridColor, Offset(x, mT), Offset(x, mT + plotH), 1f)
                    val d = CalendarMath.localDate(tick.toLong()).format(dateFmt)
                    label(d, x, mT - 10.dp.toPx())
                    label(d, x, mT + plotH + 16.dp.toPx())
                }
                tick += dayStep
            }
            val yStep = niceStep(yMax / 5)
            var yv = 0.0
            while (yv <= yMax + 1e-9) {
                val y = Y(yv)
                drawLine(gridColor, Offset(mL, y), Offset(mL + plotW, y), 1f)
                label(formatNum(yv), mL - 8.dp.toPx(), y, align = TextAlign.Right)
                label(formatNum(yv), mL + plotW + 8.dp.toPx(), y, align = TextAlign.Left)
                yv += yStep
            }

            // Plot border.
            drawRect(axisColor, topLeft = Offset(mL, mT), size = androidx.compose.ui.geometry.Size(plotW, plotH), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))

            clipRect(mL, mT, mL + plotW, mT + plotH) {
                // Faint yellow parallels to the goal line.
                val slope = habit.dailyGoal
                val delta = yMax / 10
                for (k in -8..8) {
                    val v0 = startCum + k * delta
                    drawLine(
                        ParallelYellow.copy(alpha = 0.30f),
                        Offset(X(from), Y(v0 + slope * 0)),
                        Offset(X(to), Y(v0 + slope * (to - from))),
                        1.5f,
                    )
                }
                // Goal line (red) and buffer line (green).
                val goalV0 = startCum
                val goalV1 = CumulativeSeries.goalAt(habit, from, startCum, to)
                drawLine(GoalRed, Offset(X(from), Y(goalV0)), Offset(X(to), Y(goalV1)), 4f)
                val bufferOffset = (if (habit.kind == HabitKind.BUILD) -1 else 1) * yMax * 0.05
                drawLine(
                    BufferGreen,
                    Offset(X(from), Y(goalV0 + bufferOffset)),
                    Offset(X(to), Y(goalV1 + bufferOffset)),
                    3f,
                )
                // Cumulative step line.
                val path = androidx.compose.ui.graphics.Path()
                var started = false
                var prevX = 0f
                var prevY = 0f
                var d = floor(left.toDouble()) - 1.0
                val endD = ceil(right.toDouble()) + 1.0
                while (d <= endD) {
                    val day = d.coerceIn(from.toDouble(), to.toDouble()).toLong()
                    val cum = cumAt[day] ?: 0.0
                    val x = X(day)
                    val y = Y(cum)
                    if (!started) {
                        path.moveTo(x, y)
                        started = true
                    } else {
                        path.lineTo(x, prevY) // horizontal carry
                        path.lineTo(x, y)      // vertical step
                    }
                    prevX = x
                    prevY = y
                    d += 1
                }
                drawPath(path, StepPurple.copy(alpha = 0.85f), style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
                // Dot per logged day.
                for ((day, entry) in entryByDay) {
                    if (day.toFloat() < left - 1f || day.toFloat() > right + 1f) continue
                    val cum = cumAt[day] ?: 0.0
                    drawCircle(DotGreen, radius = 5.dp.toPx() / 2f * 1.4f, center = Offset(X(day), Y(cum)))
                    drawCircle(Color(0xFF14532D), radius = 5.dp.toPx() / 2f * 1.4f, center = Offset(X(day), Y(cum)), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
                }
                // Akrasia horizon: dashed vertical line + rotated label.
                val hx = X(horizonDay)
                drawLine(
                    HorizonBlue,
                    Offset(hx, mT),
                    Offset(hx, mT + plotH),
                    2.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)),
                )
                label(
                    "Akrasia Horizon",
                    min(hx + 12.dp.toPx(), mL + plotW - 10.dp.toPx()),
                    mT + 14.dp.toPx(),
                    color = HorizonBlue,
                    sizeSp = 10f,
                    align = TextAlign.Left,
                )
            }

            // Y-axis label, rotated.
            label(
                "cumulative total ${habit.unitLabel}",
                14.dp.toPx(),
                mT + plotH / 2,
                color = axisColor,
                sizeSp = 12f,
                rotation = -90f,
            )
        }
    }
}
