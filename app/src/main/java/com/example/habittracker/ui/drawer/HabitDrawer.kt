package com.example.habittracker.ui.drawer

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitKind
import com.example.habittracker.data.unitLabel
import com.example.habittracker.ui.theme.AppTheme
import com.example.habittracker.viewmodel.ViewMode

/**
 * The burger-menu side drawer: the "Weekly tasks" section up top, then every
 * habit grouped into "building up" and "weening off". Tapping a habit makes
 * it the active calendar habit. Archived habits sit inside a collapsed
 * "Archive" folder until expanded.
 */
@Composable
fun HabitDrawer(
    habits: List<Habit>,
    archivedHabits: List<Habit>,
    activeHabitId: String?,
    viewMode: ViewMode,
    themeMode: AppTheme,
    onSelectHabit: (String) -> Unit,
    onShowWeek: () -> Unit,
    onAddHabit: () -> Unit,
    onEditHabit: (Habit) -> Unit,
    onUnarchive: (String) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onThemeChange: (AppTheme) -> Unit,
) {
    var archiveExpanded by remember { mutableStateOf(false) }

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
            item {
                NavigationDrawerItem(
                    label = { Text("Weekly tasks") },
                    selected = viewMode == ViewMode.WEEK,
                    onClick = onShowWeek,
                    icon = { Icon(Icons.Default.ViewWeek, contentDescription = null) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }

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
                    NavigationDrawerItem(
                        label = { Text("Archive") },
                        selected = false,
                        onClick = { archiveExpanded = !archiveExpanded },
                        icon = {
                            Icon(
                                imageVector = if (archiveExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                                contentDescription = null,
                            )
                        },
                        badge = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${archivedHabits.size}")
                                Icon(
                                    imageVector = if (archiveExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (archiveExpanded) "Collapse archive" else "Expand archive",
                                )
                            }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
                if (archiveExpanded) {
                    items(archivedHabits, key = { "archived-${it.id}" }) { habit ->
                        NavigationDrawerItem(
                            label = { Text(habit.name, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                            selected = false,
                            onClick = { onUnarchive(habit.id) },
                            icon = { Icon(Icons.Default.Archive, contentDescription = null) },
                            modifier = Modifier.padding(start = 36.dp, end = 12.dp),
                        )
                    }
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
                    text = "Pick a brush in the bottom tray — ✓ tick, ✗ cross, ⌫ rubber — then tap a day to apply it",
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
                Text(habit.emoji, style = MaterialTheme.typography.titleMedium)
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
