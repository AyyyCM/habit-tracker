package com.example.habittracker.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitKind
import com.example.habittracker.data.unitLabel
import com.example.habittracker.ui.theme.AppTheme
import com.example.habittracker.ui.theme.colorFromHex

/**
 * The burger-menu side drawer: every habit, grouped into "building up"
 * and "weening off". Tapping a habit makes it the active calendar habit.
 */
@Composable
fun HabitDrawer(
    habits: List<Habit>,
    archivedHabits: List<Habit>,
    activeHabitId: String?,
    themeMode: AppTheme,
    onSelectHabit: (String) -> Unit,
    onAddHabit: () -> Unit,
    onEditHabit: (Habit) -> Unit,
    onUnarchive: (String) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onThemeChange: (AppTheme) -> Unit,
) {
    ModalDrawerSheet {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = "Habits",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onAddHabit) {
                Icon(Icons.Default.Add, contentDescription = "Add habit")
            }
        }

        LazyColumn {
            val build = habits.filter { it.kind == HabitKind.BUILD }
            val wean = habits.filter { it.kind == HabitKind.WEAN }

            if (build.isNotEmpty()) {
                item {
                    Text(
                        text = "BUILDING UP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
                    )
                }
                items(build, key = { it.id }) { habit ->
                    HabitDrawerItem(
                        habit = habit,
                        selected = habit.id == activeHabitId,
                        onSelect = { onSelectHabit(habit.id) },
                        onEdit = { onEditHabit(habit) },
                    )
                }
            }

            if (wean.isNotEmpty()) {
                item {
                    Text(
                        text = "WEENING OFF",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
                    )
                }
                items(wean, key = { it.id }) { habit ->
                    HabitDrawerItem(
                        habit = habit,
                        selected = habit.id == activeHabitId,
                        onSelect = { onSelectHabit(habit.id) },
                        onEdit = { onEditHabit(habit) },
                    )
                }
            }

            if (habits.isEmpty()) {
                item {
                    Text(
                        text = "No habits yet. Tap + to add one.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            if (archivedHabits.isNotEmpty()) {
                item {
                    Text(
                        text = "ARCHIVED",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
                    )
                }
                items(archivedHabits, key = { "archived-${it.id}" }) { habit ->
                    NavigationDrawerItem(
                        label = { Text(habit.name, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        selected = false,
                        onClick = { onUnarchive(habit.id) },
                        icon = { Icon(Icons.Default.Archive, contentDescription = null) },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }

            item {
                Text(
                    text = "BACKUP",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                )
            }
            item {
                NavigationDrawerItem(
                    label = { Text("Export backup (encrypted)") },
                    selected = false,
                    onClick = onExport,
                    icon = { Icon(Icons.Default.Share, contentDescription = null) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
            item {
                NavigationDrawerItem(
                    label = { Text("Import backup") },
                    selected = false,
                    onClick = onImport,
                    icon = { Icon(Icons.Default.Download, contentDescription = null) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }

            item {
                Text(
                    text = "Tap a day = tally / ✓  ·  long-press = ✗ fail / untally",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                )
            }

            item {
                Text(
                    text = "THEME",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                )
            }
            items(AppTheme.entries, key = { "theme-${it.name}" }) { theme ->
                NavigationDrawerItem(
                    label = { Text(theme.label) },
                    selected = theme == themeMode,
                    onClick = { onThemeChange(theme) },
                    icon = {
                        Icon(
                            imageVector = if (theme == themeMode) {
                                Icons.Default.RadioButtonChecked
                            } else {
                                Icons.Default.RadioButtonUnchecked
                            },
                            contentDescription = null,
                        )
                    },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun HabitDrawerItem(
    habit: Habit,
    selected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
    ) {
        NavigationDrawerItem(
            label = { Text(habit.name) },
            selected = selected,
            onClick = onSelect,
            icon = {
                Box(
                    Modifier
                        .size(16.dp)
                        .background(colorFromHex(habit.colorHex), CircleShape),
                )
            },
            badge = { Text(habit.unitLabel) },
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(4.dp))
        IconButton(onClick = onEdit) {
            Icon(
                Icons.Default.Edit,
                contentDescription = "Edit ${habit.name}",
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
