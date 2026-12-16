package com.example.habittracker.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Pure week-scoped sums for the week page: how much of a habit was logged in
 * the current Monday-first week, and the 0..1 progress of the week's pills.
 */
object WeekStats {

    data class WeekProgress(
        /** Units tallied this week (BUILD) or slips logged (WEAN). */
        val tally: Int,
        /** The week's goal — [weeklyTarget] for BUILD, elapsed days for WEAN. */
        val target: Double,
        /** 0..1 fill of the pill's background bar. */
        val fraction: Float,
        /** WEAN only: days so far this week without a fail tally. */
        val cleanDays: Int,
        /** WEAN only: days elapsed so far this week (week start .. today). */
        val elapsedDays: Int,
    )

    /** Monday of the week containing [todayEpochDay] (Monday-first week). */
    fun weekStartEpochDay(todayEpochDay: Long): Long =
        LocalDate.ofEpochDay(todayEpochDay)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .toEpochDay()

    /** Sum of one habit's tally values within the current Monday-first week. */
    fun weekTally(habitId: String, entries: Map<String, HabitEntry>, todayEpochDay: Long): Int {
        val start = weekStartEpochDay(todayEpochDay)
        return entries.values
            .filter { it.habitId == habitId && it.epochDay in start..start + 6 }
            .sumOf { it.value }
    }

    /**
     * Progress through the current week, 0..1 — drives the week page pills and,
     * on the week page, the boot progress bar.
     * BUILD: the week's tally over the [weeklyTarget].
     * WEAN: the share of elapsed days this week that are clean (no fail tally).
     */
    fun progress(habit: Habit, entries: Map<String, HabitEntry>, todayEpochDay: Long): WeekProgress {
        val start = weekStartEpochDay(todayEpochDay)
        val weekEntries = entries.values.filter { it.habitId == habit.id && it.epochDay in start..start + 6 }
        return if (habit.kind == HabitKind.WEAN) {
            val elapsed = (todayEpochDay - start + 1).toInt()
            val failDays = weekEntries.count { !it.success }
            val clean = (elapsed - failDays).coerceAtLeast(0)
            WeekProgress(
                tally = weekEntries.sumOf { it.value },
                target = elapsed.toDouble(),
                fraction = (clean.toFloat() / elapsed).coerceIn(0f, 1f),
                cleanDays = clean,
                elapsedDays = elapsed,
            )
        } else {
            val tally = weekEntries.sumOf { it.value }
            val target = habit.weeklyTarget
            WeekProgress(
                tally = tally,
                target = target,
                fraction = if (target <= 0) 1f else (tally.toDouble() / target).toFloat().coerceIn(0f, 1f),
                cleanDays = 0,
                elapsedDays = 0,
            )
        }
    }
}
