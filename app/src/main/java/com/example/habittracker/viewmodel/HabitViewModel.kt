package com.example.habittracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.HabitKind
import com.example.habittracker.data.HabitRepository
import com.example.habittracker.data.HabitStore
import com.example.habittracker.data.HabitUnit
import com.example.habittracker.data.PasswordCrypto
import com.example.habittracker.data.Tally
import com.example.habittracker.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class ViewMode { YEAR, MONTH, WEEK, GRAPH }

/**
 * The "paint brush" selected in the bottom brush bar. Tapping a day cell
 * applies it: [PLUS] adds to the day (green), [MINUS] removes from it / marks
 * a lapse (red), [ERASE] clears the day back to N/A.
 */
enum class DayBrush { PLUS, MINUS, ERASE }

data class UiState(
    val habits: List<Habit> = emptyList(),
    val archivedHabits: List<Habit> = emptyList(),
    val activeHabitId: String? = null,
    val entries: Map<String, HabitEntry> = emptyMap(),
    val viewMode: ViewMode = ViewMode.MONTH,
    val brush: DayBrush = DayBrush.PLUS,
    val themeMode: AppTheme = AppTheme.SYSTEM,
    val loaded: Boolean = false,
) {
    val activeHabit: Habit? get() = habits.firstOrNull { it.id == activeHabitId }
}

class HabitViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = HabitRepository(File(app.filesDir, "habit_store.json"))
    private var store: HabitStore = HabitStore()

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            store = withContext(Dispatchers.IO) { repo.load() }
            emit()
        }
    }

    private fun emit() {
        val current = _state.value
        val activeId = current.activeHabitId?.takeIf { id -> store.habits.any { it.id == id && !it.archived } }
            ?: store.habits.firstOrNull { !it.archived }?.id
        _state.value = UiState(
            habits = store.habits.filter { !it.archived },
            archivedHabits = store.habits.filter { it.archived },
            activeHabitId = activeId,
            entries = store.entries,
            viewMode = current.viewMode,
            brush = current.brush,
            themeMode = AppTheme.parse(store.settings.theme),
            loaded = true,
        )
    }

    private fun commit(transform: (HabitStore) -> HabitStore) {
        store = transform(store)
        val snapshot = store
        viewModelScope.launch(Dispatchers.IO) { repo.save(snapshot) }
        emit()
    }

    fun setActiveHabit(id: String) {
        _state.value = _state.value.copy(activeHabitId = id)
    }

    fun setViewMode(mode: ViewMode) {
        _state.value = _state.value.copy(viewMode = mode)
    }

    fun setBrush(brush: DayBrush) {
        _state.value = _state.value.copy(brush = brush)
    }

    fun setThemeMode(theme: AppTheme) {
        _state.value = _state.value.copy(themeMode = theme)
        commit { it.copy(settings = it.settings.copy(theme = theme.name.lowercase())) }
    }

    fun addHabit(
        name: String,
        kind: HabitKind,
        unit: HabitUnit,
        customUnit: String,
        emoji: String,
        dailyGoal: Double,
        tallyStep: Int,
        motivation: String,
        deterrent: String,
        weeklyGoal: Double = 0.0,
    ) {
        val habit = Habit(
            name = name.trim(),
            kind = kind,
            unit = unit,
            customUnit = customUnit.trim(),
            emoji = emoji,
            dailyGoal = dailyGoal,
            weeklyGoal = weeklyGoal,
            tallyStep = tallyStep,
            motivation = motivation.trim(),
            deterrent = deterrent.trim(),
        )
        commit { it.copy(habits = it.habits + habit) }
        setActiveHabit(habit.id)
    }

    fun archiveHabit(id: String) = commit { s ->
        s.copy(habits = s.habits.map { if (it.id == id) it.copy(archived = true) else it })
    }

    /** Password-encrypted backup file bytes (PBKDF2 → AES-GCM, portable across devices). */
    fun exportBackup(password: String): ByteArray =
        PasswordCrypto.encrypt(repo.exportJson(store).toByteArray(Charsets.UTF_8), password)

    /** Decrypt a backup file with [password] and replace the store. @return false on wrong password / bad file. */
    fun importBackup(blob: ByteArray, password: String): Boolean {
        val text = try {
            String(PasswordCrypto.decrypt(blob, password), Charsets.UTF_8)
        } catch (_: Exception) {
            return false
        }
        if (!repo.importJson(text)) return false
        viewModelScope.launch {
            store = withContext(Dispatchers.IO) { repo.load() }
            emit()
        }
        return true
    }

    fun unarchiveHabit(id: String) {
        commit { s ->
            s.copy(habits = s.habits.map { if (it.id == id) it.copy(archived = false) else it })
        }
        setActiveHabit(id)
    }

    fun updateHabit(habit: Habit) = commit { s ->
        s.copy(habits = s.habits.map { if (it.id == habit.id) habit else it })
    }

    fun deleteHabit(id: String) = commit { s ->
        s.copy(
            habits = s.habits.filterNot { it.id == id },
            entries = s.entries.filterKeys { key -> !key.startsWith("$id|") },
        )
    }

    /**
     * Tap on a day cell: apply the currently selected [DayBrush].
     * PLUS — BUILD habits: add one tally step (e.g. +10 min); WEAN habits: mark
     * the day green/"true". MINUS — BUILD habits: mark an untallied day as a
     * failed lapse (red), remove one tally step from a tallied day, or clear a
     * lapse mark; WEAN habits: record a fail tally, turning the day red.
     * ERASE — wipe the day's mark, setting it back to N/A (undo for a misclick).
     */
    fun markDay(habitId: String, epochDay: Long) {
        when (_state.value.brush) {
            DayBrush.PLUS -> commit { s -> Tally.tap(s, habitId, epochDay) }
            DayBrush.MINUS -> commit { s -> Tally.longPress(s, habitId, epochDay) }
            DayBrush.ERASE -> commit { s -> Tally.reset(s, habitId, epochDay) }
        }
    }

    /** Tap on a week-page pill: add one tally step to today (BUILD) or mark today clean (WEAN). */
    fun tapToday(habitId: String) {
        val today = java.time.LocalDate.now().toEpochDay()
        commit { s -> Tally.tap(s, habitId, today) }
    }

    /** Long-press on a week-page pill: remove one tally step from today, or record a fail (WEAN). */
    fun longPressToday(habitId: String) {
        val today = java.time.LocalDate.now().toEpochDay()
        commit { s -> Tally.longPress(s, habitId, today) }
    }
}
