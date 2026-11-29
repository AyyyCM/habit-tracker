package com.example.habittracker

import com.example.habittracker.data.DayStatus
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.HabitKind
import com.example.habittracker.data.dayCellLabel
import com.example.habittracker.data.dayStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DayStatusTest {

    private val today = 20_000L

    private fun habit(
        kind: HabitKind = HabitKind.BUILD,
        dailyGoal: Double = 30.0,
        createdEpochDay: Long = 19_990L,
    ) = Habit(id = "h1", name = "Test", kind = kind, dailyGoal = dailyGoal, createdEpochDay = createdEpochDay)

    private fun entry(value: Int, epochDay: Long = today - 1, success: Boolean = false, lapsed: Boolean = false) =
        HabitEntry("h1", epochDay, value, success = success, lapsed = lapsed)

    // --- BUILD: full green at/above target, light green below target, red on a past miss ---

    @Test
    fun `build tally at or above the daily goal is a success`() {
        val h = habit(dailyGoal = 30.0)
        assertEquals(DayStatus.SUCCESS, dayStatus(h, today - 1, entry(30), today))
        assertEquals(DayStatus.SUCCESS, dayStatus(h, today - 1, entry(45), today))
        assertEquals(DayStatus.SUCCESS, dayStatus(h, today, entry(30, today), today))
    }

    @Test
    fun `build tally below the daily goal is partial`() {
        val h = habit(dailyGoal = 30.0)
        assertEquals(DayStatus.PARTIAL, dayStatus(h, today - 1, entry(10), today))
        assertEquals(DayStatus.PARTIAL, dayStatus(h, today, entry(10, today), today))
    }

    @Test
    fun `build day with no tally up to today is a lapse, future days are pending`() {
        val h = habit()
        assertEquals(DayStatus.LAPSE, dayStatus(h, today - 1, null, today))
        assertEquals(DayStatus.LAPSE, dayStatus(h, today, null, today))
        assertEquals(DayStatus.PENDING, dayStatus(h, today + 1, null, today))
    }

    @Test
    fun `build explicit lapse mark is a red x even on a future day`() {
        val h = habit()
        assertEquals(DayStatus.LAPSE, dayStatus(h, today - 1, entry(0, lapsed = true), today))
        assertEquals(DayStatus.LAPSE, dayStatus(h, today + 1, entry(0, today + 1, lapsed = true), today))
        assertEquals("✗", dayCellLabel(h, DayStatus.LAPSE, entry(0, lapsed = true)))
    }

    // --- WEAN: tick or within-limit tally = green, over-limit tally = red ---

    @Test
    fun `wean green tick is a success on any day`() {
        val h = habit(kind = HabitKind.WEAN, dailyGoal = 0.0)
        assertEquals(DayStatus.SUCCESS, dayStatus(h, today - 1, entry(0, success = true), today))
        assertEquals(DayStatus.SUCCESS, dayStatus(h, today, entry(0, today, success = true), today))
        assertEquals(DayStatus.SUCCESS, dayStatus(h, today + 1, entry(0, today + 1, success = true), today))
    }

    @Test
    fun `wean fail tally is always a lapse regardless of the goal`() {
        val h = habit(kind = HabitKind.WEAN, dailyGoal = 5.0)
        assertEquals(DayStatus.LAPSE, dayStatus(h, today - 1, entry(1), today))
        assertEquals(DayStatus.LAPSE, dayStatus(h, today, entry(2, today), today))
        assertEquals(DayStatus.LAPSE, dayStatus(h, today + 1, entry(5, today + 1), today))
    }

    @Test
    fun `wean day with no fail logged up to today is clean, future days are pending`() {
        val h = habit(kind = HabitKind.WEAN, dailyGoal = 0.0)
        assertEquals(DayStatus.SUCCESS, dayStatus(h, today - 1, null, today))
        assertEquals(DayStatus.SUCCESS, dayStatus(h, today, null, today))
        assertEquals(DayStatus.PENDING, dayStatus(h, today + 1, null, today))
    }

    @Test
    fun `days before the habit existed are pending so a fresh habit shows no past lapses`() {
        val h = habit(createdEpochDay = 19_990L)
        assertEquals(DayStatus.PENDING, dayStatus(h, 19_989L, null, today))
        val w = habit(kind = HabitKind.WEAN, createdEpochDay = 19_990L)
        assertEquals(DayStatus.PENDING, dayStatus(w, 19_989L, null, today))
    }

    // --- cell labels ---

    @Test
    fun `wean success shows a tick and wean lapse shows a cross with the fail count`() {
        val w = habit(kind = HabitKind.WEAN)
        assertEquals("✓", dayCellLabel(w, DayStatus.SUCCESS, null))
        assertEquals("✓", dayCellLabel(w, DayStatus.SUCCESS, entry(0, success = true)))
        assertEquals("✗3", dayCellLabel(w, DayStatus.LAPSE, entry(3)))
        assertEquals("✗1", dayCellLabel(w, DayStatus.LAPSE, entry(1)))
    }

    @Test
    fun `build shows a tick on green, the tally on light green, an x on red`() {
        val b = habit()
        assertEquals("✓", dayCellLabel(b, DayStatus.SUCCESS, entry(30)))
        assertEquals("10", dayCellLabel(b, DayStatus.PARTIAL, entry(10)))
        assertEquals("✗", dayCellLabel(b, DayStatus.LAPSE, null))
        assertNull(dayCellLabel(b, DayStatus.PENDING, null))
    }
}
