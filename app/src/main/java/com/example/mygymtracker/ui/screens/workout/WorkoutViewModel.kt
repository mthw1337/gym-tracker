package com.example.mygymtracker.ui.screens.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mygymtracker.data.local.ExerciseEntity
import com.example.mygymtracker.data.local.ExerciseWithMuscleGroups
import com.example.mygymtracker.data.local.MuscleGroupEntity
import com.example.mygymtracker.data.local.SessionWithSets
import com.example.mygymtracker.data.local.WorkoutSetEntity
import com.example.mygymtracker.data.local.WorkoutTypeWithMuscleGroups
import com.example.mygymtracker.data.preferences.UnitSystem
import com.example.mygymtracker.data.repository.GymRepository
import com.example.mygymtracker.util.UnitConverter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DropSetDraft(
    val dropId: Long = System.nanoTime(),
    val weightInput: String = "",
    val repsInput: String = ""
)

data class SetDraft(
    val weightInput: String = "",
    val repsInput: String = "",
    val drops: List<DropSetDraft> = emptyList()
)

data class ExerciseBlockDraft(
    val blockId: Long = System.nanoTime(),
    val exercise: ExerciseEntity,
    val sets: List<SetDraft> = listOf(SetDraft(), SetDraft(), SetDraft()),
    val previousSets: List<WorkoutSetEntity> = emptyList(),
    val personalBestSet: WorkoutSetEntity? = null,
    val isCollapsed: Boolean = false
)

data class ActiveWorkoutUiState(
    val editingSessionId: Long? = null,
    val selectedTypeId: Long? = null,
    val dateMillis: Long = System.currentTimeMillis(),
    val sessionNotes: String = "",
    val exerciseBlocks: List<ExerciseBlockDraft> = emptyList(),
    val statusMessage: String? = null
)

class WorkoutViewModel(private val repository: GymRepository) : ViewModel() {

    val activeWorkoutTypesWithGroups: StateFlow<List<WorkoutTypeWithMuscleGroups>> =
        repository.getActiveWorkoutTypesWithGroups()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val muscleGroups: StateFlow<List<MuscleGroupEntity>> =
        repository.getAllMuscleGroups().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeExercisesWithGroups: StateFlow<List<ExerciseWithMuscleGroups>> =
        repository.getActiveExercisesWithGroups().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allExercises: StateFlow<List<ExerciseEntity>> =
        repository.getAllExercises().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessionHistory: StateFlow<List<SessionWithSets>> =
        repository.getAllSessionsWithSets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(ActiveWorkoutUiState())
    val uiState: StateFlow<ActiveWorkoutUiState> = _uiState.asStateFlow()

    fun selectWorkoutType(typeId: Long) {
        _uiState.update { it.copy(selectedTypeId = typeId) }
    }

    fun updateDate(dateMillis: Long) {
        _uiState.update { it.copy(dateMillis = dateMillis) }
    }

    fun updateSessionNotes(notes: String) {
        _uiState.update { it.copy(sessionNotes = notes) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun addExerciseToWorkout(exercise: ExerciseEntity) {
        viewModelScope.launch {
            val prev = repository.getLastSessionSetsForExercise(exercise.id)
            val pb = repository.getPersonalBestSetForExercise(exercise.id)
            val mainPrevSets = prev.filter { !it.isDropSet }
            val initialSetCount = if (mainPrevSets.isNotEmpty()) mainPrevSets.size else 3
            val block = ExerciseBlockDraft(
                exercise = exercise,
                sets = List(initialSetCount) { SetDraft() },
                previousSets = prev,
                personalBestSet = pb
            )
            _uiState.update { it.copy(exerciseBlocks = it.exerciseBlocks + block) }
        }
    }

    fun toggleBlockCollapsed(blockId: Long) {
        _uiState.update { state ->
            state.copy(
                exerciseBlocks = state.exerciseBlocks.map { block ->
                    if (block.blockId == blockId) {
                        block.copy(isCollapsed = !block.isCollapsed)
                    } else block
                }
            )
        }
    }

    fun removeExerciseBlock(blockId: Long) {
        _uiState.update { state ->
            state.copy(exerciseBlocks = state.exerciseBlocks.filterNot { it.blockId == blockId })
        }
    }

    fun updateExerciseNote(exercise: ExerciseEntity, newNote: String) {
        viewModelScope.launch {
            val updated = exercise.copy(notes = newNote)
            repository.updateExercise(updated)
            _uiState.update { state ->
                state.copy(
                    exerciseBlocks = state.exerciseBlocks.map { block ->
                        if (block.exercise.id == exercise.id) block.copy(exercise = updated) else block
                    }
                )
            }
        }
    }

    fun addSetToBlock(blockId: Long) {
        _uiState.update { state ->
            state.copy(
                exerciseBlocks = state.exerciseBlocks.map { block ->
                    if (block.blockId == blockId) {
                        block.copy(sets = block.sets + SetDraft())
                    } else block
                }
            )
        }
    }

    fun removeSetFromBlock(blockId: Long, setIndex: Int) {
        _uiState.update { state ->
            state.copy(
                exerciseBlocks = state.exerciseBlocks.map { block ->
                    if (block.blockId == blockId && block.sets.size > 1) {
                        block.copy(sets = block.sets.filterIndexed { idx, _ -> idx != setIndex })
                    } else block
                }
            )
        }
    }

    fun updateSetInput(blockId: Long, setIndex: Int, weight: String? = null, reps: String? = null) {
        val cleanWeight = weight?.let { UnitConverter.sanitizeDecimalInput(it) }
        val cleanReps = reps?.let { UnitConverter.sanitizeIntegerInput(it) }

        _uiState.update { state ->
            state.copy(
                exerciseBlocks = state.exerciseBlocks.map { block ->
                    if (block.blockId == blockId) {
                        val updatedSets = block.sets.mapIndexed { idx, set ->
                            if (idx == setIndex) {
                                set.copy(
                                    weightInput = cleanWeight ?: set.weightInput,
                                    repsInput = cleanReps ?: set.repsInput
                                )
                            } else set
                        }
                        block.copy(sets = updatedSets)
                    } else block
                }
            )
        }
    }

    fun addDropToSet(blockId: Long, setIndex: Int) {
        _uiState.update { state ->
            state.copy(
                exerciseBlocks = state.exerciseBlocks.map { block ->
                    if (block.blockId == blockId) {
                        val updatedSets = block.sets.mapIndexed { idx, set ->
                            if (idx == setIndex) {
                                set.copy(drops = set.drops + DropSetDraft())
                            } else set
                        }
                        block.copy(sets = updatedSets)
                    } else block
                }
            )
        }
    }

    fun removeDropFromSet(blockId: Long, setIndex: Int, dropIndex: Int) {
        _uiState.update { state ->
            state.copy(
                exerciseBlocks = state.exerciseBlocks.map { block ->
                    if (block.blockId == blockId) {
                        val updatedSets = block.sets.mapIndexed { idx, set ->
                            if (idx == setIndex) {
                                set.copy(drops = set.drops.filterIndexed { dIdx, _ -> dIdx != dropIndex })
                            } else set
                        }
                        block.copy(sets = updatedSets)
                    } else block
                }
            )
        }
    }

    fun updateDropInput(
        blockId: Long,
        setIndex: Int,
        dropIndex: Int,
        weight: String? = null,
        reps: String? = null
    ) {
        val cleanWeight = weight?.let { UnitConverter.sanitizeDecimalInput(it) }
        val cleanReps = reps?.let { UnitConverter.sanitizeIntegerInput(it) }

        _uiState.update { state ->
            state.copy(
                exerciseBlocks = state.exerciseBlocks.map { block ->
                    if (block.blockId == blockId) {
                        val updatedSets = block.sets.mapIndexed { idx, set ->
                            if (idx == setIndex) {
                                val updatedDrops = set.drops.mapIndexed { dIdx, drop ->
                                    if (dIdx == dropIndex) {
                                        drop.copy(
                                            weightInput = cleanWeight ?: drop.weightInput,
                                            repsInput = cleanReps ?: drop.repsInput
                                        )
                                    } else drop
                                }
                                set.copy(drops = updatedDrops)
                            } else set
                        }
                        block.copy(sets = updatedSets)
                    } else block
                }
            )
        }
    }

    fun copyFromPreviousSetInBlock(blockId: Long, targetSetIndex: Int) {
        if (targetSetIndex <= 0) return
        _uiState.update { state ->
            state.copy(
                exerciseBlocks = state.exerciseBlocks.map { block ->
                    if (block.blockId == blockId) {
                        val prevSet = block.sets.getOrNull(targetSetIndex - 1) ?: return@map block
                        val updatedSets = block.sets.mapIndexed { idx, set ->
                            if (idx == targetSetIndex) {
                                prevSet.copy(drops = prevSet.drops.map { it.copy(dropId = System.nanoTime()) })
                            } else set
                        }
                        block.copy(sets = updatedSets)
                    } else block
                }
            )
        }
    }

    fun fillBlockFromLastSession(blockId: Long, unitSystem: UnitSystem) {
        _uiState.update { state ->
            state.copy(
                exerciseBlocks = state.exerciseBlocks.map { block ->
                    if (block.blockId == blockId && block.previousSets.isNotEmpty()) {
                        val bySetNum = block.previousSets.groupBy { it.setNumber }.toSortedMap()
                        val filled = bySetNum.map { (_, entries) ->
                            val main = entries.find { !it.isDropSet } ?: entries.first()
                            val drops = entries.filter { it.isDropSet }
                                .sortedBy { it.dropOrder }
                                .map { d ->
                                    DropSetDraft(
                                        weightInput = UnitConverter.formatWeightNumber(d.weightKg, unitSystem),
                                        repsInput = d.reps.toString()
                                    )
                                }
                            SetDraft(
                                weightInput = UnitConverter.formatWeightNumber(main.weightKg, unitSystem),
                                repsInput = main.reps.toString(),
                                drops = drops
                            )
                        }
                        block.copy(sets = filled)
                    } else block
                }
            )
        }
    }

    fun startEditingSession(sessionWithSets: SessionWithSets, unitSystem: UnitSystem) {
        viewModelScope.launch {
            val exerciseMap = allExercises.value.associateBy { it.id }
            val groupedByExercise = sessionWithSets.sets
                .sortedWith(compareBy({ it.exerciseOrder }, { it.setNumber }, { it.dropOrder }))
                .groupBy { it.exerciseOrder to it.exerciseId }

            val blocks = groupedByExercise.mapNotNull { (key, sets) ->
                val exercise = exerciseMap[key.second] ?: return@mapNotNull null
                val pb = repository.getPersonalBestSetForExercise(exercise.id)
                val bySetNum = sets.groupBy { it.setNumber }.toSortedMap()
                val setDrafts = bySetNum.map { (_, entries) ->
                    val main = entries.find { !it.isDropSet } ?: entries.first()
                    val drops = entries.filter { it.isDropSet }
                        .sortedBy { it.dropOrder }
                        .map { d ->
                            DropSetDraft(
                                weightInput = UnitConverter.formatWeightNumber(d.weightKg, unitSystem),
                                repsInput = d.reps.toString()
                            )
                        }
                    SetDraft(
                        weightInput = UnitConverter.formatWeightNumber(main.weightKg, unitSystem),
                        repsInput = main.reps.toString(),
                        drops = drops
                    )
                }
                ExerciseBlockDraft(
                    exercise = exercise,
                    sets = setDrafts.ifEmpty { listOf(SetDraft()) },
                    personalBestSet = pb,
                    isCollapsed = false
                )
            }

            _uiState.value = ActiveWorkoutUiState(
                editingSessionId = sessionWithSets.session.id,
                selectedTypeId = sessionWithSets.session.workoutTypeId,
                dateMillis = sessionWithSets.session.dateMillis,
                sessionNotes = sessionWithSets.session.notes,
                exerciseBlocks = blocks,
                statusMessage = "Edytujesz trening z historii"
            )
        }
    }

    fun cancelEditingSession() {
        val currentTypeId = _uiState.value.selectedTypeId
        _uiState.value = ActiveWorkoutUiState(
            selectedTypeId = currentTypeId,
            statusMessage = "Anulowano edycję treningu"
        )
    }

    fun saveWorkout(unitSystem: UnitSystem) {
        val current = _uiState.value
        val typeId = current.selectedTypeId ?: activeWorkoutTypesWithGroups.value.firstOrNull()?.workoutType?.id
        if (typeId == null) {
            _uiState.update { it.copy(statusMessage = "Wybierz lub dodaj najpierw rodzaj treningu.") }
            return
        }
        if (current.exerciseBlocks.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "Dodaj przynajmniej jedno ćwiczenie.") }
            return
        }

        val setsToSave = mutableListOf<WorkoutSetEntity>()

        for ((exOrder, block) in current.exerciseBlocks.withIndex()) {
            var validSetNumber = 0
            for ((setIdx, setDraft) in block.sets.withIndex()) {
                val hasWeight = setDraft.weightInput.isNotBlank()
                val hasReps = setDraft.repsInput.isNotBlank()

                // Całkowicie pusty wiersz serii pomijamy
                if (!hasWeight && !hasReps) continue

                val weightKg = UnitConverter.parseWeightToKg(setDraft.weightInput, unitSystem)
                val reps = UnitConverter.parsePositiveReps(setDraft.repsInput)

                if (weightKg == null || reps == null) {
                    _uiState.update {
                        it.copy(
                            statusMessage = "Uzupełnij poprawny ciężar (> 0) i liczbę powtórzeń w serii ${setIdx + 1} (${block.exercise.name})."
                        )
                    }
                    return
                }

                validSetNumber += 1
                setsToSave.add(
                    WorkoutSetEntity(
                        sessionId = 0,
                        exerciseId = block.exercise.id,
                        exerciseOrder = exOrder,
                        setNumber = validSetNumber,
                        weightKg = weightKg,
                        reps = reps,
                        isDropSet = false,
                        dropOrder = 0
                    )
                )

                var validDropOrder = 0
                for ((dropIdx, dropDraft) in setDraft.drops.withIndex()) {
                    val hasDropW = dropDraft.weightInput.isNotBlank()
                    val hasDropR = dropDraft.repsInput.isNotBlank()
                    if (!hasDropW && !hasDropR) continue

                    val dWeightKg = UnitConverter.parseWeightToKg(dropDraft.weightInput, unitSystem)
                    val dReps = UnitConverter.parsePositiveReps(dropDraft.repsInput)

                    if (dWeightKg == null || dReps == null) {
                        _uiState.update {
                            it.copy(
                                statusMessage = "Uzupełnij poprawny ciężar (> 0) i powtórzenia w drop secie ${dropIdx + 1} (${block.exercise.name})."
                            )
                        }
                        return
                    }

                    validDropOrder += 1
                    setsToSave.add(
                        WorkoutSetEntity(
                            sessionId = 0,
                            exerciseId = block.exercise.id,
                            exerciseOrder = exOrder,
                            setNumber = validSetNumber,
                            weightKg = dWeightKg,
                            reps = dReps,
                            isDropSet = true,
                            dropOrder = validDropOrder
                        )
                    )
                }
            }
        }

        if (setsToSave.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "Uzupełnij ciężar i powtórzenia w przynajmniej jednej serii.") }
            return
        }

        val wasEditing = current.editingSessionId != null
        viewModelScope.launch {
            repository.saveWorkoutSession(
                workoutTypeId = typeId,
                dateMillis = current.dateMillis,
                notes = current.sessionNotes,
                sets = setsToSave,
                editingSessionId = current.editingSessionId
            )
            _uiState.value = ActiveWorkoutUiState(
                selectedTypeId = typeId,
                statusMessage = if (wasEditing) "Zmiany w treningu zapisane!" else "Trening zapisany pomyślnie!"
            )
        }
    }

    fun deleteSession(sessionWithSets: SessionWithSets) {
        viewModelScope.launch {
            repository.deleteWorkoutSession(sessionWithSets.session)
            if (_uiState.value.editingSessionId == sessionWithSets.session.id) {
                _uiState.value = ActiveWorkoutUiState(selectedTypeId = _uiState.value.selectedTypeId)
            }
            _uiState.update { it.copy(statusMessage = "Trening został usunięty.") }
        }
    }

    class Factory(private val repository: GymRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WorkoutViewModel(repository) as T
        }
    }
}