package com.example.habittracker.data

/** How a calendar day cell is colored. */
enum class DayStatus {
    /** Target met — full green. */
    SUCCESS,
    /** Done, but under the target — light green. */
    PARTIAL,
    /** Missed / over the limit — red. */
    LAPSE,
    /** Future days — not judged yet. */
    PENDING,
}

/**
 * Whether [epochDay] met the target for [habit]. Days before the habit was
 * created are never judged (PENDING), so a fresh habit doesn't paint the whole
 * past red. A day with an explicit mark is always judged by that mark; a day
 * with no mark is judged automatically up to and including today, while future
 * days are PENDING.
 *
 * - BUILD: an explicit lapse mark ([HabitEntry.lapsed]) is LAPSE (red ✗), a
 *   tally at/above [Habit.dailyGoal] is SUCCESS, a smaller tally is PARTIAL,
 *   a day with no tally is a LAPSE.
 * - WEAN: a green tick ([HabitEntry.success]) is SUCCESS, ANY fail tally is
 *   LAPSE (red), a day with no fail logged is clean (SUCCESS).
 */
fun dayStatus(habit: Habit, epochDay: Long, entry: HabitEntry?, todayEpochDay: Long): DayStatus {
    if (epochDay < habit.createdEpochDay) return DayStatus.PENDING
    val value = entry?.value?.toDouble() ?: 0.0
    return if (habit.kind == HabitKind.WEAN) {
        when {
            entry?.success == true -> DayStatus.SUCCESS
            entry != null -> DayStatus.LAPSE
            epochDay > todayEpochDay -> DayStatus.PENDING
            else -> DayStatus.SUCCESS
        }
    } else {
        when {
            entry?.lapsed == true -> DayStatus.LAPSE
            entry != null -> if (value >= habit.dailyGoal) DayStatus.SUCCESS else DayStatus.PARTIAL
            epochDay > todayEpochDay -> DayStatus.PENDING
            else -> DayStatus.LAPSE
        }
    }
}

/** Symbol shown in a day cell: ✓ on any green day, ✗ on a red build miss, ✗+fail count on a red wean lapse, otherwise the tally count (build partial days). */
fun dayCellLabel(habit: Habit, status: DayStatus, entry: HabitEntry?): String? = when {
    status == DayStatus.SUCCESS -> "✓"
    status == DayStatus.LAPSE && habit.kind == HabitKind.WEAN -> entry?.value?.let { "✗$it" } ?: "✗"
    status == DayStatus.LAPSE -> "✗"
    entry != null -> entry.value.toString()
    else -> null
}
