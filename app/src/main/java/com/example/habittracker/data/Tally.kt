package com.example.habittracker.data

/**
 * Day-cell gestures, kept pure (store in, store out) so they are unit-testable;
 * the ViewModel just commits the result.
 *
 * BUILD habit (reading, exercise): tap adds one tally step (clearing any lapse
 * mark). Long-press on an untallied day marks it as a failed lapse (red,
 * [HabitEntry.lapsed]); on a tallied day it removes one tally step (entry
 * deleted at zero); on a lapsed day it clears the lapse mark.
 *
 * WEAN habit (smoking): tap marks the day green/"true" ([HabitEntry.success],
 * clearing any fail tally), long-press records a fail — one more tally step of
 * slipping, which turns the day red.
 *
 * Double-tap (reset) wipes the day's mark entirely, putting it back to N/A —
 * the undo for a misclick, so the day can be ticked off properly afterwards.
 */
object Tally {

    /** Tap on a day cell. */
    fun tap(store: HabitStore, habitId: String, epochDay: Long): HabitStore {
        val habit = store.habits.firstOrNull { it.id == habitId } ?: return store
        val key = HabitStore.entryKey(habitId, epochDay)
        val current = store.entries[key]
        return if (habit.kind == HabitKind.WEAN) {
            store.copy(
                entries = store.entries + (key to HabitEntry(
                    habitId = habitId,
                    epochDay = epochDay,
                    value = 0,
                    success = true,
                ))
            )
        } else {
            val base = if (current?.lapsed == true) 0 else current?.value ?: 0
            val next = base + habit.tallyStep
            store.copy(
                entries = store.entries + (key to HabitEntry(
                    habitId = habitId,
                    epochDay = epochDay,
                    value = next,
                    lapsed = false,
                ))
            )
        }
    }

    /** Double-tap on a day cell: remove any mark, setting the day back to N/A. */
    fun reset(store: HabitStore, habitId: String, epochDay: Long): HabitStore {
        val key = HabitStore.entryKey(habitId, epochDay)
        return if (key in store.entries) store.copy(entries = store.entries - key) else store
    }

    /** Long-press on a day cell. */
    fun longPress(store: HabitStore, habitId: String, epochDay: Long): HabitStore {
        val habit = store.habits.firstOrNull { it.id == habitId } ?: return store
        val key = HabitStore.entryKey(habitId, epochDay)
        val current = store.entries[key]
        return if (habit.kind == HabitKind.WEAN) {
            val next = (current?.takeIf { !it.success }?.value ?: 0) + habit.tallyStep
            store.copy(
                entries = store.entries + (key to HabitEntry(
                    habitId = habitId,
                    epochDay = epochDay,
                    value = next,
                    success = false,
                ))
            )
        } else {
            when {
                // Untallied day: mark it as an explicit failed lapse (red ✗).
                current == null -> store.copy(
                    entries = store.entries + (key to HabitEntry(
                        habitId = habitId,
                        epochDay = epochDay,
                        value = 0,
                        lapsed = true,
                    ))
                )
                // Lapsed day: clear the lapse mark.
                current.lapsed -> store.copy(entries = store.entries - key)
                // Tallied day: remove one tally step, deleting the entry at zero.
                else -> {
                    val next = current.value - habit.tallyStep
                    val entries = if (next <= 0) {
                        store.entries - key
                    } else {
                        store.entries + (key to current.copy(value = next))
                    }
                    store.copy(entries = entries)
                }
            }
        }
    }
}
