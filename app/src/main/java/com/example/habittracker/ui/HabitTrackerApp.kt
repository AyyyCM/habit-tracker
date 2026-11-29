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
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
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
import com.example.habittracker.data.unitLabel
import com.example.habittracker.ui.dialogs.HabitDialog
import com.example.habittracker.ui.drawer.HabitDrawer
import com.example.habittracker.ui.graph.GraphScreen
import com.example.habittracker.ui.month.MonthPagerScreen
import com.example.habittracker.ui.onboarding.OnboardingScreen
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
    ViewMode.GRAPH -> Icons.AutoMirrored.Filled.ShowChart
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitTrackerApp(state: UiState, vm: HabitViewModel) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Year and graph views run sideways (landscape) to use the full screen width;
    // the month calendar stays in the natural (unspecified) orientation.
    DisposableEffect(state.viewMode) {
        val activity = context as? ComponentActivity
        activity?.setRequestedOrientation(
            if (state.viewMode == ViewMode.MONTH) {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            } else {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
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
        Box(modifier) {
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
                        onDayTap = { vm.tapDay(state.activeHabitId!!, it) },
                        onDayLongPress = { vm.longPressDay(state.activeHabitId!!, it) },
                        onDayDoubleTap = { vm.clearDay(state.activeHabitId!!, it) },
                    )
                    ViewMode.MONTH -> MonthPagerScreen(
                        habit = state.activeHabit!!,
                        entries = state.entries,
                        onDayTap = { vm.tapDay(state.activeHabitId!!, it) },
                        onDayLongPress = { vm.longPressDay(state.activeHabitId!!, it) },
                        onDayDoubleTap = { vm.clearDay(state.activeHabitId!!, it) },
                    )
                    ViewMode.GRAPH -> GraphScreen(
                        habit = state.activeHabit!!,
                        entries = state.entries,
                    )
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
                onSelectHabit = { id ->
                    vm.setActiveHabit(id)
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
                            if (habit != null) {
                                Text("${habit.emoji} ${habit.name}  ·  ${habit.unitLabel}")
                            } else {
                                Text("Habit Calendar")
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Open habits menu")
                            }
                        },
                        actions = {
                            IconButton(onClick = {
                                val next = ViewMode.entries[(state.viewMode.ordinal + 1) % ViewMode.entries.size]
                                vm.setViewMode(next)
                            }) {
                                Icon(viewIcon(state.viewMode), contentDescription = "Switch view (year / month / graph)")
                            }
                        },
                    )
                }
            },
        ) { padding ->
            if (landscape) {
                Row(Modifier.fillMaxSize().padding(padding)) {
                    SideRail(
                        viewMode = state.viewMode,
                        onMenu = { scope.launch { drawerState.open() } },
                        onToggleView = {
                            val next = ViewMode.entries[(state.viewMode.ordinal + 1) % ViewMode.entries.size]
                            vm.setViewMode(next)
                        },
                    )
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
            onSave = { name, kind, unit, customUnit, emoji, dailyGoal, tallyStep, motivation, deterrent ->
                vm.addHabit(name, kind, unit, customUnit, emoji, dailyGoal, tallyStep, motivation, deterrent)
                showAddHabit = false
            },
        )
    }

    editingHabit?.let { editing ->
        HabitDialog(
            title = "Edit habit",
            initial = editing,
            onDismiss = { editingHabit = null },
            onSave = { name, kind, unit, customUnit, emoji, dailyGoal, tallyStep, motivation, deterrent ->
                vm.updateHabit(
                    editing.copy(
                        name = name.trim(),
                        kind = kind,
                        unit = unit,
                        customUnit = customUnit,
                        emoji = emoji,
                        dailyGoal = dailyGoal,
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

/** Slim vertical rail shown instead of the top bar in landscape: menu + view toggle. */
@Composable
private fun SideRail(
    viewMode: ViewMode,
    onMenu: () -> Unit,
    onToggleView: () -> Unit,
) {
    Column(
        Modifier
            .width(48.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onMenu) {
            Icon(Icons.Default.Menu, contentDescription = "Open habits menu")
        }
        IconButton(onClick = onToggleView) {
            Icon(viewIcon(viewMode), contentDescription = "Switch view (year / month / graph)")
        }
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
