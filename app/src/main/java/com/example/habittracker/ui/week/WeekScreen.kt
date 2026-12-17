package com.example.habittracker.ui.week

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.habittracker.data.CalendarMath
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.HabitKind
import com.example.habittracker.data.WeekStats
import com.example.habittracker.data.unitLabel
import com.example.habittracker.ui.common.rememberPopScale
import com.example.habittracker.ui.theme.SuccessGreen
import com.example.habittracker.ui.theme.LapseRed
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private fun formatGoal(v: Double): String =
    if (v == v.toLong().toDouble()) v.toLong().toString() else "%.1f".format(v)

/**
 * The week page: every habit as a pill whose background fill is this week's
 * progress (Monday-first week), instead of the year-long calendar. Tap a pill
 * to add one tally to today; long-press to take one back (or record a slip on a
 * wean habit).
 */
@Composable
fun WeekScreen(
    habits: List<Habit>,
    entries: Map<String, HabitEntry>,
    onTap: (String) -> Unit,
    onLongPress: (String) -> Unit,
) {
    val today = LocalDate.now()
    val todayEpochDay = today.toEpochDay()
    val weekStart = CalendarMath.localDate(WeekStats.weekStartEpochDay(todayEpochDay))
    val weekEnd = weekStart.plusDays(6)
    val locale = Locale.getDefault()
    val short = DateTimeFormatter.ofPattern("d MMM", locale)
    val range = if (weekStart.month == weekEnd.month && weekStart.year == weekEnd.year) {
        "${weekStart.dayOfMonth} – ${weekEnd.dayOfMonth} " +
            weekEnd.month.getDisplayName(TextStyle.SHORT, locale) + " ${weekEnd.year}"
    } else {
        "${weekStart.format(short)} – ${weekEnd.format(short)} ${weekEnd.year}"
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = "This week",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "$range (Mon–Sun)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))

        if (habits.isEmpty()) {
            Text(
                text = "No habits yet — open the ☰ menu and add one.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(habits, key = { it.id }) { habit ->
                    val p = remember(habit.id, habit.weeklyGoal, habit.dailyGoal, habit.tallyStep, entries, todayEpochDay) {
                        WeekStats.progress(habit, entries, todayEpochDay)
                    }
                    WeekPill(
                        habit = habit,
                        progress = p,
                        onTap = { onTap(habit.id) },
                        onLongPress = { onLongPress(habit.id) },
                    )
                }
            }
        }

        Text(
            text = "Tap a pill to add one tally today · long-press to undo",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 2.dp),
        )
    }
}

/**
 * One weekly task: a pill with the week's progress as its background loading
 * bar — the green fill grows from the left as the week's tally approaches the
 * weekly target. Text on top: emoji, name, and "tally / target unit".
 */
@Composable
private fun WeekPill(
    habit: Habit,
    progress: WeekStats.WeekProgress,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val done = progress.fraction >= 1f
    val fillColor = if (habit.kind == HabitKind.WEAN && progress.tally > 0) {
        LapseRed.copy(alpha = 0.45f)
    } else {
        SuccessGreen.copy(alpha = if (done) 0.85f else 0.35f)
    }
    val animatedFill by animateColorAsState(targetValue = fillColor, animationSpec = tween(250))
    // Springy pop whenever this pill's weekly progress changes (a tap).
    val pop = rememberPopScale(habit.id, progress)

    val rightLabel = if (habit.kind == HabitKind.WEAN) {
        "${progress.cleanDays}/${progress.elapsedDays} clean"
    } else {
        "${progress.tally} / ${formatGoal(progress.target)} ${habit.unitLabel}"
    }

    Surface(
        shape = RoundedCornerShape(percent = 50),
        color = scheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(scaleX = pop, scaleY = pop)
            .combinedClickable(onClick = onTap, onLongClick = onLongPress),
    ) {
        Box(Modifier.fillMaxWidth()) {
            // The loading bar: a fill whose width is the week's progress fraction.
            Box(
                Modifier
                    .matchParentSize()
                    .fillMaxWidth(progress.fraction.coerceIn(0f, 1f))
                    .background(animatedFill),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Text(habit.emoji, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = rightLabel + if (done) " ✓" else "",
                    style = MaterialTheme.typography.labelLarge,
                    // Keep the count readable on top of the green fill.
                    color = if (done) Color.White else scheme.onSurface,
                    fontWeight = if (done) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}
