package com.example.habittracker.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.habittracker.data.HabitKind
import com.example.habittracker.data.HabitUnit
import com.example.habittracker.ui.theme.HabitEmojis

/**
 * First-launch onboarding, shown only when the store has no habits at all:
 * create your first habit (name, kind, unit, tally step, target, carrot/stick).
 * Saving lands the user in the calendar with that habit active.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onSave: (
        name: String,
        kind: HabitKind,
        unit: HabitUnit,
        customUnit: String,
        emoji: String,
        dailyGoal: Double,
        tallyStep: Int,
        motivation: String,
        deterrent: String,
    ) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(HabitKind.BUILD) }
    var unit by remember { mutableStateOf(HabitUnit.MINUTES) }
    var customUnit by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf(HabitEmojis[0]) }
    var goalText by remember { mutableStateOf("1") }
    var tallyText by remember { mutableStateOf("1") }
    var motivation by remember { mutableStateOf("") }
    var deterrent by remember { mutableStateOf("") }
    val unitLabel = if (unit == HabitUnit.CUSTOM) customUnit.ifBlank { "units" } else unit.label

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Welcome to Habit Tracker",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "Set up your first habit to get started.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Habit name (e.g. Reading, Gym)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Kind", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitKind.entries.forEach { k ->
                FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.label) })
            }
        }

        Text("Track by", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitUnit.entries.forEach { u ->
                FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u.label) })
            }
        }
        if (unit == HabitUnit.CUSTOM) {
            OutlinedTextField(
                value = customUnit,
                onValueChange = { customUnit = it.take(24) },
                label = { Text("Custom unit (e.g. pages, km, glasses)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OutlinedTextField(
            value = tallyText,
            onValueChange = { tallyText = it.filter(Char::isDigit).take(4) },
            label = { Text("Tally per tap ($unitLabel, e.g. 10 for a 10-min meditation)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = goalText,
            onValueChange = { goalText = it.filter { c -> c.isDigit() || c == '.' || c == '-' }.take(8) },
            label = { Text(if (kind == HabitKind.WEAN) "Daily target ($unitLabel/day, graph only — any fail turns the day red)" else "Daily target ($unitLabel/day — green at/above this)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = motivation,
            onValueChange = { motivation = it.take(120) },
            label = { Text("Motivation (carrot — why you want this)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = deterrent,
            onValueChange = { deterrent = it.take(120) },
            label = { Text("Deterrent (stick — what happens if you don't)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Emoji", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitEmojis.forEach { e ->
                val selected = emoji == e
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray,
                            shape = RoundedCornerShape(8.dp),
                        )
                        .clickable { emoji = e },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(e, style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        Button(
            enabled = name.isNotBlank(),
            onClick = {
                onSave(
                    name, kind, unit, customUnit, emoji,
                    goalText.toDoubleOrNull() ?: 0.0,
                    tallyText.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                    motivation, deterrent,
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        ) {
            Text("Start tracking")
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {}
    }
}
