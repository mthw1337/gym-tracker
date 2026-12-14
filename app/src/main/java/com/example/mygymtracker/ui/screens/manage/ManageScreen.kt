package com.example.mygymtracker.ui.screens.manage

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mygymtracker.data.local.ExerciseWithMuscleGroups
import com.example.mygymtracker.data.local.MuscleGroupEntity
import com.example.mygymtracker.data.local.WorkoutTypeWithMuscleGroups
import com.example.mygymtracker.data.preferences.AppPreferences
import com.example.mygymtracker.ui.components.SettingsGearButton
import com.example.mygymtracker.ui.i18n.LocalAppStrings

private val FavoriteStarColor = Color(0xFFFFB300)
private const val FILTER_ARCHIVED_ID = -1L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageScreen(
    viewModel: ManageViewModel,
    appPreferences: AppPreferences
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val exercisesWithGroups by viewModel.allExercisesWithGroups.collectAsState()
    val muscleGroups by viewModel.allMuscleGroups.collectAsState()
    val workoutTypesWithGroups by viewModel.allWorkoutTypesWithGroups.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val exercisePendingDeletion by viewModel.exercisePendingDeletion.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedMuscleFilterId by remember { mutableStateOf<Long?>(null) }

    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var editingExerciseItem by remember { mutableStateOf<ExerciseWithMuscleGroups?>(null) }

    var showAddTypeDialog by remember { mutableStateOf(false) }
    var editingTypeItem by remember { mutableStateOf<WorkoutTypeWithMuscleGroups?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { viewModel.exportJson(context, it) } }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.importJson(context, it) } }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let { viewModel.exportCsv(context, it) } }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.manageTopBarTitle) },
                actions = { SettingsGearButton(appPreferences = appPreferences) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings.tabExercises) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(strings.tabTypes) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(strings.tabBackup) })
            }

            when (selectedTab) {
                0 -> {
                    val exerciseComparator = remember {
                        compareByDescending<ExerciseWithMuscleGroups> { it.exercise.isFavorite }
                            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.exercise.name }
                    }
                    val activeExercises = remember(exercisesWithGroups, exerciseComparator) {
                        exercisesWithGroups
                            .filter { !it.exercise.isArchived }
                            .sortedWith(exerciseComparator)
                    }
                    val archivedExercises = remember(exercisesWithGroups, exerciseComparator) {
                        exercisesWithGroups
                            .filter { it.exercise.isArchived }
                            .sortedWith(exerciseComparator)
                    }

                    LaunchedEffect(archivedExercises.isEmpty()) {
                        if (archivedExercises.isEmpty() && selectedMuscleFilterId == FILTER_ARCHIVED_ID) {
                            selectedMuscleFilterId = null
                        }
                    }

                    val displayedGroups = remember(muscleGroups, selectedMuscleFilterId) {
                        when (selectedMuscleFilterId) {
                            null -> muscleGroups
                            FILTER_ARCHIVED_ID -> emptyList()
                            else -> muscleGroups.filter { it.id == selectedMuscleFilterId }
                        }
                    }
                    val ungroupedActiveExercises = remember(activeExercises) {
                        activeExercises.filter { it.muscleGroups.isEmpty() }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Button(
                                onClick = { showAddExerciseDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.addExercise)
                            }
                        }

                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedMuscleFilterId == null,
                                        onClick = { selectedMuscleFilterId = null },
                                        label = { Text("${strings.all} (${activeExercises.size})") }
                                    )
                                }
                                items(muscleGroups, key = { it.id }) { group ->
                                    FilterChip(
                                        selected = selectedMuscleFilterId == group.id,
                                        onClick = { selectedMuscleFilterId = group.id },
                                        label = { Text(strings.localizeMuscleGroup(group.name)) }
                                    )
                                }
                                if (archivedExercises.isNotEmpty()) {
                                    item(key = "chip_archived") {
                                        FilterChip(
                                            selected = selectedMuscleFilterId == FILTER_ARCHIVED_ID,
                                            onClick = { selectedMuscleFilterId = FILTER_ARCHIVED_ID },
                                            label = { Text("${strings.archivedCategory} (${archivedExercises.size})") }
                                        )
                                    }
                                }
                            }
                        }

                        displayedGroups.forEach { group ->
                            val matching = activeExercises.filter { item ->
                                item.muscleGroups.any { it.id == group.id }
                            }
                            if (matching.isNotEmpty()) {
                                item(key = "header_${group.id}") {
                                    Text(
                                        text = strings.localizeMuscleGroup(group.name),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                    )
                                }
                                items(
                                    items = matching,
                                    key = { "grp_${group.id}_ex_${it.exercise.id}" }
                                ) { item ->
                                    ExerciseManageCard(
                                        item = item,
                                        onToggleFavorite = { viewModel.toggleFavoriteExercise(item.exercise) },
                                        onEdit = { editingExerciseItem = item },
                                        onToggleArchive = { viewModel.toggleArchiveExercise(item.exercise) },
                                        onDelete = { viewModel.requestDeleteExercise(item.exercise) }
                                    )
                                }
                            }
                        }

                        if (selectedMuscleFilterId == null && ungroupedActiveExercises.isNotEmpty()) {
                            item(key = "header_ungrouped") {
                                Text(
                                    text = strings.otherExercisesLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                )
                            }
                            items(
                                items = ungroupedActiveExercises,
                                key = { "ungrouped_ex_${it.exercise.id}" }
                            ) { item ->
                                ExerciseManageCard(
                                    item = item,
                                    onToggleFavorite = { viewModel.toggleFavoriteExercise(item.exercise) },
                                    onEdit = { editingExerciseItem = item },
                                    onToggleArchive = { viewModel.toggleArchiveExercise(item.exercise) },
                                    onDelete = { viewModel.requestDeleteExercise(item.exercise) }
                                )
                            }
                        }

                        if ((selectedMuscleFilterId == null || selectedMuscleFilterId == FILTER_ARCHIVED_ID) &&
                            archivedExercises.isNotEmpty()
                        ) {
                            item(key = "header_archived") {
                                Text(
                                    text = strings.archivedCategory,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)
                                )
                            }
                            items(
                                items = archivedExercises,
                                key = { "archived_ex_${it.exercise.id}" }
                            ) { item ->
                                ExerciseManageCard(
                                    item = item,
                                    onToggleFavorite = { viewModel.toggleFavoriteExercise(item.exercise) },
                                    onEdit = { editingExerciseItem = item },
                                    onToggleArchive = { viewModel.toggleArchiveExercise(item.exercise) },
                                    onDelete = { viewModel.requestDeleteExercise(item.exercise) }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Button(
                                onClick = { showAddTypeDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.addWorkoutType)
                            }
                        }

                        items(workoutTypesWithGroups, key = { it.workoutType.id }) { item ->
                            val type = item.workoutType
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (type.isArchived) 0.55f else 1f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (type.isArchived) "${type.name} (${strings.archivedCategory})" else type.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (item.muscleGroups.isNotEmpty()) {
                                                item.muscleGroups.joinToString(" • ") { strings.localizeMuscleGroup(it.name) }
                                            } else {
                                                strings.noAssignedMuscleGroups
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (item.muscleGroups.isNotEmpty()) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    IconButton(onClick = { editingTypeItem = item }) {
                                        Icon(Icons.Default.Edit, contentDescription = strings.edit)
                                    }
                                    IconButton(onClick = { viewModel.toggleArchiveWorkoutType(type) }) {
                                        Icon(
                                            imageVector = if (type.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                                            contentDescription = if (type.isArchived) strings.unarchiveDesc else strings.archiveDesc
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = strings.backupHeading,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.backupDescription,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = { exportJsonLauncher.launch("MyGymTracker_backup.json") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.exportJsonButton)
                        }
                        OutlinedButton(
                            onClick = { importJsonLauncher.launch(arrayOf("application/json")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.importJsonButton)
                        }
                        OutlinedButton(
                            onClick = { exportCsvLauncher.launch("MyGymTracker_treningi.csv") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.exportCsvButton)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.restoreDefaultDictionaries() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.restoreDefaultsButton)
                        }
                    }
                }
            }
        }
    }

    if (showAddExerciseDialog) {
        ExerciseEditDialog(
            title = strings.newExerciseTitle,
            initialName = "",
            initialNotes = "",
            allMuscleGroups = muscleGroups,
            initialSelectedGroupIds = emptySet(),
            onDismiss = { showAddExerciseDialog = false },
            onConfirm = { name, notes, groupIds ->
                viewModel.addExercise(name, notes, groupIds)
                showAddExerciseDialog = false
            }
        )
    }

    editingExerciseItem?.let { item ->
        ExerciseEditDialog(
            title = strings.editExerciseTitle,
            initialName = item.exercise.name,
            initialNotes = item.exercise.notes,
            allMuscleGroups = muscleGroups,
            initialSelectedGroupIds = item.muscleGroups.map { it.id }.toSet(),
            onDismiss = { editingExerciseItem = null },
            onConfirm = { name, notes, groupIds ->
                viewModel.updateExerciseWithGroups(
                    item.exercise.copy(name = name.trim(), notes = notes.trim()),
                    groupIds
                )
                editingExerciseItem = null
            }
        )
    }

    exercisePendingDeletion?.let { ex ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissDeleteExerciseDialog() },
            title = { Text(strings.deleteExerciseTitle) },
            text = {
                Text(strings.deleteExerciseConfirm(ex.name))
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmDeleteExercise(ex) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissDeleteExerciseDialog() }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showAddTypeDialog) {
        WorkoutTypeEditDialog(
            title = strings.newWorkoutTypeTitle,
            initialName = "",
            allMuscleGroups = muscleGroups,
            initialSelectedGroupIds = emptySet(),
            onDismiss = { showAddTypeDialog = false },
            onConfirm = { name, groupIds ->
                viewModel.addWorkoutTypeWithGroups(name, groupIds)
                showAddTypeDialog = false
            }
        )
    }

    editingTypeItem?.let { item ->
        WorkoutTypeEditDialog(
            title = strings.editWorkoutTypeTitle,
            initialName = item.workoutType.name,
            allMuscleGroups = muscleGroups,
            initialSelectedGroupIds = item.muscleGroups.map { it.id }.toSet(),
            onDismiss = { editingTypeItem = null },
            onConfirm = { name, groupIds ->
                viewModel.updateWorkoutTypeWithGroups(
                    item.workoutType.copy(name = name.trim()),
                    groupIds
                )
                editingTypeItem = null
            }
        )
    }
}

@Composable
private fun ExerciseManageCard(
    item: ExerciseWithMuscleGroups,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (item.exercise.isArchived) 0.65f else 1f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.exercise.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (item.muscleGroups.isNotEmpty() && (item.exercise.isArchived || item.muscleGroups.size > 1)) {
                    Text(
                        text = item.muscleGroups.joinToString(" • ") { strings.localizeMuscleGroup(it.name) },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                if (item.exercise.notes.isNotBlank()) {
                    Text(
                        text = item.exercise.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!item.exercise.isArchived) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (item.exercise.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (item.exercise.isFavorite) strings.removeFavoriteDesc else strings.addFavoriteDesc,
                        tint = if (item.exercise.isFavorite) FavoriteStarColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = strings.edit)
            }
            IconButton(onClick = onToggleArchive) {
                Icon(
                    imageVector = if (item.exercise.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                    contentDescription = if (item.exercise.isArchived) strings.unarchiveDesc else strings.archiveDesc
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = strings.delete,
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseEditDialog(
    title: String,
    initialName: String,
    initialNotes: String,
    allMuscleGroups: List<MuscleGroupEntity>,
    initialSelectedGroupIds: Set<Long>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, List<Long>) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initialName) }
    var notes by remember { mutableStateOf(initialNotes) }
    var selectedIds by remember { mutableStateOf(initialSelectedGroupIds) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.exerciseNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = strings.exerciseMuscleGroupsHint,
                    style = MaterialTheme.typography.labelMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    allMuscleGroups.forEach { group ->
                        val isSelected = selectedIds.contains(group.id)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedIds = if (isSelected) {
                                    selectedIds - group.id
                                } else {
                                    selectedIds + group.id
                                }
                            },
                            label = { Text(strings.localizeMuscleGroup(group.name)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.exerciseNotesOptional) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name, notes, selectedIds.toList()) }
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkoutTypeEditDialog(
    title: String,
    initialName: String,
    allMuscleGroups: List<MuscleGroupEntity>,
    initialSelectedGroupIds: Set<Long>,
    onDismiss: () -> Unit,
    onConfirm: (String, List<Long>) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initialName) }
    var selectedIds by remember { mutableStateOf(initialSelectedGroupIds) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.workoutTypeNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = strings.workoutTypeGroupsHint,
                    style = MaterialTheme.typography.labelMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    allMuscleGroups.forEach { group ->
                        val isSelected = selectedIds.contains(group.id)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedIds = if (isSelected) {
                                    selectedIds - group.id
                                } else {
                                    selectedIds + group.id
                                }
                            },
                            label = { Text(strings.localizeMuscleGroup(group.name)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name, selectedIds.toList()) }
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}