package com.example.habittracker

import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.HabitKind
import com.example.habittracker.data.HabitStore
import com.example.habittracker.data.WeekStats
import com.example.habittracker.data.weeklyTarget
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class WeekStatsTest {

    // 2026-11-25 is a Wednesday; the Monday-first week runs 2026-11-23 .. 2026-11-29.
    private val today = LocalDate.of(2026, 11, 25).toEpochDay()

    private fun day(y: Int, m: Int, d: Int): Long = LocalDate.of(y, m, d).toEpochDay()

    private fun store(vararg entries: Pair<Long, Int>): Map<String, HabitEntry> =
        entries.associate { (day, v) -> HabitStore.entryKey("h1", day) to HabitEntry("h1", day, v) }

    @Test
    fun `week starts on Monday, not Sunday`() {
        // Monday itself is its own week start.
        assertEquals(day(2026, 11, 23), WeekStats.weekStartEpochDay(day(2026, 11, 23)))
        // A Sunday belongs to the week that started the Monday before it.
        assertEquals(day(2026, 11, 23), WeekStats.weekStartEpochDay(day(2026, 11, 29)))
        assertEquals(day(2026, 11, 23), WeekStats.weekStartEpochDay(today))
        // The Sunday before belongs to the previous week.
        assertEquals(day(2026, 11, 16), WeekStats.weekStartEpochDay(day(2026, 11, 22)))
    }

    @Test
    fun `week tally sums only the current week`() {
        val entries = store(
            day(2026, 11, 23) to 5,  // Monday this week
            day(2026, 11, 25) to 3,  // today
            day(2026, 11, 22) to 100, // last week's Sunday — excluded
            day(2026, 11, 30) to 100, // next week's Monday — excluded
        )
        assertEquals(8, WeekStats.weekTally("h1", entries, today))
    }

    @Test
    fun `build progress is the week tally over the weekly target`() {
        // Explicit weekly target: 2 gym sessions a week, tally step 1.
        val gym = Habit(id = "h1", name = "Gym", weeklyGoal = 2.0, dailyGoal = 0.0, tallyStep = 1)
        assertEquals(0f, WeekStats.progress(gym, emptyMap(), today).fraction)
        val one = store(day(2026, 11, 24) to 1)
        assertEquals(0.5f, WeekStats.progress(gym, one, today).fraction, 0.001f)
        val two = store(day(2026, 11, 24) to 1, day(2026, 11, 25) to 1)
        assertEquals(1f, WeekStats.progress(gym, two, today).fraction, 0.001f)
        // Over the target clamps to 1.
        val three = store(day(2026, 11, 24) to 1, day(2026, 11, 25) to 1, day(2026, 11, 26) to 1)
        assertEquals(1f, WeekStats.progress(gym, three, today).fraction, 0.001f)
    }

    @Test
    fun `build progress falls back to daily target times seven when no weekly target`() {
        // 50 pages a week via daily goal 10 × 7 = 70... use daily 10, weekly unset → target 70.
        val reading = Habit(id = "h1", name = "Reading", dailyGoal = 10.0, tallyStep = 10)
        assertEquals(70.0, reading.weeklyTarget, 0.0001)
        val entries = store(day(2026, 11, 23) to 35)
        val p = WeekStats.progress(reading, entries, today)
        assertEquals(35, p.tally)
        assertEquals(70.0, p.target, 0.0001)
        assertEquals(0.5f, p.fraction, 0.001f)
    }

    @Test
    fun `explicit weekly target overrides the daily-times-seven fallback`() {
        val pages = Habit(id = "h1", name = "Pages", dailyGoal = 10.0, weeklyGoal = 50.0, tallyStep = 10)
        assertEquals(50.0, pages.weeklyTarget, 0.0001)
        val entries = store(day(2026, 11, 24) to 25)
        assertEquals(0.5f, WeekStats.progress(pages, entries, today).fraction, 0.001f)
    }

    @Test
    fun `entries of other habits and lapsed zero marks do not count`() {
        val gym = Habit(id = "h1", name = "Gym", weeklyGoal = 4.0, dailyGoal = 0.0, tallyStep = 1)
        val entries = mapOf(
            HabitStore.entryKey("h1", day(2026, 11, 24)) to HabitEntry("h1", day(2026, 11, 24), 2),
            HabitStore.entryKey("h1", day(2026, 11, 25)) to HabitEntry("h1", day(2026, 11, 25), 0, lapsed = true),
            HabitStore.entryKey("h2", day(2026, 11, 25)) to HabitEntry("h2", day(2026, 11, 25), 99),
        )
        val p = WeekStats.progress(gym, entries, today)
        assertEquals(2, p.tally)
        assertEquals(0.5f, p.fraction, 0.001f)
    }

    @Test
    fun `wean progress is the share of elapsed week days that are clean`() {
        // Wednesday: 3 elapsed days (Mon, Tue, Wed).
        val smoking = Habit(id = "h2", name = "Smoking", kind = HabitKind.WEAN, dailyGoal = 2.0, tallyStep = 1)
        // No marks at all: all elapsed days clean.
        assertEquals(1f, WeekStats.progress(smoking, emptyMap(), today).fraction, 0.001f)
        // One fail tally on Tuesday: 2/3 clean.
        val oneFail = mapOf(
            HabitStore.entryKey("h2", day(2026, 11, 24)) to HabitEntry("h2", day(2026, 11, 24), 1),
        )
        val p = WeekStats.progress(smoking, oneFail, today)
        assertEquals(2, p.cleanDays)
        assertEquals(3, p.elapsedDays)
        assertEquals(2f / 3f, p.fraction, 0.001f)
        // A success mark counts as clean.
        val success = mapOf(
            HabitStore.entryKey("h2", day(2026, 11, 24)) to HabitEntry("h2", day(2026, 11, 24), 0, success = true),
        )
        assertEquals(1f, WeekStats.progress(smoking, success, today).fraction, 0.001f)
    }

    @Test
    fun `wean progress on Monday counts just one elapsed day`() {
        val monday = day(2026, 11, 23)
        val smoking = Habit(id = "h2", name = "Smoking", kind = HabitKind.WEAN, tallyStep = 1)
        assertEquals(1f, WeekStats.progress(smoking, emptyMap(), monday).fraction, 0.001f)
        val fail = mapOf(HabitStore.entryKey("h2", monday) to HabitEntry("h2", monday, 1))
        val p = WeekStats.progress(smoking, fail, monday)
        assertEquals(0, p.cleanDays)
        assertEquals(1, p.elapsedDays)
        assertEquals(0f, p.fraction, 0.001f)
    }
}
