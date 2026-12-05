package com.example.habittracker.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/**
 * Pure tally sums for the footer under the calendar: how much was logged in
 * the current week (Monday-first), month, year, and all time.
 */
object TallyStats {

    data class Summary(val week: Int, val month: Int, val year: Int, val allTime: Int)

    /** Sum of one habit's tally values within [fromEpochDay, toEpochDay]. */
    private fun sumInRange(habitId: String, entries: Map<String, HabitEntry>, fromEpochDay: Long, toEpochDay: Long): Int =
        entries.values
            .filter { it.habitId == habitId && it.epochDay in fromEpochDay..toEpochDay }
            .sumOf { it.value }

    fun summary(habitId: String, entries: Map<String, HabitEntry>, todayEpochDay: Long): Summary {
        val today = LocalDate.ofEpochDay(todayEpochDay)
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
        val month = YearMonth.from(today)
        val year = Year.from(today)
        return Summary(
            week = sumInRange(habitId, entries, weekStart, todayEpochDay),
            month = sumInRange(
                habitId, entries,
                month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay(),
            ),
            year = sumInRange(
                habitId, entries,
                year.atDay(1).toEpochDay(), year.atDay(year.length()).toEpochDay(),
            ),
            allTime = sumInRange(habitId, entries, Long.MIN_VALUE, Long.MAX_VALUE),
        )
    }

    /**
     * Progress through the whole year, 0..1 — drives the boot progress bar.
     * BUILD: the year's tally over the yearly target ([Habit.dailyGoal] × days in
     * the year). WEAN: the share of elapsed days this year that are clean (no
     * fail tally).
     */
    fun yearProgress(habit: Habit, entries: Map<String, HabitEntry>, todayEpochDay: Long): Float {
        val today = LocalDate.ofEpochDay(todayEpochDay)
        val year = Year.from(today)
        val yearStart = year.atDay(1).toEpochDay()
        val yearEnd = year.atDay(year.length()).toEpochDay()
        val yearEntries = entries.values.filter { it.habitId == habit.id && it.epochDay in yearStart..yearEnd }
        return if (habit.kind == HabitKind.WEAN) {
            val elapsedDays = todayEpochDay - yearStart + 1
            val failDays = yearEntries.count { !it.success }
            (1f - failDays.toFloat() / elapsedDays).coerceIn(0f, 1f)
        } else {
            if (habit.dailyGoal <= 0) return 1f
            val total = yearEntries.sumOf { it.value }
            (total.toDouble() / (habit.dailyGoal * year.length())).toFloat().coerceIn(0f, 1f)
        }
    }
}
