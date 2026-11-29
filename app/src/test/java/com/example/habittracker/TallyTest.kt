package com.example.habittracker

import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.HabitKind
import com.example.habittracker.data.HabitStore
import com.example.habittracker.data.HabitUnit
import com.example.habittracker.data.Tally
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TallyTest {

    private val buildHabit = Habit(id = "h1", name = "Meditation", unit = HabitUnit.MINUTES, tallyStep = 10)
    private val weanHabit = Habit(id = "h2", name = "Smoking", kind = HabitKind.WEAN, tallyStep = 1)

    private fun store(habit: Habit, vararg entries: Pair<Long, HabitEntry>): HabitStore =
        HabitStore(
            habits = listOf(habit),
            entries = entries.associate { (day, e) -> HabitStore.entryKey(habit.id, day) to e },
        )

    private fun entry(habitId: String, day: Long, value: Int, success: Boolean = false, lapsed: Boolean = false) =
        HabitEntry(habitId = habitId, epochDay = day, value = value, success = success, lapsed = lapsed)

    // --- BUILD habit: tap tallies up, long-press tallies down ---

    @Test
    fun `build tap creates an entry with one step on an empty day`() {
        val out = Tally.tap(store(buildHabit), "h1", 20_000L)
        assertEquals(10, out.entryFor("h1", 20_000L)?.value)
    }

    @Test
    fun `build tap accumulates steps on repeated taps`() {
        var s = store(buildHabit)
        repeat(3) { s = Tally.tap(s, "h1", 20_000L) }
        assertEquals(30, s.entryFor("h1", 20_000L)?.value)
    }

    @Test
    fun `build long-press subtracts one step and removes the entry at zero`() {
        var s = store(buildHabit, 20_000L to entry("h1", 20_000L, 20))
        s = Tally.longPress(s, "h1", 20_000L)
        assertEquals(10, s.entryFor("h1", 20_000L)?.value)
        s = Tally.longPress(s, "h1", 20_000L)
        assertNull(s.entryFor("h1", 20_000L))
    }

    @Test
    fun `build long-press on an untallied day marks a red lapse`() {
        val out = Tally.longPress(store(buildHabit), "h1", 20_000L)
        val e = out.entryFor("h1", 20_000L)
        assertTrue(e?.lapsed == true)
        assertEquals(0, e?.value)
    }

    @Test
    fun `build long-press on a lapsed day clears the lapse mark`() {
        var s = store(buildHabit, 20_000L to entry("h1", 20_000L, 0, lapsed = true))
        s = Tally.longPress(s, "h1", 20_000L)
        assertNull(s.entryFor("h1", 20_000L))
    }

    @Test
    fun `build tap on a lapsed day clears the lapse and tallies one step`() {
        var s = store(buildHabit, 20_000L to entry("h1", 20_000L, 0, lapsed = true))
        s = Tally.tap(s, "h1", 20_000L)
        val e = s.entryFor("h1", 20_000L)
        assertEquals(false, e?.lapsed)
        assertEquals(10, e?.value)
    }

    // --- WEAN habit: tap marks green/true, long-press records a red fail tally ---

    @Test
    fun `wean tap marks the day success with zero tally`() {
        val out = Tally.tap(store(weanHabit), "h2", 20_000L)
        val e = out.entryFor("h2", 20_000L)
        assertTrue(e?.success == true)
        assertEquals(0, e?.value)
    }

    @Test
    fun `wean tap clears an existing fail tally back to green`() {
        var s = store(weanHabit, 20_000L to entry("h2", 20_000L, 3))
        s = Tally.tap(s, "h2", 20_000L)
        val e = s.entryFor("h2", 20_000L)
        assertTrue(e?.success == true)
        assertEquals(0, e?.value)
    }

    @Test
    fun `wean long-press adds a fail tally and clears the success mark`() {
        var s = store(weanHabit, 20_000L to entry("h2", 20_000L, 0, success = true))
        s = Tally.longPress(s, "h2", 20_000L)
        var e = s.entryFor("h2", 20_000L)
        assertFalse(e?.success == true)
        assertEquals(1, e?.value)
        s = Tally.longPress(s, "h2", 20_000L)
        e = s.entryFor("h2", 20_000L)
        assertEquals(2, e?.value)
    }

    @Test
    fun `tally on an unknown habit is a no-op`() {
        val s = store(buildHabit)
        assertEquals(s, Tally.tap(s, "nope", 20_000L))
        assertEquals(s, Tally.longPress(s, "nope", 20_000L))
        assertEquals(s, Tally.reset(s, "nope", 20_000L))
    }

    // --- double-tap reset: set the day back to N/A ---

    @Test
    fun `reset removes a build tally, putting the day back to no mark`() {
        var s = store(buildHabit, 20_000L to entry("h1", 20_000L, 30))
        s = Tally.reset(s, "h1", 20_000L)
        assertNull(s.entryFor("h1", 20_000L))
    }

    @Test
    fun `reset removes a build lapse mark`() {
        var s = store(buildHabit, 20_000L to entry("h1", 20_000L, 0, lapsed = true))
        s = Tally.reset(s, "h1", 20_000L)
        assertNull(s.entryFor("h1", 20_000L))
    }

    @Test
    fun `reset removes a wean fail tally or success tick`() {
        var s = store(weanHabit, 20_000L to entry("h2", 20_000L, 3))
        assertNull(Tally.reset(s, "h2", 20_000L).entryFor("h2", 20_000L))
        s = store(weanHabit, 20_001L to entry("h2", 20_001L, 0, success = true))
        assertNull(Tally.reset(s, "h2", 20_001L).entryFor("h2", 20_001L))
    }

    @Test
    fun `reset on an already empty day is a no-op`() {
        val s = store(buildHabit)
        assertEquals(s, Tally.reset(s, "h1", 20_000L))
    }

    @Test
    fun `after a reset the day can be ticked off again`() {
        var s = store(buildHabit)
        s = Tally.tap(s, "h1", 20_000L)          // misclick
        s = Tally.reset(s, "h1", 20_000L)         // undo to no mark
        assertNull(s.entryFor("h1", 20_000L))
        s = Tally.tap(s, "h1", 20_000L)           // tick it off properly
        assertEquals(10, s.entryFor("h1", 20_000L)?.value)
    }
}
