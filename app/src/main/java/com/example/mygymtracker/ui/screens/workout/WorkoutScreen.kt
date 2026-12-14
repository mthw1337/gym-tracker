package com.example.mygymtracker.ui.screens.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mygymtracker.data.local.ExerciseEntity
import com.example.mygymtracker.data.preferences.AppPreferences
import com.example.mygymtracker.ui.components.RestTimerBar
import com.example.mygymtracker.ui.components.SettingsGearButton
import com.example.mygymtracker.ui.i18n.LocalAppStrings
import com.example.mygymtracker.ui.screens.workout.components.AddExerciseDialog
import com.example.mygymtracker.ui.screens.workout.components.ExerciseBlockCard
import com.example.mygymtracker.ui.screens.workout.components.WorkoutHistoryTab
import com.example.mygymtracker.util.RestTimerManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    viewModel: WorkoutViewModel,
    timerManager: RestTimerManager,
    appPreferences: AppPreferences,
    scrollToTimerTrigger: Int = 0
) {
    val strings = LocalAppStrings.current
    val settings by appPreferences.state.collectAsState()
    val unitSystem = settings.unitSystem

    val uiState by viewModel.uiState.collectAsState()
    val workoutTypesWithGroups by viewModel.activeWorkoutTypesWithGroups.collectAsState()
    val muscleGroups by viewModel.muscleGroups.collectAsState()
    val activeExercises by viewModel.activeExercisesWithGroups.collectAsState()
    val allExercises by viewModel.allExercises.collectAsState()
    val history by viewModel.sessionHistory.collectAsState()

    val isTimerRunning by timerManager.isRunning.collectAsState()
    val remainingSeconds by timerManager.remainingSeconds.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var noteEditingExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    var workoutTypeDropdownExpanded by remember { mutableStateOf(false) }

    val workoutListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val dateFormatter = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }

    LaunchedEffect(scrollToTimerTrigger) {
        if (scrollToTimerTrigger > 0) {
            selectedTab = 0
            workoutListState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(workoutTypesWithGroups) {
        if (uiState.selectedTypeId == null && workoutTypesWithGroups.isNotEmpty()) {
            viewModel.selectWorkoutType(workoutTypesWithGroups.first().workoutType.id)
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.workoutTopBarTitle) },
                actions = { SettingsGearButton(appPreferences = appPreferences) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (selectedTab == 0) {
                if (isTimerRunning) {
                    val mins = remainingSeconds / 60
                    val secs = remainingSeconds % 60
                    ExtendedFloatingActionButton(
                        onClick = {
                            coroutineScope.launch {
                                workoutListState.animateScrollToItem(0)
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = strings.scrollToTimerDesc
                            )
                        },
                        text = {
                            Text(
                                text = String.format(Locale.getDefault(), "%02d:%02d", mins, secs),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    )
                } else {
                    FloatingActionButton(
                        onClick = {
                            coroutineScope.launch {
                                workoutListState.animateScrollToItem(0)
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = strings.scrollToTimerDesc
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(if (uiState.editingSessionId != null) strings.tabEditWorkout else strings.tabNewWorkout)
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("${strings.tabHistory} (${history.size})") }
                )
            }

            if (selectedTab == 0) {
                val selectedWorkoutTypeName = remember(workoutTypesWithGroups, uiState.selectedTypeId) {
                    workoutTypesWithGroups.find { it.workoutType.id == uiState.selectedTypeId }?.workoutType?.name
                        ?: workoutTypesWithGroups.firstOrNull()?.workoutType?.name
                        ?: ""
                }

                LazyColumn(
                    state = workoutListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.editingSessionId != null) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.editingBannerText,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    TextButton(onClick = { viewModel.cancelEditingSession() }) {
                                        Text(strings.cancel)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        RestTimerBar(timerManager = timerManager)
                    }

                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${strings.dateLabel}: ${dateFormatter.format(Date(uiState.dateMillis))}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    OutlinedButton(onClick = { showDatePicker = true }) {
                                        Icon(Icons.Default.DateRange, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.changeDate)
                                    }
                                }

                                Spacer(Modifier.height(8.dp))

                                ExposedDropdownMenuBox(
                                    expanded = workoutTypeDropdownExpanded,
                                    onExpandedChange = { workoutTypeDropdownExpanded = it },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = selectedWorkoutTypeName,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text(strings.workoutTypeLabel) },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(
                                                expanded = workoutTypeDropdownExpanded
                                            )
                                        },
                                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                                        modifier = Modifier
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                            .fillMaxWidth()
                                    )

                                    ExposedDropdownMenu(
                                        expanded = workoutTypeDropdownExpanded,
                                        onDismissRequest = { workoutTypeDropdownExpanded = false }
                                    ) {
                                        workoutTypesWithGroups.forEach { item ->
                                            DropdownMenuItem(
                                                text = { Text(item.workoutType.name) },
                                                onClick = {
                                                    viewModel.selectWorkoutType(item.workoutType.id)
                                                    workoutTypeDropdownExpanded = false
                                                },
                                                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = uiState.sessionNotes,
                                    onValueChange = { viewModel.updateSessionNotes(it) },
                                    label = { Text(strings.sessionNotesLabel) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }
                        }
                    }

                    items(uiState.exerciseBlocks, key = { it.blockId }) { block ->
                        ExerciseBlockCard(
                            block = block,
                            unitSystem = unitSystem,
                            onToggleCollapse = { viewModel.toggleBlockCollapsed(block.blockId) },
                            onRemoveBlock = { viewModel.removeExerciseBlock(block.blockId) },
                            onEditNote = { noteEditingExercise = block.exercise },
                            onFillLastSession = { viewModel.fillBlockFromLastSession(block.blockId, unitSystem) },
                            onAddSet = { viewModel.addSetToBlock(block.blockId) },
                            onRemoveSet = { idx -> viewModel.removeSetFromBlock(block.blockId, idx) },
                            onUpdateSet = { idx, w, r -> viewModel.updateSetInput(block.blockId, idx, w, r) },
                            onCopyPrevSet = { idx -> viewModel.copyFromPreviousSetInBlock(block.blockId, idx) },
                            onAddDrop = { idx -> viewModel.addDropToSet(block.blockId, idx) },
                            onRemoveDrop = { sIdx, dIdx -> viewModel.removeDropFromSet(block.blockId, sIdx, dIdx) },
                            onUpdateDrop = { sIdx, dIdx, w, r ->
                                viewModel.updateDropInput(block.blockId, sIdx, dIdx, w, r)
                            }
                        )
                    }

                    item {
                        OutlinedButton(
                            onClick = { showAddExerciseDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.addExercise)
                        }

                        Spacer(Modifier.height(12.dp))

                        Button(
                            onClick = { viewModel.saveWorkout(unitSystem) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text(
                                text = if (uiState.editingSessionId != null) {
                                    strings.saveWorkoutChanges
                                } else {
                                    strings.saveWorkout
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            } else {
                WorkoutHistoryTab(
                    history = history,
                    allExercises = allExercises,
                    unitSystem = unitSystem,
                    dateFormatter = dateFormatter,
                    onEditSession = { sessionItem ->
                        viewModel.startEditingSession(sessionItem, unitSystem)
                        selectedTab = 0
                    },
                    onDeleteSession = { sessionItem ->
                        viewModel.deleteSession(sessionItem)
                    }
                )
            }
        }
    }

    if (showAddExerciseDialog) {
        val selectedTypeWithGroups = remember(workoutTypesWithGroups, uiState.selectedTypeId) {
            workoutTypesWithGroups.find { it.workoutType.id == uiState.selectedTypeId }
        }
        AddExerciseDialog(
            activeExercises = activeExercises,
            muscleGroups = muscleGroups,
            selectedWorkoutType = selectedTypeWithGroups,
            onSelectExercise = { ex ->
                viewModel.addExerciseToWorkout(ex)
                showAddExerciseDialog = false
            },
            onDismiss = { showAddExerciseDialog = false }
        )
    }

    noteEditingExercise?.let { ex ->
        var noteText by remember(ex) { mutableStateOf(ex.notes) }
        AlertDialog(
            onDismissRequest = { noteEditingExercise = null },
            title = { Text("${strings.noteDialogTitle}: ${ex.name}") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(strings.noteDialogHint) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateExerciseNote(ex, noteText)
                    noteEditingExercise = null
                }) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { noteEditingExercise = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = uiState.dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { viewModel.updateDate(it) }
                    showDatePicker = false
                }) {
                    Text(strings.ok)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancel)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}