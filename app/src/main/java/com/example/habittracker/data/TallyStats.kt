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
}
