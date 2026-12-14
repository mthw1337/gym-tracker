package com.example.mygymtracker.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.mygymtracker.data.preferences.AppLanguage
import com.example.mygymtracker.util.BodyMetric
import com.example.mygymtracker.util.ExerciseMetric
import com.example.mygymtracker.util.WeightAggregation

data class AppStrings(
    // Nawigacja i wspólne
    val navWorkout: String,
    val navProgress: String,
    val navMeasurements: String,
    val navDatabase: String,
    val settingsTitle: String,
    val settingsLanguage: String,
    val settingsUnits: String,
    val settingsUnitsMetric: String,
    val settingsUnitsImperial: String,
    val settingsTheme: String,
    val settingsThemeSystem: String,
    val settingsThemeLight: String,
    val settingsThemeDark: String,
    val settingsAccentColor: String,
    val close: String,
    val cancel: String,
    val save: String,
    val delete: String,
    val edit: String,
    val ok: String,
    val all: String,

    // Ekran treningu
    val workoutTopBarTitle: String,
    val tabNewWorkout: String,
    val tabEditWorkout: String,
    val tabHistory: String,
    val editingBannerText: String,
    val dateLabel: String,
    val changeDate: String,
    val workoutTypeLabel: String,
    val sessionNotesLabel: String,
    val addExercise: String,
    val saveWorkout: String,
    val saveWorkoutChanges: String,
    val noSavedWorkouts: String,
    val exercisesCountLabel: String,
    val setsCountLabel: String,
    val deleteWorkoutTitle: String,
    val deleteWorkoutConfirm: (String, String) -> String,
    val chooseExerciseTitle: String,
    val searchExerciseHint: String,
    val suggestedForLabel: String,
    val otherMuscleGroupsLabel: String,
    val otherExercisesLabel: String,
    val noteDialogTitle: String,
    val noteDialogHint: String,
    val notePrefix: String,
    val lastSessionPrefix: String,
    val fillLastSession: String,
    val weightLabel: String,
    val repsLabel: String,
    val dropWeightLabel: String,
    val dropRepsLabel: String,
    val addDropButton: String,
    val addSetButton: String,
    val finishExerciseButton: String,
    val finishedSummaryPrefix: String,
    val finishedExpandHint: String,
    val copyPrevSetDesc: String,
    val removeSetDesc: String,
    val removeDropDesc: String,
    val editNoteDesc: String,
    val removeExerciseDesc: String,
    val expandExerciseDesc: String,
    val collapseExerciseDesc: String,
    val scrollToTimerDesc: String,

    // Timer
    val restTimerTitle: String,
    val timerStart: String,
    val timerPause: String,
    val timerReset: String,

    // Ekran Baza i Kopia
    val manageTopBarTitle: String,
    val tabExercises: String,
    val tabTypes: String,
    val tabBackup: String,
    val archivedCategory: String,
    val newExerciseTitle: String,
    val editExerciseTitle: String,
    val exerciseNameLabel: String,
    val exerciseMuscleGroupsHint: String,
    val exerciseNotesOptional: String,
    val deleteExerciseTitle: String,
    val deleteExerciseConfirm: (String) -> String,
    val addWorkoutType: String,
    val newWorkoutTypeTitle: String,
    val editWorkoutTypeTitle: String,
    val workoutTypeNameHint: String,
    val workoutTypeGroupsHint: String,
    val noAssignedMuscleGroups: String,
    val backupHeading: String,
    val backupDescription: String,
    val exportJsonButton: String,
    val importJsonButton: String,
    val exportCsvButton: String,
    val restoreDefaultsButton: String,
    val addFavoriteDesc: String,
    val removeFavoriteDesc: String,
    val archiveDesc: String,
    val unarchiveDesc: String,

    // Ekran Statystyki i Wykresy (StatsScreen)
    val statsTopBarTitle: String,
    val tabStrengthProgress: String,
    val tabWeightAndMeasurements: String,
    val selectExerciseLabel: String,
    val exerciseSingleLabel: String,
    val bestSetLabel: String,
    val latestResultLabel: String,
    val changeLabel: String,
    val totalChangeLabel: String,
    val avg7DaysLabel: String,
    val avg30DaysLabel: String,

    // Ekran Pomiary
    val measurementsTopBarTitle: String,
    val addMeasurementButton: String,
    val editMeasurementTitle: String,
    val newMeasurementTitle: String,
    val bodyWeightLabel: String,
    val thighLabel: String,
    val abdomenLabel: String,
    val chestLabel: String,
    val armLabel: String,
    val calfLabel: String,
    val glutesLabel: String,
    val circumferencesOptionalHint: String,
    val noMeasurementsYet: String,
    val deleteMeasurementTitle: String,
    val deleteMeasurementConfirm: String
) {
    fun localizeMuscleGroup(polishName: String): String {
        if (this === PolishStrings) return polishName
        return when (polishName.trim().lowercase()) {
            "klatka piersiowa" -> "Chest"
            "plecy" -> "Back"
            "barki" -> "Shoulders"
            "biceps" -> "Biceps"
            "triceps" -> "Triceps"
            "przedramiona" -> "Forearms"
            "czworogłowy uda" -> "Quads"
            "dwugłowy uda" -> "Hamstrings"
            "pośladki" -> "Glutes"
            "łydki" -> "Calves"
            "brzuch" -> "Abs"
            else -> polishName
        }
    }

    fun localizeExerciseMetric(metric: ExerciseMetric): String {
        if (this === PolishStrings) return metric.title
        return when (metric) {
            ExerciseMetric.MAX_WEIGHT -> "Max weight"
            ExerciseMetric.ESTIMATED_1RM -> "Estimated 1RM"
            ExerciseMetric.VOLUME -> "Total volume"
        }
    }

    fun localizeBodyMetric(metric: BodyMetric): String {
        if (this === PolishStrings) return metric.title
        return when (metric) {
            BodyMetric.WEIGHT -> "Weight"
            BodyMetric.THIGH -> "Thigh"
            BodyMetric.ABDOMEN -> "Abdomen"
            BodyMetric.CHEST -> "Chest"
            BodyMetric.ARM -> "Arm"
            BodyMetric.CALF -> "Calf"
            BodyMetric.GLUTES -> "Glutes"
        }
    }

    fun localizeWeightAggregation(agg: WeightAggregation): String {
        if (this === PolishStrings) return agg.title
        return when (agg) {
            WeightAggregation.DAILY -> "Daily"
            WeightAggregation.WEEKLY -> "Weekly avg"
            WeightAggregation.MONTHLY -> "Monthly avg"
        }
    }
}

val LocalAppStrings = staticCompositionLocalOf { PolishStrings }

@Composable
fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.POLISH -> PolishStrings
    AppLanguage.ENGLISH -> EnglishStrings
}