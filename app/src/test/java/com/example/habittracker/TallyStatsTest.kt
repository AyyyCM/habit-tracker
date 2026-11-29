package com.example.habittracker

import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.HabitStore
import com.example.habittracker.data.TallyStats
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class TallyStatsTest {

    // 2026-11-29 is a Sunday; the Monday-first week runs 2026-11-23 .. 2026-11-29.
    private val today = LocalDate.of(2026, 11, 29).toEpochDay()

    private fun day(y: Int, m: Int, d: Int): Long = LocalDate.of(y, m, d).toEpochDay()

    private fun store(vararg entries: Pair<Long, Int>): Map<String, HabitEntry> =
        entries.associate { (day, v) -> HabitStore.entryKey("h1", day) to HabitEntry("h1", day, v) }

    @Test
    fun `summary buckets tallies into week, month, year, and all time`() {
        val entries = store(
            day(2026, 11, 23) to 5,  // Monday of this week
            day(2026, 11, 29) to 3,  // today
            day(2026, 11, 1) to 2,   // earlier this month, not this week
            day(2026, 10, 31) to 7,  // this year, not this month
            day(2025, 12, 31) to 11, // last year
        )
        val s = TallyStats.summary("h1", entries, today)
        assertEquals(8, s.week)
        assertEquals(10, s.month)
        assertEquals(17, s.year)
        assertEquals(28, s.allTime)
    }

    @Test
    fun `week starts on Monday, not Sunday`() {
        // Sunday 2026-11-22 belongs to the week starting 2026-11-16.
        val entries = store(day(2026, 11, 22) to 4)
        val s = TallyStats.summary("h1", entries, today)
        assertEquals(0, s.week)
        assertEquals(4, s.month)
        assertEquals(4, s.year)
        assertEquals(4, s.allTime)
    }

    @Test
    fun `entries of other habits and zero-value marks are excluded from the sums`() {
        val entries = mapOf(
            HabitStore.entryKey("h1", day(2026, 11, 29)) to HabitEntry("h1", day(2026, 11, 29), 6),
            HabitStore.entryKey("h1", day(2026, 11, 28)) to HabitEntry("h1", day(2026, 11, 28), 0, lapsed = true),
            HabitStore.entryKey("h2", day(2026, 11, 29)) to HabitEntry("h2", day(2026, 11, 29), 99),
        )
        val s = TallyStats.summary("h1", entries, today)
        assertEquals(6, s.week)
        assertEquals(6, s.month)
        assertEquals(6, s.year)
        assertEquals(6, s.allTime)
    }

    @Test
    fun `empty store gives all zeros`() {
        val s = TallyStats.summary("h1", emptyMap(), today)
        assertEquals(TallyStats.Summary(0, 0, 0, 0), s)
    }
}
