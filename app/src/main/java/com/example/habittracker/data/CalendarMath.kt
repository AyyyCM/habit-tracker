package com.example.habittracker.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** Pure calendar helpers shared by the year grid and the month pager. */
object CalendarMath {

    val MONTH_LABELS = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    val WEEKDAY_LABELS_MON_FIRST = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun daysInMonth(year: Int, month: Int): Int = YearMonth.of(year, month).lengthOfMonth()

    fun isValidDay(year: Int, month: Int, day: Int): Boolean =
        day in 1..daysInMonth(year, month)

    fun epochDay(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).toEpochDay()

    fun localDate(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)

    /** 0-based index of the first day of the month in a Monday-first week grid. */
    fun firstWeekdayIndexMondayFirst(year: Int, month: Int): Int =
        (LocalDate.of(year, month, 1).dayOfWeek.value - DayOfWeek.MONDAY.value) % 7

    /** Total cells (leading blanks + days) in the month grid. */
    fun monthGridCells(year: Int, month: Int): Int =
        firstWeekdayIndexMondayFirst(year, month) + daysInMonth(year, month)

    /** Map a pager page index to a YearMonth, anchored so page [anchorPage] = [anchor]. */
    fun pageToYearMonth(anchor: YearMonth, anchorPage: Int, page: Int): YearMonth =
        anchor.plusMonths((page - anchorPage).toLong())

    fun yearMonthToPage(anchor: YearMonth, anchorPage: Int, target: YearMonth): Int =
        anchorPage + java.time.temporal.ChronoUnit.MONTHS.between(anchor, target).toInt()
}
