package com.example.mygymtracker.ui.screens.workout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.mygymtracker.data.local.ExerciseEntity
import com.example.mygymtracker.data.local.ExerciseWithMuscleGroups
import com.example.mygymtracker.data.local.MuscleGroupEntity
import com.example.mygymtracker.data.local.SessionWithSets
import com.example.mygymtracker.data.local.WorkoutSetEntity
import com.example.mygymtracker.data.preferences.AppPreferences
import com.example.mygymtracker.ui.components.RestTimerBar
import com.example.mygymtracker.ui.components.SettingsGearButton
import com.example.mygymtracker.ui.i18n.LocalAppStrings
import com.example.mygymtracker.util.RestTimerManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FavoriteStarColor = Color(0xFFFFB300)

private fun formatWeight(weight: Double): String =
    weight.toString().removeSuffix(".0")

private fun formatSetLineWithDrops(entries: List<WorkoutSetEntity>): String {
    val sorted = entries.sortedBy { it.dropOrder }
    val main = sorted.find { !it.isDropSet } ?: sorted.first()
    val drops = sorted.filter { it.isDropSet }
    val mainStr = "${formatWeight(main.weightKg)}kg × ${main.reps}"
    return if (drops.isEmpty()) {
        mainStr
    } else {
        val dropsStr = drops.joinToString(" → ") { "drop ${formatWeight(it.weightKg)}kg × ${it.reps}" }
        "$mainStr → $dropsStr"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    viewModel: WorkoutViewModel,
    timerManager: RestTimerManager,
    appPreferences: AppPreferences,
    scrollToTimerTrigger: Int = 0
) {
    val strings = LocalAppStrings.current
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

    var selectedHistorySession by remember { mutableStateOf<SessionWithSets?>(null) }
    var sessionPendingDeletion by remember { mutableStateOf<SessionWithSets?>(null) }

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
                            onToggleCollapse = { viewModel.toggleBlockCollapsed(block.blockId) },
                            onRemoveBlock = { viewModel.removeExerciseBlock(block.blockId) },
                            onEditNote = { noteEditingExercise = block.exercise },
                            onFillLastSession = { viewModel.fillBlockFromLastSession(block.blockId) },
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
                            onClick = { viewModel.saveWorkout() },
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
                val exerciseMap = remember(allExercises) { allExercises.associateBy { it.id } }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (history.isEmpty()) {
                        item {
                            Text(
                                text = strings.noSavedWorkouts,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(history, key = { it.session.id }) { sessionItem ->
                        val exerciseCount = remember(sessionItem.sets) {
                            sessionItem.sets.map { it.exerciseOrder to it.exerciseId }.distinct().size
                        }
                        val mainSetCount = remember(sessionItem.sets) {
                            sessionItem.sets.count { !it.isDropSet }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedHistorySession = sessionItem }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${sessionItem.workoutType.name} • ${dateFormatter.format(Date(sessionItem.session.dateMillis))}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${strings.exercisesCountLabel}: $exerciseCount • ${strings.setsCountLabel}: $mainSetCount",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (sessionItem.session.notes.isNotBlank()) {
                                        Text(
                                            text = sessionItem.session.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.startEditingSession(sessionItem)
                                        selectedTab = 0
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = strings.edit)
                                }
                                IconButton(
                                    onClick = { sessionPendingDeletion = sessionItem }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = strings.delete,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                selectedHistorySession?.let { sessionItem ->
                    AlertDialog(
                        onDismissRequest = { selectedHistorySession = null },
                        title = {
                            Column {
                                Text(
                                    text = "${sessionItem.workoutType.name} • ${dateFormatter.format(Date(sessionItem.session.dateMillis))}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (sessionItem.session.notes.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = sessionItem.session.notes,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        text = {
                            Column(
                                modifier = Modifier.verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val grouped = sessionItem.sets
                                    .sortedWith(compareBy({ it.exerciseOrder }, { it.setNumber }, { it.dropOrder }))
                                    .groupBy { it.exerciseOrder to it.exerciseId }

                                grouped.forEach { (key, sets) ->
                                    val exName = exerciseMap[key.second]?.name ?: "Exercise #${key.second}"
                                    val bySetNum = sets.groupBy { it.setNumber }.toSortedMap()

                                    Column {
                                        Text(
                                            text = exName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        bySetNum.forEach { (setNum, entries) ->
                                            Text(
                                                text = "$setNum. ${formatSetLineWithDrops(entries)}",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    viewModel.startEditingSession(sessionItem)
                                    selectedHistorySession = null
                                    selectedTab = 0
                                }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.edit)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { selectedHistorySession = null }) {
                                Text(strings.close)
                            }
                        }
                    )
                }

                sessionPendingDeletion?.let { sessionItem ->
                    AlertDialog(
                        onDismissRequest = { sessionPendingDeletion = null },
                        title = { Text(strings.deleteWorkoutTitle) },
                        text = {
                            Text(
                                strings.deleteWorkoutConfirm(
                                    sessionItem.workoutType.name,
                                    dateFormatter.format(Date(sessionItem.session.dateMillis))
                                )
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    viewModel.deleteSession(sessionItem)
                                    if (selectedHistorySession?.session?.id == sessionItem.session.id) {
                                        selectedHistorySession = null
                                    }
                                    sessionPendingDeletion = null
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                )
                            ) {
                                Text(strings.delete)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { sessionPendingDeletion = null }) {
                                Text(strings.cancel)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAddExerciseDialog) {
        var searchQuery by remember { mutableStateOf("") }
        var selectedGroupId by remember { mutableStateOf<Long?>(null) }

        val selectedTypeWithGroups = remember(workoutTypesWithGroups, uiState.selectedTypeId) {
            workoutTypesWithGroups.find { it.workoutType.id == uiState.selectedTypeId }
        }
        val targetGroupIds = remember(selectedTypeWithGroups) {
            selectedTypeWithGroups?.muscleGroups?.map { it.id }?.toSet() ?: emptySet()
        }

        val (suggestedGroups, otherGroups) = remember(muscleGroups, targetGroupIds) {
            if (targetGroupIds.isEmpty()) {
                emptyList<MuscleGroupEntity>() to muscleGroups
            } else {
                muscleGroups.partition { targetGroupIds.contains(it.id) }
            }
        }
        val orderedMuscleGroups = remember(suggestedGroups, otherGroups) {
            suggestedGroups + otherGroups
        }

        val favoriteFirstComparator = remember {
            compareByDescending<ExerciseWithMuscleGroups> { it.exercise.isFavorite }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.exercise.name }
        }

        val matchingSearchExercises = remember(activeExercises, searchQuery, favoriteFirstComparator) {
            activeExercises
                .filter { it.exercise.name.contains(searchQuery, ignoreCase = true) }
                .sortedWith(favoriteFirstComparator)
        }

        val ungroupedExercises = remember(matchingSearchExercises) {
            matchingSearchExercises.filter { it.muscleGroups.isEmpty() }
        }

        AlertDialog(
            onDismissRequest = { showAddExerciseDialog = false },
            title = { Text(strings.chooseExerciseTitle) },
            text = {
                Column {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text(strings.searchExerciseHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedGroupId == null,
                                onClick = { selectedGroupId = null },
                                label = { Text(strings.all) }
                            )
                        }
                        items(orderedMuscleGroups, key = { it.id }) { group ->
                            FilterChip(
                                selected = selectedGroupId == group.id,
                                onClick = { selectedGroupId = group.id },
                                label = { Text(strings.localizeMuscleGroup(group.name)) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.height(340.dp)) {
                        if (selectedGroupId != null) {
                            val selectedGroup = muscleGroups.find { it.id == selectedGroupId }
                            if (selectedGroup != null) {
                                val matching = matchingSearchExercises.filter { item ->
                                    item.muscleGroups.any { it.id == selectedGroup.id }
                                }
                                addCategorySection(
                                    groupTitle = strings.localizeMuscleGroup(selectedGroup.name),
                                    groupId = selectedGroup.id,
                                    exercises = matching,
                                    isPrimaryHighlight = true,
                                    onSelectExercise = { ex ->
                                        viewModel.addExerciseToWorkout(ex)
                                        showAddExerciseDialog = false
                                    }
                                )
                            }
                        } else {
                            val visibleSuggestedGroups = suggestedGroups.filter { group ->
                                matchingSearchExercises.any { ex -> ex.muscleGroups.any { it.id == group.id } }
                            }
                            if (visibleSuggestedGroups.isNotEmpty()) {
                                item(key = "dlg_section_suggested") {
                                    Text(
                                        text = "${strings.suggestedForLabel}: ${selectedTypeWithGroups?.workoutType?.name ?: ""}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                    )
                                }
                                visibleSuggestedGroups.forEach { group ->
                                    val matching = matchingSearchExercises.filter { item ->
                                        item.muscleGroups.any { it.id == group.id }
                                    }
                                    addCategorySection(
                                        groupTitle = strings.localizeMuscleGroup(group.name),
                                        groupId = group.id,
                                        exercises = matching,
                                        isPrimaryHighlight = true,
                                        onSelectExercise = { ex ->
                                            viewModel.addExerciseToWorkout(ex)
                                            showAddExerciseDialog = false
                                        }
                                    )
                                }
                            }

                            val visibleOtherGroups = otherGroups.filter { group ->
                                matchingSearchExercises.any { ex -> ex.muscleGroups.any { it.id == group.id } }
                            }
                            if (visibleOtherGroups.isNotEmpty()) {
                                if (visibleSuggestedGroups.isNotEmpty()) {
                                    item(key = "dlg_section_other") {
                                        Text(
                                            text = strings.otherMuscleGroupsLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)
                                        )
                                    }
                                }
                                visibleOtherGroups.forEach { group ->
                                    val matching = matchingSearchExercises.filter { item ->
                                        item.muscleGroups.any { it.id == group.id }
                                    }
                                    addCategorySection(
                                        groupTitle = strings.localizeMuscleGroup(group.name),
                                        groupId = group.id,
                                        exercises = matching,
                                        isPrimaryHighlight = visibleSuggestedGroups.isEmpty(),
                                        onSelectExercise = { ex ->
                                            viewModel.addExerciseToWorkout(ex)
                                            showAddExerciseDialog = false
                                        }
                                    )
                                }
                            }

                            if (ungroupedExercises.isNotEmpty()) {
                                item(key = "dlg_header_ungrouped") {
                                    Text(
                                        text = strings.otherExercisesLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                                    )
                                }
                                items(
                                    items = ungroupedExercises,
                                    key = { "dlg_ungrouped_ex_${it.exercise.id}" }
                                ) { item ->
                                    ExerciseDialogRow(
                                        item = item,
                                        onSelect = {
                                            viewModel.addExerciseToWorkout(item.exercise)
                                            showAddExerciseDialog = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddExerciseDialog = false }) {
                    Text(strings.cancel)
                }
            }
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

private fun LazyListScope.addCategorySection(
    groupTitle: String,
    groupId: Long,
    exercises: List<ExerciseWithMuscleGroups>,
    isPrimaryHighlight: Boolean,
    onSelectExercise: (ExerciseEntity) -> Unit
) {
    if (exercises.isEmpty()) return
    item(key = "dlg_header_$groupId") {
        Text(
            text = groupTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (isPrimaryHighlight) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
        )
    }
    items(
        items = exercises,
        key = { "dlg_grp_${groupId}_ex_${it.exercise.id}" }
    ) { item ->
        ExerciseDialogRow(
            item = item,
            onSelect = { onSelectExercise(item.exercise) }
        )
    }
}

@Composable
private fun ExerciseDialogRow(
    item: ExerciseWithMuscleGroups,
    onSelect: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.exercise.isFavorite) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = FavoriteStarColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = item.exercise.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (item.exercise.isFavorite) FontWeight.SemiBold else FontWeight.Normal
                )
            }
            if (item.muscleGroups.size > 1) {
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
    }
}

@Composable
private fun ExerciseBlockCard(
    block: ExerciseBlockDraft,
    onToggleCollapse: () -> Unit,
    onRemoveBlock: () -> Unit,
    onEditNote: () -> Unit,
    onFillLastSession: () -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: (Int) -> Unit,
    onUpdateSet: (Int, String?, String?) -> Unit,
    onCopyPrevSet: (Int) -> Unit,
    onAddDrop: (Int) -> Unit,
    onRemoveDrop: (Int, Int) -> Unit,
    onUpdateDrop: (Int, Int, String?, String?) -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (block.isCollapsed) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = block.exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    block.personalBestSet?.let { pb ->
                        Text(
                            text = "PB: ${formatWeight(pb.weightKg)}kg×${pb.reps}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                IconButton(onClick = onToggleCollapse) {
                    Icon(
                        imageVector = if (block.isCollapsed) Icons.Default.ExpandMore else Icons.Default.CheckCircle,
                        contentDescription = if (block.isCollapsed) strings.expandExerciseDesc else strings.collapseExerciseDesc,
                        tint = if (block.isCollapsed) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                if (!block.isCollapsed) {
                    IconButton(onClick = onEditNote) {
                        Icon(Icons.Default.EditNote, contentDescription = strings.editNoteDesc)
                    }
                    IconButton(onClick = onRemoveBlock) {
                        Icon(Icons.Default.Delete, contentDescription = strings.removeExerciseDesc)
                    }
                }
            }

            if (block.isCollapsed) {
                val filledSetsSummary = block.sets.mapNotNull { set ->
                    val w = set.weightInput.trim()
                    val r = set.repsInput.trim()
                    if (w.isNotEmpty() && r.isNotEmpty()) {
                        val validDrops = set.drops.filter {
                            it.weightInput.trim().isNotEmpty() && it.repsInput.trim().isNotEmpty()
                        }
                        if (validDrops.isEmpty()) {
                            "${w}kg×${r}"
                        } else {
                            val dStr = validDrops.joinToString("→") { "${it.weightInput.trim()}kg×${it.repsInput.trim()}" }
                            "${w}kg×${r}→$dStr"
                        }
                    } else null
                }
                Text(
                    text = if (filledSetsSummary.isNotEmpty()) {
                        "${strings.finishedSummaryPrefix} • ${filledSetsSummary.joinToString(" | ")}"
                    } else {
                        "${strings.finishedSummaryPrefix} • ${strings.finishedExpandHint}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (block.exercise.notes.isNotBlank()) {
                    Text(
                        text = "${strings.notePrefix}: ${block.exercise.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (block.previousSets.isNotEmpty()) {
                    val bySetNum = block.previousSets.groupBy { it.setNumber }.toSortedMap()
                    val prevText = bySetNum.values.joinToString(" | ") { entries ->
                        val main = entries.find { !it.isDropSet } ?: entries.first()
                        val dropCount = entries.count { it.isDropSet }
                        val base = "${formatWeight(main.weightKg)}kg×${main.reps}"
                        if (dropCount > 0) "$base (+${dropCount} drop)" else base
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${strings.lastSessionPrefix}: $prevText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onFillLastSession) {
                            Icon(Icons.Default.History, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(strings.fillLastSession)
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                block.sets.forEachIndexed { index, setDraft ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${index + 1}.",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.width(22.dp)
                            )
                            OutlinedTextField(
                                value = setDraft.weightInput,
                                onValueChange = { onUpdateSet(index, it, null) },
                                label = { Text(strings.weightLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = setDraft.repsInput,
                                onValueChange = { onUpdateSet(index, null, it) },
                                label = { Text(strings.repsLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (index > 0) {
                                IconButton(
                                    onClick = { onCopyPrevSet(index) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = strings.copyPrevSetDesc,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                Spacer(Modifier.width(36.dp))
                            }
                            if (block.sets.size > 1) {
                                IconButton(
                                    onClick = { onRemoveSet(index) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = strings.removeSetDesc,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        setDraft.drops.forEachIndexed { dropIndex, dropDraft ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 24.dp, top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "↳",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                OutlinedTextField(
                                    value = dropDraft.weightInput,
                                    onValueChange = { onUpdateDrop(index, dropIndex, it, null) },
                                    label = { Text(strings.dropWeightLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = dropDraft.repsInput,
                                    onValueChange = { onUpdateDrop(index, dropIndex, null, it) },
                                    label = { Text(strings.dropRepsLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onRemoveDrop(index, dropIndex) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.removeDropDesc,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 22.dp),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            TextButton(
                                onClick = { onAddDrop(index) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = strings.addDropButton,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onAddSet) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addSetButton)
                    }
                    OutlinedButton(onClick = onToggleCollapse) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.finishExerciseButton)
                    }
                }
            }
        }
    }
}