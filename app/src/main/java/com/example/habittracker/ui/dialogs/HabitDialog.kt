package com.example.habittracker.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitKind
import com.example.habittracker.data.HabitUnit
import com.example.habittracker.ui.common.EmojiPicker
import com.example.habittracker.ui.theme.HabitEmojis

/** Create or edit a habit: name, build/wean kind, unit (with custom label), tally step, and emoji. */
@Composable
fun HabitDialog(
    title: String,
    initial: Habit? = null,
    onDismiss: () -> Unit,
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
        weeklyGoal: Double,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
    onArchive: (() -> Unit)? = null,
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var kind by remember(initial) { mutableStateOf(initial?.kind ?: HabitKind.BUILD) }
    var unit by remember(initial) { mutableStateOf(initial?.unit ?: HabitUnit.MINUTES) }
    var customUnit by remember(initial) { mutableStateOf(initial?.customUnit ?: "") }
    var emoji by remember(initial) { mutableStateOf(initial?.emoji ?: HabitEmojis[0]) }
    var goalText by remember(initial) {
        mutableStateOf(initial?.dailyGoal?.toString() ?: if (initial?.kind == HabitKind.WEAN) "0" else "1")
    }
    var weeklyGoalText by remember(initial) { mutableStateOf(initial?.weeklyGoal?.toString() ?: "0") }
    var tallyText by remember(initial) { mutableStateOf(initial?.tallyStep?.toString() ?: "1") }
    var motivation by remember(initial) { mutableStateOf(initial?.motivation ?: "") }
    var deterrent by remember(initial) { mutableStateOf(initial?.deterrent ?: "") }
    val unitLabel = if (unit == HabitUnit.CUSTOM) customUnit.ifBlank { "units" } else unit.label
    val goalLabel = if (kind == HabitKind.WEAN) {
        "Daily target ($unitLabel/day — graph goal line only; any fail tally turns the day red)"
    } else {
        "Daily target ($unitLabel/day — cells go green at/above this)"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "Goal",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HabitKind.entries.forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = { kind = k },
                            label = { Text(k.label) },
                        )
                    }
                }
                Text(
                    "Track by",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HabitUnit.entries.forEach { u ->
                        FilterChip(
                            selected = unit == u,
                            onClick = { unit = u },
                            label = { Text(u.label) },
                        )
                    }
                }
                if (unit == HabitUnit.CUSTOM) {
                    OutlinedTextField(
                        value = customUnit,
                        onValueChange = { customUnit = it.take(24) },
                        label = { Text("Custom unit (e.g. pages, km, glasses)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    )
                }
                OutlinedTextField(
                    value = tallyText,
                    onValueChange = { tallyText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Tally per tap ($unitLabel, e.g. 10 for a 10-min meditation tally)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                )
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { goalText = it.filter { c -> c.isDigit() || c == '.' || c == '-' }.take(8) },
                    label = { Text(goalLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                )
                OutlinedTextField(
                    value = weeklyGoalText,
                    onValueChange = { weeklyGoalText = it.filter { c -> c.isDigit() || c == '.' || c == '-' }.take(8) },
                    label = { Text("Weekly target ($unitLabel/week on the week page — 0 = daily target × 7, e.g. 2 gym sessions or 50 pages a week)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                )
                OutlinedTextField(
                    value = motivation,
                    onValueChange = { motivation = it.take(120) },
                    label = { Text("Motivation (carrot — why you want this)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                )
                OutlinedTextField(
                    value = deterrent,
                    onValueChange = { deterrent = it.take(120) },
                    label = { Text("Deterrent (stick — what happens if you don't)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                )
                Text(
                    "Emoji",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
                EmojiPicker(selected = emoji, onSelect = { emoji = it })
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        name,
                        kind,
                        unit,
                        customUnit,
                        emoji,
                        goalText.toDoubleOrNull() ?: 0.0,
                        tallyText.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                        motivation,
                        deterrent,
                        weeklyGoalText.toDoubleOrNull() ?: 0.0,
                    )
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                if (onArchive != null) {
                    TextButton(onClick = onArchive) { Text("Archive") }
                }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Delete") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
