package com.example.mygymtracker.ui.screens.manage

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mygymtracker.data.backup.BackupManager
import com.example.mygymtracker.data.local.ExerciseEntity
import com.example.mygymtracker.data.local.ExerciseWithMuscleGroups
import com.example.mygymtracker.data.local.MuscleGroupEntity
import com.example.mygymtracker.data.local.WorkoutTypeEntity
import com.example.mygymtracker.data.local.WorkoutTypeWithMuscleGroups
import com.example.mygymtracker.data.repository.GymRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ManageViewModel(
    private val repository: GymRepository,
    private val backupManager: BackupManager
) : ViewModel() {

    val allExercisesWithGroups: StateFlow<List<ExerciseWithMuscleGroups>> =
        repository.getAllExercisesWithGroups().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMuscleGroups: StateFlow<List<MuscleGroupEntity>> =
        repository.getAllMuscleGroups().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWorkoutTypesWithGroups: StateFlow<List<WorkoutTypeWithMuscleGroups>> =
        repository.getAllWorkoutTypesWithGroups().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _exercisePendingDeletion = MutableStateFlow<ExerciseEntity?>(null)
    val exercisePendingDeletion: StateFlow<ExerciseEntity?> = _exercisePendingDeletion.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun restoreDefaultDictionaries() {
        viewModelScope.launch {
            repository.ensureDefaultData()
            _statusMessage.value = "Domyślne ćwiczenia i rodzaje treningów zostały uzupełnione!"
        }
    }

    fun addExercise(name: String, notes: String, muscleGroupIds: List<Long>) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addExercise(name, notes, muscleGroupIds)
            _statusMessage.value = "Dodano ćwiczenie: $name"
        }
    }

    fun updateExerciseWithGroups(exercise: ExerciseEntity, muscleGroupIds: List<Long>) {
        viewModelScope.launch {
            repository.updateExerciseWithGroups(exercise, muscleGroupIds)
            _statusMessage.value = "Zaktualizowano ćwiczenie."
        }
    }

    fun toggleFavoriteExercise(exercise: ExerciseEntity) {
        viewModelScope.launch {
            repository.toggleFavoriteExercise(exercise)
        }
    }

    fun toggleArchiveExercise(exercise: ExerciseEntity) {
        viewModelScope.launch {
            repository.updateExercise(exercise.copy(isArchived = !exercise.isArchived))
        }
    }

    fun requestDeleteExercise(exercise: ExerciseEntity) {
        viewModelScope.launch {
            if (repository.isExerciseUsed(exercise.id)) {
                _statusMessage.value =
                    "Nie można usunąć ćwiczenia „${exercise.name}”, ponieważ było już użyte w treningach. Możesz je zarchiwizować."
            } else {
                _exercisePendingDeletion.value = exercise
            }
        }
    }

    fun dismissDeleteExerciseDialog() {
        _exercisePendingDeletion.value = null
    }

    fun confirmDeleteExercise(exercise: ExerciseEntity) {
        viewModelScope.launch {
            val deleted = repository.deleteExerciseIfUnused(exercise)
            _exercisePendingDeletion.value = null
            _statusMessage.value = if (deleted) {
                "Usunięto ćwiczenie: ${exercise.name}"
            } else {
                "Nie można usunąć ćwiczenia „${exercise.name}”, ponieważ było już użyte w treningach."
            }
        }
    }

    fun addWorkoutTypeWithGroups(name: String, muscleGroupIds: List<Long>) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addWorkoutTypeWithGroups(name, muscleGroupIds)
            _statusMessage.value = "Dodano rodzaj treningu: $name"
        }
    }

    fun updateWorkoutTypeWithGroups(type: WorkoutTypeEntity, muscleGroupIds: List<Long>) {
        viewModelScope.launch {
            repository.updateWorkoutTypeWithGroups(type, muscleGroupIds)
            _statusMessage.value = "Zaktualizowano rodzaj treningu."
        }
    }

    fun toggleArchiveWorkoutType(type: WorkoutTypeEntity) {
        viewModelScope.launch {
            repository.updateWorkoutType(type.copy(isArchived = !type.isArchived))
        }
    }

    fun exportJson(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.exportJsonToUri(context, uri)
            _statusMessage.value = if (result.isSuccess) {
                "Kopia zapasowa JSON zapisana!"
            } else {
                "Błąd eksportu: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun importJson(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.importJsonFromUri(context, uri)
            _statusMessage.value = if (result.isSuccess) {
                "Dane przywrócone z kopii zapasowej!"
            } else {
                "Błąd importu: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun exportCsv(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.exportCsvToUri(context, uri)
            _statusMessage.value = if (result.isSuccess) {
                "Plik CSV zapisany!"
            } else {
                "Błąd eksportu CSV: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    class Factory(
        private val repository: GymRepository,
        private val backupManager: BackupManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ManageViewModel(repository, backupManager) as T
        }
    }
}