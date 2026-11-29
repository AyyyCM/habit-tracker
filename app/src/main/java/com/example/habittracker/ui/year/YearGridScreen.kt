package com.example.habittracker.ui.year

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.habittracker.data.CalendarMath
import com.example.habittracker.data.DayStatus
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.HabitStore
import com.example.habittracker.data.dayCellLabel
import com.example.habittracker.data.dayStatus
import com.example.habittracker.data.unitLabel
import com.example.habittracker.ui.common.CarrotStickFooter
import com.example.habittracker.ui.common.StatsFooter
import com.example.habittracker.ui.common.rememberPopScale
import com.example.habittracker.ui.theme.LapseRed
import com.example.habittracker.ui.theme.PartialGreen
import com.example.habittracker.ui.theme.PartialGreenText
import com.example.habittracker.ui.theme.SuccessGreen
import java.time.LocalDate

private val LABEL_COL = 40.dp
private val MIN_CELL = 13.dp
private val MAX_CELL = 30.dp

/**
 * Vertical one-page year view: months stacked Jan→Dec, all 31 day columns
 * sized to fit the screen width (no horizontal scrolling). Tap a day to tally
 * it (WEAN habits: mark it green/true). Long-press: WEAN records a red fail
 * tally; BUILD marks an untallied day as a red lapse (or untallies a
 * tallied day). Double-tap resets the day back to N/A (undo for a misclick).
 * Cells are green when the target is met, light green when done but under
 * target, red when lapsed.
 */
@Composable
fun YearGridScreen(
    habit: Habit,
    year: Int,
    entries: Map<String, HabitEntry>,
    onYearChange: (Int) -> Unit,
    onDayTap: (Long) -> Unit,
    onDayLongPress: (Long) -> Unit,
    onDayDoubleTap: (Long) -> Unit,
) {
    val today = LocalDate.now()
    val todayEpochDay = today.toEpochDay()
    val vScroll = rememberScrollState()

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        ) {
            IconButton(onClick = { onYearChange(year - 1) }) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous year")
            }
            Text(
                text = "${habit.emoji} ${habit.name}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "  (${habit.unitLabel})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = year.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = { onYearChange(year + 1) }) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Next year")
            }
        }

        BoxWithConstraints(Modifier.weight(1f)) {
            // All 31 day columns must fit: cell width derives from the available width.
            val cell = ((maxWidth - LABEL_COL) / 31).coerceIn(MIN_CELL, MAX_CELL)
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(vScroll),
            ) {
                // Day-number header row (1..31), centered on wide (landscape) screens.
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.width(LABEL_COL).height(16.dp))
                    for (d in 1..31) {
                        Text(
                            text = d.toString(),
                            modifier = Modifier.width(cell),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                // One row per month, stacked vertically.
                for (m in 1..12) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            Modifier.width(LABEL_COL).height(cell),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = CalendarMath.MONTH_LABELS[m - 1],
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        val daysInMonth = CalendarMath.daysInMonth(year, m)
                        for (d in 1..31) {
                            val valid = d <= daysInMonth
                            val epochDay = if (valid) CalendarMath.epochDay(year, m, d) else -1L
                            val entry = if (valid) entries[HabitStore.entryKey(habit.id, epochDay)] else null
                            val isToday = valid && year == today.year && m == today.monthValue && d == today.dayOfMonth
                            val status = if (valid) dayStatus(habit, epochDay, entry, todayEpochDay) else DayStatus.PENDING
                            DayCell(
                                popKey = if (valid) epochDay else "x$m$d",
                                cell = cell,
                                enabled = valid,
                                status = status,
                                label = if (valid) dayCellLabel(entry) else null,
                                entry = if (valid) entry else null,
                                isToday = isToday,
                                onTap = { onDayTap(epochDay) },
                                onLongPress = { onDayLongPress(epochDay) },
                                onDoubleTap = { onDayDoubleTap(epochDay) },
                            )
                        }
                    }
                }
            }
        }

        StatsFooter(habit, entries)
        CarrotStickFooter(habit)
    }
}

@Composable
private fun DayCell(
    popKey: Any,
    cell: Dp,
    enabled: Boolean,
    status: DayStatus,
    label: String?,
    entry: HabitEntry?,
    isToday: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onDoubleTap: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val background = when {
        !enabled -> scheme.surfaceVariant.copy(alpha = 0.35f)
        status == DayStatus.SUCCESS -> SuccessGreen
        status == DayStatus.PARTIAL -> PartialGreen
        status == DayStatus.LAPSE -> LapseRed
        else -> Color.Transparent
    }
    val animatedBackground by animateColorAsState(targetValue = background, animationSpec = tween(250))
    val textColor = when {
        !enabled -> scheme.onSurfaceVariant
        status == DayStatus.PARTIAL -> PartialGreenText
        status == DayStatus.PENDING -> scheme.onSurfaceVariant
        else -> Color.White
    }
    // Springy pop whenever this day's mark changes (tap / long-press).
    val pop = rememberPopScale(popKey, entry to status)
    val borderColor = when {
        isToday -> scheme.primary
        else -> scheme.outlineVariant
    }
    val borderWidth = if (isToday) 2.dp else 0.5.dp
    Box(
        modifier = Modifier
            .width(cell)
            .height(cell)
            .graphicsLayer(scaleX = pop, scaleY = pop)
            .border(borderWidth, borderColor)
            .background(animatedBackground)
            .pointerInput(enabled) {
                detectTapGestures(
                    onTap = { if (enabled) onTap() },
                    onLongPress = { if (enabled) onLongPress() },
                    onDoubleTap = { if (enabled) onDoubleTap() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = textColor,
            )
        }
    }
}
