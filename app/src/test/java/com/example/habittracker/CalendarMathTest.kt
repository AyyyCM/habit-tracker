package com.example.habittracker

import com.example.habittracker.data.CalendarMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarMathTest {

    @Test
    fun `february has 29 days in leap years and 28 otherwise`() {
        assertEquals(29, CalendarMath.daysInMonth(2024, 2))
        assertEquals(28, CalendarMath.daysInMonth(2026, 2))
    }

    @Test
    fun `day validity respects month length`() {
        assertTrue(CalendarMath.isValidDay(2026, 2, 28))
        assertFalse(CalendarMath.isValidDay(2026, 2, 29))
        assertTrue(CalendarMath.isValidDay(2026, 1, 31))
        assertFalse(CalendarMath.isValidDay(2026, 4, 31))
    }

    @Test
    fun `epoch day round trips through LocalDate`() {
        val epochDay = CalendarMath.epochDay(2026, 11, 29)
        assertEquals(LocalDate.of(2026, 11, 29), CalendarMath.localDate(epochDay))
    }

    @Test
    fun `monday-first index matches java time for a range of months`() {
        for (month in 1..12) {
            val expected = LocalDate.of(2026, month, 1).dayOfWeek.value - DayOfWeek.MONDAY.value
            assertEquals(expected, CalendarMath.firstWeekdayIndexMondayFirst(2026, month))
        }
    }

    @Test
    fun `month grid cell count is blanks plus days`() {
        // Nov 2026 starts on a Sunday -> 6 blanks + 30 days = 36 cells (6 rows of 7 minus 6)
        assertEquals(36, CalendarMath.monthGridCells(2026, 11))
    }

    @Test
    fun `pager page mapping walks months in both directions`() {
        val anchor = YearMonth.of(2026, 11)
        assertEquals(YearMonth.of(2026, 11), CalendarMath.pageToYearMonth(anchor, 600, 600))
        assertEquals(YearMonth.of(2027, 2), CalendarMath.pageToYearMonth(anchor, 600, 603))
        assertEquals(YearMonth.of(2026, 8), CalendarMath.pageToYearMonth(anchor, 600, 597))
        assertEquals(603, CalendarMath.yearMonthToPage(anchor, 600, YearMonth.of(2027, 2)))
    }
}
