package com.example.mygymtracker.ui.screens.measurements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mygymtracker.data.local.BodyMeasurementEntity
import com.example.mygymtracker.data.repository.GymRepository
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
    fun updateWeightInput(v: String) = _weightForm.update { it.copy(weightInput = v) }

    fun saveWeight() {
        val f = _weightForm.value
        val weight = f.weightInput.replace(',', '.').toDoubleOrNull()
        if (weight == null || weight <= 0.0) {
            _weightForm.update { it.copy(showValidationErrors = true) }
            _message.value = "Wpisz poprawną masę ciała (kg)."
            return
        }

        viewModelScope.launch {
            repository.addMeasurement(
                BodyMeasurementEntity(
                    dateMillis = f.dateMillis,
                    weightKg = weight
                )
            )
            _weightForm.value = WeightFormState(dateMillis = f.dateMillis)
            _message.value = "Zapisano pomiar wagi!"
        }
    }

    fun deleteWeightEntry(item: BodyMeasurementEntity) {
        viewModelScope.launch {
            val hasCircumferences = item.thighCm != null ||
                    item.abdomenCm != null ||
                    item.chestCm != null ||
                    item.armCm != null

            if (hasCircumferences) {
                repository.updateMeasurement(item.copy(weightKg = null))
            } else {
                repository.deleteMeasurement(item)
            }
        }
    }

    // Zakładka: Obwody (wszystkie 4 pola wymagane)
    fun updateCircumferenceDate(millis: Long) = _circumferenceForm.update { it.copy(dateMillis = millis) }
    fun updateThigh(v: String) = _circumferenceForm.update { it.copy(thighInput = v) }
    fun updateAbdomen(v: String) = _circumferenceForm.update { it.copy(abdomenInput = v) }
    fun updateChest(v: String) = _circumferenceForm.update { it.copy(chestInput = v) }
    fun updateArm(v: String) = _circumferenceForm.update { it.copy(armInput = v) }

    fun saveCircumferences() {
        val f = _circumferenceForm.value
        val thigh = f.thighInput.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }
        val abdomen = f.abdomenInput.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }
        val chest = f.chestInput.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }
        val arm = f.armInput.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }

        if (thigh == null || abdomen == null || chest == null || arm == null) {
            _circumferenceForm.update { it.copy(showValidationErrors = true) }
            _message.value = "Uzupełnij wszystkie 4 obwody (udo, brzuch, klatka, ramię)."
            return
        }

        viewModelScope.launch {
            repository.addMeasurement(
                BodyMeasurementEntity(
                    dateMillis = f.dateMillis,
                    thighCm = thigh,
                    abdomenCm = abdomen,
                    chestCm = chest,
                    armCm = arm
                )
            )
            _circumferenceForm.value = CircumferenceFormState(dateMillis = f.dateMillis)
            _message.value = "Zapisano pomiary obwodów!"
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
                        armCm = null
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