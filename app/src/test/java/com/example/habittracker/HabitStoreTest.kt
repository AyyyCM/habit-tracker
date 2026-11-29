package com.example.habittracker

import com.example.habittracker.data.AppSettings
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.HabitKind
import com.example.habittracker.data.HabitStore
import com.example.habittracker.data.HabitUnit
import com.example.habittracker.data.unitInputLabel
import com.example.habittracker.data.unitLabel
import com.example.habittracker.ui.theme.AppTheme
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HabitStoreTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `entry keys are unique per habit and day`() {
        val a = HabitStore.entryKey("habit-a", 20000L)
        val b = HabitStore.entryKey("habit-b", 20000L)
        val c = HabitStore.entryKey("habit-a", 20001L)
        assertEquals(3, setOf(a, b, c).size)
    }

    @Test
    fun `store survives a json round trip`() {
        val habit = Habit(
            id = "h1",
            name = "Reading",
            kind = HabitKind.WEAN,
            unit = HabitUnit.MINUTES,
            emoji = "📚",
        )
        val store = HabitStore(
            habits = listOf(habit),
            entries = mapOf(
                HabitStore.entryKey("h1", 20000L) to HabitEntry("h1", 20000L, 45),
            ),
        )
        val decoded = json.decodeFromString<HabitStore>(json.encodeToString(store))
        assertEquals(store, decoded)
        assertEquals(45, decoded.entryFor("h1", 20000L)?.value)
        assertNull(decoded.entryFor("h1", 20001L))
    }

    @Test
    fun `store without settings field falls back to system theme`() {
        val legacyJson = """{"habits":[],"entries":{}}"""
        val decoded = json.decodeFromString<HabitStore>(legacyJson)
        assertEquals(AppSettings(), decoded.settings)
        assertEquals(AppTheme.SYSTEM, AppTheme.parse(decoded.settings.theme))
    }

    @Test
    fun `theme parsing is case-insensitive and falls back to system`() {
        assertEquals(AppTheme.OLED, AppTheme.parse("oled"))
        assertEquals(AppTheme.FLEXOKI, AppTheme.parse("Flexoki"))
        assertEquals(AppTheme.SYSTEM, AppTheme.parse("nonsense"))
        assertEquals(AppTheme.SYSTEM, AppTheme.parse(null))
    }

    @Test
    fun `legacy habit json without tallyStep or customUnit decodes with defaults`() {
        val legacyJson = """{
            "habits": [{
                "id": "h1",
                "name": "Reading",
                "kind": "BUILD",
                "unit": "MINUTES",
                "colorHex": "#3B82F6",
                "dailyGoal": 30.0,
                "createdEpochDay": 20000,
                "archived": false
            }],
            "entries": {}
        }"""
        val decoded = json.decodeFromString<HabitStore>(legacyJson)
        val habit = decoded.habits.single()
        assertEquals(HabitUnit.MINUTES, habit.unit)
        assertEquals(1, habit.tallyStep)
        assertEquals("", habit.customUnit)
        assertEquals("min", habit.unitLabel)
        // The legacy colorHex key is ignored; the habit gets the default emoji.
        assertEquals("⭐", habit.emoji)
    }

    @Test
    fun `custom unit round trips and drives the label`() {
        val habit = Habit(
            id = "h2",
            name = "Piano",
            unit = HabitUnit.CUSTOM,
            customUnit = "songs",
            tallyStep = 2,
        )
        val store = HabitStore(habits = listOf(habit), entries = emptyMap())
        val decoded = json.decodeFromString<HabitStore>(json.encodeToString(store))
        assertEquals("songs", decoded.habits.single().unitLabel)
        assertEquals(2, decoded.habits.single().tallyStep)
    }

    @Test
    fun `custom unit with blank label falls back to units`() {
        val habit = Habit(id = "h3", name = "Misc", unit = HabitUnit.CUSTOM, customUnit = "  ")
        assertEquals("units", habit.unitLabel)
        assertEquals("Amount", habit.unitInputLabel)
    }
}
