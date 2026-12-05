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

    // --- yearProgress: the boot progress bar's target (the whole year) ---

    private val buildHabit = com.example.habittracker.data.Habit(id = "h1", name = "Reading", dailyGoal = 10.0, tallyStep = 5)
    private val weanHabit = com.example.habittracker.data.Habit(
        id = "h2", name = "Smoking", kind = com.example.habittracker.data.HabitKind.WEAN, dailyGoal = 2.0, tallyStep = 1,
    )

    @Test
    fun `build year progress is the year's tally over the yearly target`() {
        // 2026 has 365 days; goal 10/day → yearly target 3650.
        assertEquals(0f, TallyStats.yearProgress(buildHabit, emptyMap(), today))
        // 2026 has 365 days; entries this year: 5 + 1820 = 1825 → 1825/3650 = 0.5
        val entries = mapOf(
            HabitStore.entryKey("h1", day(2026, 11, 29)) to HabitEntry("h1", day(2026, 11, 29), 5),
            HabitStore.entryKey("h1", day(2026, 1, 1)) to HabitEntry("h1", day(2026, 1, 1), 1820),
            HabitStore.entryKey("h1", day(2025, 12, 31)) to HabitEntry("h1", day(2025, 12, 31), 9999), // last year: ignored
        )
        assertEquals(0.5f, TallyStats.yearProgress(buildHabit, entries, today), 0.001f)
        // over the yearly target clamps to 1
        val over = mapOf(HabitStore.entryKey("h1", day(2026, 6, 1)) to HabitEntry("h1", day(2026, 6, 1), 99999))
        assertEquals(1f, TallyStats.yearProgress(buildHabit, over, today))
    }

    @Test
    fun `wean year progress is the share of elapsed days that are clean`() {
        // day 333 of 2026: 1 fail day out of 333 elapsed → 332/333
        assertEquals(1f, TallyStats.yearProgress(weanHabit, emptyMap(), today))
        val oneFail = mapOf(HabitStore.entryKey("h2", day(2026, 11, 29)) to HabitEntry("h2", day(2026, 11, 29), 1))
        assertEquals(332f / 333f, TallyStats.yearProgress(weanHabit, oneFail, today), 0.001f)
        // a success mark counts as clean
        val success = mapOf(HabitStore.entryKey("h2", day(2026, 11, 29)) to HabitEntry("h2", day(2026, 11, 29), 0, success = true))
        assertEquals(1f, TallyStats.yearProgress(weanHabit, success, today))
    }
}
