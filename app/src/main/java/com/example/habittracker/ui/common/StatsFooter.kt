package com.example.habittracker.ui.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.TallyStats
import com.example.habittracker.data.unitLabel
import java.time.LocalDate

private fun formatGoal(v: Double): String =
    if (v == v.toLong().toDouble()) v.toLong().toString() else "%.1f".format(v)

/**
 * The line under the calendar: the habit's daily goal plus tally sums for
 * the current week, month, year, and all time.
 */
@Composable
fun StatsFooter(habit: Habit, entries: Map<String, HabitEntry>) {
    val todayEpochDay = LocalDate.now().toEpochDay()
    val s = remember(habit.id, entries, todayEpochDay) { TallyStats.summary(habit.id, entries, todayEpochDay) }
    Text(
        text = "Goal ${formatGoal(habit.dailyGoal)} ${habit.unitLabel}/day" +
            "   ·   week ${s.week}   month ${s.month}   year ${s.year}   all time ${s.allTime} ${habit.unitLabel}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
    )
}
