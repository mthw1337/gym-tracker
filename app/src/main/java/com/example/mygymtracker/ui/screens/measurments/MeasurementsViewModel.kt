package com.example.mygymtracker.ui.screens.measurements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mygymtracker.data.local.BodyMeasurementEntity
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

data class WeightFormState(
    val dateMillis: Long = System.currentTimeMillis(),
    val weightInput: String = "",
    val showValidationErrors: Boolean = false
)

data class CircumferenceFormState(
    val dateMillis: Long = System.currentTimeMillis(),
    val thighInput: String = "",
    val abdomenInput: String = "",
    val chestInput: String = "",
    val armInput: String = "",
    val calfInput: String = "",
    val glutesInput: String = "",
    val showValidationErrors: Boolean = false
)

class MeasurementsViewModel(private val repository: GymRepository) : ViewModel() {

    val measurements: StateFlow<List<BodyMeasurementEntity>> =
        repository.getAllMeasurementsDesc().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _weightForm = MutableStateFlow(WeightFormState())
    val weightForm: StateFlow<WeightFormState> = _weightForm.asStateFlow()

    private val _circumferenceForm = MutableStateFlow(CircumferenceFormState())
    val circumferenceForm: StateFlow<CircumferenceFormState> = _circumferenceForm.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    // Zakładka: Waga
    fun updateWeightDate(millis: Long) = _weightForm.update { it.copy(dateMillis = millis) }
    fun updateWeightInput(v: String) = _weightForm.update {
        it.copy(weightInput = UnitConverter.sanitizeDecimalInput(v), showValidationErrors = false)
    }

    fun saveWeight(unitSystem: UnitSystem) {
        val f = _weightForm.value
        val weightKg = UnitConverter.parseWeightToKg(f.weightInput, unitSystem)
        if (weightKg == null || weightKg <= 0.0) {
            _weightForm.update { it.copy(showValidationErrors = true) }
            _message.value = "Wpisz poprawną masę ciała / Enter a valid body weight."
            return
        }

        viewModelScope.launch {
            repository.addMeasurement(
                BodyMeasurementEntity(
                    dateMillis = f.dateMillis,
                    weightKg = weightKg
                )
            )
            _weightForm.value = WeightFormState(dateMillis = f.dateMillis)
            _message.value = "Zapisano pomiar wagi! / Weight saved!"
        }
    }

    fun deleteWeightEntry(item: BodyMeasurementEntity) {
        viewModelScope.launch {
            val hasCircumferences = item.thighCm != null ||
                    item.abdomenCm != null ||
                    item.chestCm != null ||
                    item.armCm != null ||
                    item.calfCm != null ||
                    item.glutesCm != null

            if (hasCircumferences) {
                repository.updateMeasurement(item.copy(weightKg = null))
            } else {
                repository.deleteMeasurement(item)
            }
        }
    }

    // Zakładka: Obwody
    fun updateCircumferenceDate(millis: Long) = _circumferenceForm.update { it.copy(dateMillis = millis) }
    fun updateThigh(v: String) = _circumferenceForm.update {
        it.copy(thighInput = UnitConverter.sanitizeDecimalInput(v), showValidationErrors = false)
    }
    fun updateAbdomen(v: String) = _circumferenceForm.update {
        it.copy(abdomenInput = UnitConverter.sanitizeDecimalInput(v), showValidationErrors = false)
    }
    fun updateChest(v: String) = _circumferenceForm.update {
        it.copy(chestInput = UnitConverter.sanitizeDecimalInput(v), showValidationErrors = false)
    }
    fun updateArm(v: String) = _circumferenceForm.update {
        it.copy(armInput = UnitConverter.sanitizeDecimalInput(v), showValidationErrors = false)
    }
    fun updateCalf(v: String) = _circumferenceForm.update {
        it.copy(calfInput = UnitConverter.sanitizeDecimalInput(v), showValidationErrors = false)
    }
    fun updateGlutes(v: String) = _circumferenceForm.update {
        it.copy(glutesInput = UnitConverter.sanitizeDecimalInput(v), showValidationErrors = false)
    }

    fun saveCircumferences(unitSystem: UnitSystem) {
        val f = _circumferenceForm.value
        val thigh = UnitConverter.parseLengthToCm(f.thighInput, unitSystem)
        val abdomen = UnitConverter.parseLengthToCm(f.abdomenInput, unitSystem)
        val chest = UnitConverter.parseLengthToCm(f.chestInput, unitSystem)
        val arm = UnitConverter.parseLengthToCm(f.armInput, unitSystem)
        val calf = UnitConverter.parseLengthToCm(f.calfInput, unitSystem)
        val glutes = UnitConverter.parseLengthToCm(f.glutesInput, unitSystem)

        if (listOf(thigh, abdomen, chest, arm, calf, glutes).all { it == null }) {
            _circumferenceForm.update { it.copy(showValidationErrors = true) }
            _message.value = "Wpisz przynajmniej jeden poprawny obwód / Enter at least one valid measurement."
            return
        }

        viewModelScope.launch {
            repository.addMeasurement(
                BodyMeasurementEntity(
                    dateMillis = f.dateMillis,
                    thighCm = thigh,
                    abdomenCm = abdomen,
                    chestCm = chest,
                    armCm = arm,
                    calfCm = calf,
                    glutesCm = glutes
                )
            )
            _circumferenceForm.value = CircumferenceFormState(dateMillis = f.dateMillis)
            _message.value = "Zapisano pomiary obwodów! / Measurements saved!"
        }
    }

    fun deleteCircumferenceEntry(item: BodyMeasurementEntity) {
        viewModelScope.launch {
            if (item.weightKg != null) {
                repository.updateMeasurement(
                    item.copy(
                        thighCm = null,
                        abdomenCm = null,
                        chestCm = null,
                        armCm = null,
                        calfCm = null,
                        glutesCm = null
                    )
                )
            } else {
                repository.deleteMeasurement(item)
            }
        }
    }

    class Factory(private val repository: GymRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MeasurementsViewModel(repository) as T
        }
    }
}