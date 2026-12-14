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
    val bodyWeightKg: String,
    val thighCm: String,
    val abdomenCm: String,
    val chestCm: String,
    val armCm: String,
    val calfCm: String,
    val glutesCm: String,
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

val PolishStrings = AppStrings(
    navWorkout = "Trening",
    navProgress = "Postępy",
    navMeasurements = "Pomiary",
    navDatabase = "Baza",
    settingsTitle = "Ustawienia",
    settingsLanguage = "Język aplikacji",
    settingsTheme = "Motyw",
    settingsThemeSystem = "Systemowy",
    settingsThemeLight = "Jasny",
    settingsThemeDark = "Ciemny",
    settingsAccentColor = "Kolor motywu",
    close = "Zamknij",
    cancel = "Anuluj",
    save = "Zapisz",
    delete = "Usuń",
    edit = "Edytuj",
    ok = "OK",
    all = "Wszystkie",

    workoutTopBarTitle = "MyGymTracker — Trening",
    tabNewWorkout = "Nowy trening",
    tabEditWorkout = "Edycja treningu",
    tabHistory = "Historia",
    editingBannerText = "Tryb edycji zapisanego treningu",
    dateLabel = "Data",
    changeDate = "Zmień datę",
    workoutTypeLabel = "Rodzaj treningu",
    sessionNotesLabel = "Notatka do sesji (opcjonalnie)",
    addExercise = "Dodaj ćwiczenie",
    saveWorkout = "Zapisz trening",
    saveWorkoutChanges = "Zapisz zmiany w treningu",
    noSavedWorkouts = "Brak zapisanych treningów.",
    exercisesCountLabel = "Ćwiczenia",
    setsCountLabel = "Serie",
    deleteWorkoutTitle = "Usuń trening",
    deleteWorkoutConfirm = { typeName, dateStr ->
        "Czy na pewno chcesz trwale usunąć trening „$typeName” z dnia $dateStr? Tej operacji nie można cofnąć."
    },
    chooseExerciseTitle = "Wybierz ćwiczenie",
    searchExerciseHint = "Szukaj ćwiczenia...",
    suggestedForLabel = "Sugerowane dla",
    otherMuscleGroupsLabel = "Pozostałe partie",
    otherExercisesLabel = "Inne ćwiczenia",
    noteDialogTitle = "Notatka",
    noteDialogHint = "Twoje wskazówki, ustawienia ławki/maszyny itp.",
    notePrefix = "Notatka",
    lastSessionPrefix = "Ostatnio",
    fillLastSession = "Wypełnij",
    weightLabel = "Ciężar",
    repsLabel = "Powt.",
    dropWeightLabel = "Drop ciężar",
    dropRepsLabel = "Drop powt.",
    addDropButton = "+ Drop",
    addSetButton = "Dodaj serię",
    finishExerciseButton = "Zakończ ćwiczenie",
    finishedSummaryPrefix = "Zakończone",
    finishedExpandHint = "kliknij strzałkę, aby rozwinąć",
    copyPrevSetDesc = "Kopiuj z poprzedniej serii",
    removeSetDesc = "Usuń serię",
    removeDropDesc = "Usuń drop",
    editNoteDesc = "Edytuj notatkę",
    removeExerciseDesc = "Usuń ćwiczenie",
    expandExerciseDesc = "Rozwiń ćwiczenie",
    collapseExerciseDesc = "Zakończ i zwiń ćwiczenie",
    scrollToTimerDesc = "Przewiń na górę do stopera",

    restTimerTitle = "Przerwa",
    timerStart = "Start",
    timerPause = "Pauza",
    timerReset = "Reset",

    manageTopBarTitle = "Baza i Kopia Zapasowa",
    tabExercises = "Ćwiczenia",
    tabTypes = "Rodzaje",
    tabBackup = "Kopia danych",
    archivedCategory = "Zarchiwizowane",
    newExerciseTitle = "Nowe ćwiczenie",
    editExerciseTitle = "Edytuj ćwiczenie",
    exerciseNameLabel = "Nazwa ćwiczenia",
    exerciseMuscleGroupsHint = "Partie mięśniowe (podpowiedzi do treningów):",
    exerciseNotesOptional = "Twoje notatki (opcjonalnie)",
    deleteExerciseTitle = "Usuń ćwiczenie",
    deleteExerciseConfirm = { name ->
        "Czy na pewno chcesz trwale usunąć ćwiczenie „$name”? Tej operacji nie można cofnąć."
    },
    addWorkoutType = "Dodaj rodzaj treningu",
    newWorkoutTypeTitle = "Nowy rodzaj treningu",
    editWorkoutTypeTitle = "Edytuj rodzaj treningu",
    workoutTypeNameHint = "Nazwa (np. Push, Pull, FBW)",
    workoutTypeGroupsHint = "Sugerowane partie mięśniowe dla tego treningu:",
    noAssignedMuscleGroups = "Brak przypisanych partii",
    backupHeading = "Eksport i przywracanie bazy",
    backupDescription = "Zapisz pełną kopię zapasową JSON w pamięci telefonu lub na Dysku Google, aby bezpiecznie przenieść dane na nowy telefon.",
    exportJsonButton = "Eksportuj pełną kopię zapasową (JSON)",
    importJsonButton = "Przywróć bazę z pliku (JSON)",
    exportCsvButton = "Eksportuj historię treningów do arkusza (CSV)",
    restoreDefaultsButton = "Załaduj brakujące domyślne ćwiczenia i rodzaje",
    addFavoriteDesc = "Dodaj do ulubionych",
    removeFavoriteDesc = "Usuń z ulubionych",
    archiveDesc = "Archiwizuj",
    unarchiveDesc = "Przywróć z archiwum",

    statsTopBarTitle = "Statystyki i Wykresy",
    tabStrengthProgress = "Progres siłowy",
    tabWeightAndMeasurements = "Waga i wymiary",
    selectExerciseLabel = "Wybierz ćwiczenie",
    exerciseSingleLabel = "Ćwiczenie",
    bestSetLabel = "Rekord (PR)",
    latestResultLabel = "Ostatni wynik",
    changeLabel = "Zmiana",
    totalChangeLabel = "Zmiana całkowita",
    avg7DaysLabel = "Średnia 7 dni",
    avg30DaysLabel = "Średnia 30 dni",

    measurementsTopBarTitle = "Pomiary Ciała",
    addMeasurementButton = "Dodaj pomiar",
    editMeasurementTitle = "Edytuj pomiar",
    newMeasurementTitle = "Nowy pomiar",
    bodyWeightKg = "Masa ciała (kg)",
    thighCm = "Udo (cm)",
    abdomenCm = "Brzuch (cm)",
    chestCm = "Klatka (cm)",
    armCm = "Ramię (cm)",
    calfCm = "Łydka (cm)",
    glutesCm = "Pośladki (cm)",
    circumferencesOptionalHint = "Wpisz wybrane obwody (nie trzeba uzupełniać wszystkich):",
    noMeasurementsYet = "Brak zapisanych pomiarów.",
    deleteMeasurementTitle = "Usuń pomiar",
    deleteMeasurementConfirm = "Czy na pewno chcesz usunąć ten wpis pomiarowy?"
)

val EnglishStrings = AppStrings(
    navWorkout = "Workout",
    navProgress = "Progress",
    navMeasurements = "Body",
    navDatabase = "Database",
    settingsTitle = "Settings",
    settingsLanguage = "Language",
    settingsTheme = "Theme",
    settingsThemeSystem = "System",
    settingsThemeLight = "Light",
    settingsThemeDark = "Dark",
    settingsAccentColor = "Accent color",
    close = "Close",
    cancel = "Cancel",
    save = "Save",
    delete = "Delete",
    edit = "Edit",
    ok = "OK",
    all = "All",

    workoutTopBarTitle = "MyGymTracker — Workout",
    tabNewWorkout = "New workout",
    tabEditWorkout = "Edit workout",
    tabHistory = "History",
    editingBannerText = "Editing a saved workout",
    dateLabel = "Date",
    changeDate = "Change date",
    workoutTypeLabel = "Workout type",
    sessionNotesLabel = "Session notes (optional)",
    addExercise = "Add exercise",
    saveWorkout = "Save workout",
    saveWorkoutChanges = "Save changes",
    noSavedWorkouts = "No saved workouts yet.",
    exercisesCountLabel = "Exercises",
    setsCountLabel = "Sets",
    deleteWorkoutTitle = "Delete workout",
    deleteWorkoutConfirm = { typeName, dateStr ->
        "Are you sure you want to permanently delete \"$typeName\" from $dateStr? This action cannot be undone."
    },
    chooseExerciseTitle = "Choose exercise",
    searchExerciseHint = "Search exercise...",
    suggestedForLabel = "Suggested for",
    otherMuscleGroupsLabel = "Other muscle groups",
    otherExercisesLabel = "Other exercises",
    noteDialogTitle = "Note",
    noteDialogHint = "Your cues, bench/machine setup, etc.",
    notePrefix = "Note",
    lastSessionPrefix = "Last",
    fillLastSession = "Fill",
    weightLabel = "Weight",
    repsLabel = "Reps",
    dropWeightLabel = "Drop weight",
    dropRepsLabel = "Drop reps",
    addDropButton = "+ Drop",
    addSetButton = "Add set",
    finishExerciseButton = "Finish exercise",
    finishedSummaryPrefix = "Completed",
    finishedExpandHint = "tap arrow to expand",
    copyPrevSetDesc = "Copy from previous set",
    removeSetDesc = "Remove set",
    removeDropDesc = "Remove drop",
    editNoteDesc = "Edit note",
    removeExerciseDesc = "Remove exercise",
    expandExerciseDesc = "Expand exercise",
    collapseExerciseDesc = "Finish and collapse exercise",
    scrollToTimerDesc = "Scroll up to rest timer",

    restTimerTitle = "Rest",
    timerStart = "Start",
    timerPause = "Pause",
    timerReset = "Reset",

    manageTopBarTitle = "Database & Backup",
    tabExercises = "Exercises",
    tabTypes = "Types",
    tabBackup = "Backup",
    archivedCategory = "Archived",
    newExerciseTitle = "New exercise",
    editExerciseTitle = "Edit exercise",
    exerciseNameLabel = "Exercise name",
    exerciseMuscleGroupsHint = "Muscle groups (workout suggestions):",
    exerciseNotesOptional = "Your notes (optional)",
    deleteExerciseTitle = "Delete exercise",
    deleteExerciseConfirm = { name ->
        "Are you sure you want to permanently delete \"$name\"? This action cannot be undone."
    },
    addWorkoutType = "Add workout type",
    newWorkoutTypeTitle = "New workout type",
    editWorkoutTypeTitle = "Edit workout type",
    workoutTypeNameHint = "Name (e.g., Push, Pull, FBW)",
    workoutTypeGroupsHint = "Suggested muscle groups for this workout:",
    noAssignedMuscleGroups = "No muscle groups assigned",
    backupHeading = "Export & Restore Database",
    backupDescription = "Save a full JSON backup to your phone or Google Drive to safely transfer your data to a new device.",
    exportJsonButton = "Export full backup (JSON)",
    importJsonButton = "Restore database from file (JSON)",
    exportCsvButton = "Export workout history to spreadsheet (CSV)",
    restoreDefaultsButton = "Load missing default exercises & types",
    addFavoriteDesc = "Add to favorites",
    removeFavoriteDesc = "Remove from favorites",
    archiveDesc = "Archive",
    unarchiveDesc = "Restore from archive",

    statsTopBarTitle = "Statistics & Charts",
    tabStrengthProgress = "Strength progress",
    tabWeightAndMeasurements = "Weight & measurements",
    selectExerciseLabel = "Select exercise",
    exerciseSingleLabel = "Exercise",
    bestSetLabel = "Personal Best (PB)",
    latestResultLabel = "Latest result",
    changeLabel = "Change",
    totalChangeLabel = "Total change",
    avg7DaysLabel = "7-day avg",
    avg30DaysLabel = "30-day avg",

    measurementsTopBarTitle = "Body Measurements",
    addMeasurementButton = "Add measurement",
    editMeasurementTitle = "Edit measurement",
    newMeasurementTitle = "New measurement",
    bodyWeightKg = "Body weight (kg)",
    thighCm = "Thigh (cm)",
    abdomenCm = "Abdomen (cm)",
    chestCm = "Chest (cm)",
    armCm = "Arm (cm)",
    calfCm = "Calf (cm)",
    glutesCm = "Glutes (cm)",
    circumferencesOptionalHint = "Fill in any measurements (not all fields are required):",
    noMeasurementsYet = "No measurements saved yet.",
    deleteMeasurementTitle = "Delete measurement",
    deleteMeasurementConfirm = "Are you sure you want to delete this measurement entry?"
)

val LocalAppStrings = staticCompositionLocalOf { PolishStrings }

@Composable
fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.POLISH -> PolishStrings
    AppLanguage.ENGLISH -> EnglishStrings
}