package com.example.habittracker

import com.example.habittracker.data.CumulativeSeries
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.HabitKind
import com.example.habittracker.data.HabitStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CumulativeSeriesTest {

    private fun entries(vararg pairs: Pair<Long, Int>): Map<String, HabitEntry> =
        pairs.associate { (day, value) ->
            HabitStore.entryKey("h1", day) to HabitEntry("h1", day, value)
        }

    @Test
    fun `cumulative series sums values and carries forward on gaps`() {
        val e = entries(10L to 5, 12L to 3, 15L to 2)
        val pts = CumulativeSeries.points("h1", e, 10L, 15L)
        assertEquals(listOf(5.0, 5.0, 8.0, 8.0, 8.0, 10.0), pts.map { it.cumulative })
    }

    @Test
    fun `points ignore other habits and out-of-range days`() {
        val e = entries(10L to 5, 11L to 1) + mapOf(
            HabitStore.entryKey("other", 10L) to HabitEntry("other", 10L, 99)
        )
        val pts = CumulativeSeries.points("h1", e, 10L, 12L)
        assertEquals(listOf(5.0, 6.0, 6.0), pts.map { it.cumulative })
    }

    @Test
    fun `goal line follows daily slope`() {
        val habit = Habit(id = "h1", name = "Reading", dailyGoal = 30.0)
        assertEquals(0.0, CumulativeSeries.goalAt(habit, 100L, 0.0, 100L), 1e-9)
        assertEquals(300.0, CumulativeSeries.goalAt(habit, 100L, 0.0, 110L), 1e-9)
    }

    @Test
    fun `on track is above goal for build and below goal for wean`() {
        val build = Habit(id = "h1", name = "Reading", kind = HabitKind.BUILD, dailyGoal = 10.0)
        assertTrue(CumulativeSeries.isOnTrack(build, 100L, 0.0, 110L, 100.0))
        assertFalse(CumulativeSeries.isOnTrack(build, 100L, 0.0, 110L, 99.0))
        val wean = Habit(id = "h2", name = "Cigs", kind = HabitKind.WEAN, dailyGoal = 0.0)
        assertTrue(CumulativeSeries.isOnTrack(wean, 100L, 0.0, 110L, 0.0))
        assertFalse(CumulativeSeries.isOnTrack(wean, 100L, 0.0, 110L, 1.0))
    }

    @Test
    fun `graph start is earliest of creation and first entry`() {
        val habit = Habit(id = "h1", name = "x", createdEpochDay = 100L)
        assertEquals(100L, CumulativeSeries.graphStart(habit, emptyMap()))
        assertEquals(90L, CumulativeSeries.graphStart(habit, entries(90L to 1)))
    }
}
