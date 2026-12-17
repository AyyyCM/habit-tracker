package com.example.habittracker.data

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.util.UUID

/** BUILD = a habit to do more of. WEAN = a habit to wean off (do less of). */
@Serializable
enum class HabitKind(val label: String) {
    BUILD("Build up"),
    WEAN("Ween off"),
}

/** What the number in a day cell means. CUSTOM uses [Habit.customUnit] as the label. */
@Serializable
enum class HabitUnit(val label: String, val inputLabel: String) {
    MINUTES("min", "Minutes"),
    TIMES("times", "Times done"),
    PAGES("pages", "Pages"),
    KM("km", "Kilometers"),
    FLUID("glasses", "Fluid (glasses)"),
    WEIGHT("kg", "Weight (kg)"),
    CUSTOM("custom", "Amount"),
}

@Serializable
data class Habit(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val kind: HabitKind = HabitKind.BUILD,
    val unit: HabitUnit = HabitUnit.TIMES,
    /** Free-text unit label, only used when [unit] is [HabitUnit.CUSTOM] (e.g. "pages", "km"). */
    val customUnit: String = "",
    /** The emoji that represents this habit in the drawer, titles, and pickers. */
    val emoji: String = "⭐",
    /** Target units per day; the goal line on the graph has this slope. 0 or negative for weaning off. */
    val dailyGoal: Double = 1.0,
    /** Target units per week for the week page ("two gym sessions a week", "50 pages a week"). 0 = unset, meaning daily target × 7. */
    val weeklyGoal: Double = 0.0,
    /** Units added to a day each time it is tapped (e.g. 10 for a "10 min meditation" tally). */
    val tallyStep: Int = 1,
    /** The carrot: why you want this habit (e.g. "get stronger"). */
    val motivation: String = "",
    /** The stick: what happens if you don't (e.g. "I'll wither away and become weak"). */
    val deterrent: String = "",
    val createdEpochDay: Long = LocalDate.now().toEpochDay(),
    val archived: Boolean = false,
)

/** Display label for the habit's unit ("min", "times", or the custom text). */
val Habit.unitLabel: String
    get() = if (unit == HabitUnit.CUSTOM) customUnit.ifBlank { "units" } else unit.label

/** Label for value inputs ("Minutes", "Times done", or the custom text). */
val Habit.unitInputLabel: String
    get() = if (unit == HabitUnit.CUSTOM) customUnit.ifBlank { "Amount" } else unit.inputLabel

/** The per-week goal: the explicit [Habit.weeklyGoal] when set, else the daily target × 7. */
val Habit.weeklyTarget: Double
    get() = if (weeklyGoal > 0) weeklyGoal else dailyGoal * 7

/**
 * One day's record for one habit — the day's **mark**. [value] is the tally
 * (units done; for WEAN habits, the number of times you slipped) and is what
 * the day cell shows; the cell color carries the status. [success] marks an
 * explicit green "true" day on a WEAN habit (tap), as opposed to a fail tally
 * (long-press). [lapsed] marks an explicit red "I failed this day" on a BUILD
 * habit (long-press on an untallied day).
 */
@Serializable
data class HabitEntry(
    val habitId: String,
    val epochDay: Long,
    val value: Int,
    val success: Boolean = false,
    val lapsed: Boolean = false,
)

@Serializable
data class HabitStore(
    val habits: List<Habit> = emptyList(),
    val entries: Map<String, HabitEntry> = emptyMap(),
    val settings: AppSettings = AppSettings(),
) {
    fun entryFor(habitId: String, epochDay: Long): HabitEntry? =
        entries[entryKey(habitId, epochDay)]

    companion object {
        fun entryKey(habitId: String, epochDay: Long): String = "$habitId|$epochDay"
    }
}
