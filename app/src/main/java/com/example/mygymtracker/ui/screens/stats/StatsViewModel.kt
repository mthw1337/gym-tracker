package com.example.mygymtracker.ui.screens.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mygymtracker.data.local.BodyMeasurementEntity
import com.example.mygymtracker.data.local.ExerciseEntity
import com.example.mygymtracker.data.local.SetWithDate
import com.example.mygymtracker.data.repository.GymRepository
import com.example.mygymtracker.util.BodyMetric
import com.example.mygymtracker.util.ExerciseMetric
import com.example.mygymtracker.util.WeightAggregation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

class StatsViewModel(private val repository: GymRepository) : ViewModel() {

    val allExercises: StateFlow<List<ExerciseEntity>> =
        repository.getAllExercises().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMeasurementsAsc: StateFlow<List<BodyMeasurementEntity>> =
        repository.getAllMeasurementsAsc().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedExerciseId = MutableStateFlow<Long?>(null)
    val selectedExerciseId: StateFlow<Long?> = _selectedExerciseId.asStateFlow()

    private val _selectedExerciseMetric = MutableStateFlow(ExerciseMetric.MAX_WEIGHT)
    val selectedExerciseMetric: StateFlow<ExerciseMetric> = _selectedExerciseMetric.asStateFlow()

    private val _selectedBodyMetric = MutableStateFlow(BodyMetric.WEIGHT)
    val selectedBodyMetric: StateFlow<BodyMetric> = _selectedBodyMetric.asStateFlow()

    private val _selectedWeightAggregation = MutableStateFlow(WeightAggregation.DAILY)
    val selectedWeightAggregation: StateFlow<WeightAggregation> = _selectedWeightAggregation.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedExerciseSets: StateFlow<List<SetWithDate>> = _selectedExerciseId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.getExerciseHistory(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectExercise(id: Long) {
        _selectedExerciseId.value = id
    }

    fun selectExerciseMetric(metric: ExerciseMetric) {
        _selectedExerciseMetric.value = metric
    }

    fun selectBodyMetric(metric: BodyMetric) {
        _selectedBodyMetric.value = metric
    }

    fun selectWeightAggregation(agg: WeightAggregation) {
        _selectedWeightAggregation.value = agg
    }

    class Factory(private val repository: GymRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StatsViewModel(repository) as T
        }
    }
}