package com.example.habittracker.ui

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.habittracker.data.Habit
import com.example.habittracker.data.TallyStats
import com.example.habittracker.data.unitLabel
import com.example.habittracker.ui.common.ProgressShootBar
import com.example.habittracker.ui.dialogs.HabitDialog
import com.example.habittracker.ui.drawer.HabitDrawer
import com.example.habittracker.ui.graph.GraphScreen
import com.example.habittracker.ui.month.MonthPagerScreen
import com.example.habittracker.ui.onboarding.OnboardingScreen
import com.example.habittracker.ui.week.WeekScreen
import com.example.habittracker.ui.year.YearGridScreen
import com.example.habittracker.viewmodel.HabitViewModel
import com.example.habittracker.viewmodel.UiState
import com.example.habittracker.viewmodel.ViewMode
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.launch

private fun viewIcon(mode: ViewMode) = when (mode) {
    ViewMode.YEAR -> Icons.Default.GridView
    ViewMode.MONTH -> Icons.Default.CalendarMonth
    ViewMode.WEEK -> Icons.Default.ViewWeek
    ViewMode.GRAPH -> Icons.AutoMirrored.Filled.ShowChart
}

/** The calendar views the top-right button cycles through; the week page is a burger-menu section, not a cycle step. */
private val calendarViews = listOf(ViewMode.YEAR, ViewMode.MONTH, ViewMode.GRAPH)

private fun nextView(current: ViewMode): ViewMode {
    val i = calendarViews.indexOf(current)
    return calendarViews[(i + 1).coerceAtLeast(0) % calendarViews.size]
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitTrackerApp(state: UiState, vm: HabitViewModel) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Year and graph views run sideways (landscape) to use the full screen width;
    // the month calendar and the week page stay in the natural (unspecified) orientation.
    DisposableEffect(state.viewMode) {
        val activity = context as? ComponentActivity
        activity?.setRequestedOrientation(
            if (state.viewMode == ViewMode.YEAR || state.viewMode == ViewMode.GRAPH) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        )
        onDispose {
            activity?.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
        }
    }

    var year by remember { mutableIntStateOf(LocalDate.now().year) }
    var showAddHabit by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }

    // Backup export/import state.
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf(false) }
    var pendingImportBlob by remember { mutableStateOf<ByteArray?>(null) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val blob = uri?.let { context.contentResolver.openInputStream(it)?.use { s -> s.readBytes() } }
        if (blob != null) {
            pendingImportBlob = blob
            importError = false
            showImportDialog = true
        }
    }

    // First launch with an empty store: onboarding instead of the calendar.
    if (state.loaded && state.habits.isEmpty() && state.archivedHabits.isEmpty()) {
        OnboardingScreen(
            onSave = { name, kind, unit, customUnit, emoji, dailyGoal, tallyStep, motivation, deterrent ->
                vm.addHabit(name, kind, unit, customUnit, emoji, dailyGoal, tallyStep, motivation, deterrent)
            },
        )
        return
    }

    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    @Composable
    fun Content(modifier: Modifier) {
        Column(modifier) {
            // Cuphead-style boot bar: shoots from 0 to today's year progress on open.
            // Hidden on the week page — there each pill is its own loading bar.
            val habit = state.activeHabit
            if (state.loaded && habit != null && state.viewMode != ViewMode.WEEK) {
                val todayEpochDay = LocalDate.now().toEpochDay()
                val progress = remember(habit.id, state.entries, todayEpochDay) {
                    TallyStats.yearProgress(habit, state.entries, todayEpochDay)
                }
                ProgressShootBar(progress)
            }
            Box(Modifier.weight(1f)) {
                when {
                    !state.loaded -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    state.activeHabit == null -> Text(
                        "No habits yet — open the ☰ menu and add one.",
                        Modifier.align(Alignment.Center),
                    )
                    else -> when (state.viewMode) {
                        ViewMode.YEAR -> YearGridScreen(
                            habit = state.activeHabit!!,
                            year = year,
                            entries = state.entries,
                            onYearChange = { year = it },
                            brush = state.brush,
                            onBrushChange = { vm.setBrush(it) },
                            onDayMark = { vm.markDay(state.activeHabitId!!, it) },
                        )
                        ViewMode.MONTH -> MonthPagerScreen(
                            habit = state.activeHabit!!,
                            entries = state.entries,
                            brush = state.brush,
                            onBrushChange = { vm.setBrush(it) },
                            onDayMark = { vm.markDay(state.activeHabitId!!, it) },
                        )
                        ViewMode.WEEK -> WeekScreen(
                            habits = state.habits,
                            entries = state.entries,
                            onTap = { vm.tapToday(it) },
                            onLongPress = { vm.longPressToday(it) },
                        )
                        ViewMode.GRAPH -> GraphScreen(
                            habit = state.activeHabit!!,
                            entries = state.entries,
                        )
                    }
                }
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            HabitDrawer(
                habits = state.habits,
                archivedHabits = state.archivedHabits,
                activeHabitId = state.activeHabitId,
                themeMode = state.themeMode,
                viewMode = state.viewMode,
                onSelectHabit = { id ->
                    vm.setActiveHabit(id)
                    // Picking a habit leaves the week page for its calendar.
                    if (state.viewMode == ViewMode.WEEK) vm.setViewMode(ViewMode.MONTH)
                    scope.launch { drawerState.close() }
                },
                onShowWeek = {
                    vm.setViewMode(ViewMode.WEEK)
                    scope.launch { drawerState.close() }
                },
                onAddHabit = { showAddHabit = true },
                onEditHabit = { editingHabit = it },
                onUnarchive = { id -> vm.unarchiveHabit(id) },
                onExport = { showExportDialog = true },
                onImport = { importLauncher.launch(arrayOf("*/*")) },
                onThemeChange = { vm.setThemeMode(it) },
            )
        },
    ) {
        Scaffold(
            topBar = {
                // In landscape the top bar is replaced by the slim side rail below.
                if (!landscape) {
                    TopAppBar(
                        title = {
                            val habit = state.activeHabit
                            when {
                                state.viewMode == ViewMode.WEEK -> Text("Weekly tasks")
                                habit != null -> Text("${habit.emoji} ${habit.name}  ·  ${habit.unitLabel}")
                                else -> Text("Habit Calendar")
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Open habits menu")
                            }
                        },
                        actions = {
                            IconButton(onClick = { vm.setViewMode(nextView(state.viewMode)) }) {
                                Icon(viewIcon(state.viewMode), contentDescription = "Switch view (year / month / graph)")
                            }
                        },
                    )
                }
            },
        ) { padding ->
            if (landscape) {
                Row(Modifier.fillMaxSize().padding(padding)) {
                    NavigationRail {
                        NavigationRailItem(
                            selected = false,
                            onClick = { scope.launch { drawerState.open() } },
                            icon = { Icon(Icons.Default.Menu, contentDescription = "Open habits menu") },
                            label = { Text("Habits") },
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = { vm.setViewMode(nextView(state.viewMode)) },
                            icon = { Icon(viewIcon(state.viewMode), contentDescription = "Switch view (year / month / graph)") },
                            label = { Text("View") },
                        )
                    }
                    Content(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Content(Modifier.fillMaxSize().padding(padding))
            }
        }
    }

    if (showAddHabit) {
        HabitDialog(
            title = "New habit",
            onDismiss = { showAddHabit = false },
            onSave = { name, kind, unit, customUnit, emoji, dailyGoal, tallyStep, motivation, deterrent, weeklyGoal ->
                vm.addHabit(name, kind, unit, customUnit, emoji, dailyGoal, tallyStep, motivation, deterrent, weeklyGoal)
                showAddHabit = false
            },
        )
    }

    editingHabit?.let { editing ->
        HabitDialog(
            title = "Edit habit",
            initial = editing,
            onDismiss = { editingHabit = null },
            onSave = { name, kind, unit, customUnit, emoji, dailyGoal, tallyStep, motivation, deterrent, weeklyGoal ->
                vm.updateHabit(
                    editing.copy(
                        name = name.trim(),
                        kind = kind,
                        unit = unit,
                        customUnit = customUnit,
                        emoji = emoji,
                        dailyGoal = dailyGoal,
                        weeklyGoal = weeklyGoal,
                        tallyStep = tallyStep,
                        motivation = motivation.trim(),
                        deterrent = deterrent.trim(),
                    )
                )
                editingHabit = null
            },
            onDelete = {
                vm.deleteHabit(editing.id)
                editingHabit = null
            },
            onArchive = {
                vm.archiveHabit(editing.id)
                editingHabit = null
            },
        )
    }

    // Export: password-encrypt the store and share the file.
    if (showExportDialog) {
        PasswordDialog(
            title = "Export backup",
            confirmLabel = "Export",
            onDismiss = { showExportDialog = false },
            onConfirm = { password ->
                showExportDialog = false
                val blob = vm.exportBackup(password)
                val dir = File(context.cacheDir, "backups").apply { mkdirs() }
                val file = File(dir, "habit-backup-${LocalDate.now()}.bin")
                file.writeBytes(blob)
                val uri: Uri = FileProvider.getUriForFile(context, "com.example.habittracker.fileprovider", file)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "application/octet-stream"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(send, "Save habit backup"))
            },
        )
    }

    // Import: decrypt a picked file with its password and replace the store.
    if (showImportDialog) {
        var password by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false; importError = false },
            title = { Text("Import backup") },
            text = {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Backup password") },
                    singleLine = true,
                    isError = importError,
                    supportingText = { if (importError) Text("Wrong password or not a valid backup file") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = password.isNotEmpty(),
                    onClick = {
                        val blob = pendingImportBlob
                        if (blob != null && vm.importBackup(blob, password)) {
                            showImportDialog = false
                            importError = false
                        } else {
                            importError = true
                        }
                    },
                ) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false; importError = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun PasswordDialog(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Backup password") },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),
            )
        },
        confirmButton = {
            TextButton(enabled = password.isNotEmpty(), onClick = { onConfirm(password) }) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
