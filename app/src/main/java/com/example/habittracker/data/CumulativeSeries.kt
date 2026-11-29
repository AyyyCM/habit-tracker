package com.example.habittracker.data

import kotlin.math.max
import kotlin.math.min

/**
 * Pure logic behind the cumulative graph page: turns one habit's entries into
 * a cumulative step series and evaluates the goal (akrasia) line.
 */
object CumulativeSeries {

    /** Days between "today" and the akrasia horizon line drawn on the graph. */
    const val HORIZON_DAYS = 7L

    data class Point(val epochDay: Long, val cumulative: Double)

    /**
     * Cumulative value at every day in [fromEpochDay, toEpochDay]. Days without
     * an entry carry the previous cumulative value forward (step function).
     */
    fun points(
        habitId: String,
        entries: Map<String, HabitEntry>,
        fromEpochDay: Long,
        toEpochDay: Long,
    ): List<Point> {
        val sorted = entries.values
            .filter { it.habitId == habitId && it.epochDay in fromEpochDay..toEpochDay }
            .sortedBy { it.epochDay }
        val out = ArrayList<Point>((toEpochDay - fromEpochDay + 1).toInt())
        var cum = 0.0
        var i = 0
        for (d in fromEpochDay..toEpochDay) {
            while (i < sorted.size && sorted[i].epochDay == d) {
                cum += sorted[i].value
                i++
            }
            out.add(Point(d, cum))
        }
        return out
    }

    /** First day that should appear on the graph: habit creation or first entry, whichever is earlier. */
    fun graphStart(habit: Habit, entries: Map<String, HabitEntry>): Long {
        val firstEntry = entries.values
            .filter { it.habitId == habit.id }
            .minOfOrNull { it.epochDay }
        return min(habit.createdEpochDay, firstEntry ?: habit.createdEpochDay)
    }

    /** Goal-line value at [epochDay]: starts at the cumulative value on [startEpochDay], slope = dailyGoal. */
    fun goalAt(habit: Habit, startEpochDay: Long, startCumulative: Double, epochDay: Long): Double =
        startCumulative + habit.dailyGoal * (epochDay - startEpochDay)

    /** True if the habit is on track today: BUILD must be at/above the goal line, WEAN at/below it. */
    fun isOnTrack(habit: Habit, startEpochDay: Long, startCumulative: Double, todayEpochDay: Long, todayCumulative: Double): Boolean {
        val goal = goalAt(habit, startEpochDay, startCumulative, todayEpochDay)
        return if (habit.kind == HabitKind.BUILD) todayCumulative >= goal else todayCumulative <= goal
    }

    fun total(entries: Map<String, HabitEntry>, habitId: String): Double =
        entries.values.filter { it.habitId == habitId }.sumOf { it.value.toDouble() }

    fun maxCumulative(pts: List<Point>): Double = pts.maxOfOrNull { it.cumulative } ?: 0.0
}
