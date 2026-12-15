package com.example.mygymtracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        WorkoutTypeEntity::class,
        MuscleGroupEntity::class,
        WorkoutTypeMuscleGroupCrossRef::class,
        ExerciseEntity::class,
        ExerciseMuscleGroupCrossRef::class,
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class,
        BodyMeasurementEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workoutTypeDao(): WorkoutTypeDao
    abstract fun muscleGroupDao(): MuscleGroupDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun measurementDao(): MeasurementDao

    private val seedMutex = Mutex()

    suspend fun clearAllData() {
        withTransaction {
            openHelper.writableDatabase.execSQL("DELETE FROM workout_sets")
            openHelper.writableDatabase.execSQL("DELETE FROM workout_sessions")
            openHelper.writableDatabase.execSQL("DELETE FROM workout_type_muscle_groups")
            openHelper.writableDatabase.execSQL("DELETE FROM exercise_muscle_groups")
            openHelper.writableDatabase.execSQL("DELETE FROM exercises")
            openHelper.writableDatabase.execSQL("DELETE FROM muscle_groups")
            openHelper.writableDatabase.execSQL("DELETE FROM workout_types")
            openHelper.writableDatabase.execSQL("DELETE FROM body_measurements")
        }
    }

    /**
     * Inicjalizuje słownik partii mięśniowych (zawsze), a domyślne rodzaje treningów i ćwiczenia
     * dodaje wyłącznie raz na czystej bazie (chyba że wywołano ręczne przywracanie przez użytkownika).
     */
    suspend fun ensureSeeded(forceRestoreDefaults: Boolean = false) {
        seedMutex.withLock {
            withTransaction {
                // 1. Zawsze upewniamy się, że istnieją zhardcodowane partie mięśniowe
                val existingGroups = muscleGroupDao().getAllMuscleGroupsOnce()
                val canonicalGroupIds = mutableMapOf<String, Long>()

                for (canonicalName in HardcodedMuscleGroups.ALL_NAMES) {
                    val match = existingGroups.find {
                        it.name.trim().equals(canonicalName, ignoreCase = true)
                    }
                    if (match != null) {
                        if (match.name != canonicalName) {
                            muscleGroupDao().update(match.copy(name = canonicalName))
                        }
                        canonicalGroupIds[canonicalName] = match.id
                    } else {
                        val newId = muscleGroupDao().insert(MuscleGroupEntity(name = canonicalName))
                        canonicalGroupIds[canonicalName] = newId
                    }
                }

                // 2. Domyślne rodzaje treningów — dodajemy tylko gdy tabela jest pusta lub przy ręcznym przywracaniu
                val existingTypes = workoutTypeDao().getAllWorkoutTypesOnce()
                if (existingTypes.isEmpty() || forceRestoreDefaults) {
                    val defaultTypeNames = listOf("Push", "Pull", "Legs", "Upper", "Lower", "FBW")
                    val existingTypeNamesLower = existingTypes.map { it.name.trim().lowercase() }.toSet()
                    val missingTypes = defaultTypeNames.filter {
                        !existingTypeNamesLower.contains(it.lowercase())
                    }
                    if (missingTypes.isNotEmpty()) {
                        workoutTypeDao().insertAll(missingTypes.map { WorkoutTypeEntity(name = it) })
                    }

                    val typeMap = workoutTypeDao().getAllWorkoutTypesOnce().associate { it.name to it.id }
                    val existingTypeRefs = workoutTypeDao().getAllTypeMuscleCrossRefsOnce()
                    if (existingTypeRefs.isEmpty() || forceRestoreDefaults) {
                        seedDefaultTypeMappings(typeMap, canonicalGroupIds, existingTypeRefs)
                    }
                }

                // 3. Domyślne ćwiczenia — dodajemy tylko raz na pustą bazę lub przy ręcznym przywracaniu
                val exDao = exerciseDao()
                val existingExercises = exDao.getAllExercisesOnce()
                if (existingExercises.isEmpty() || forceRestoreDefaults) {
                    val seededExercises = listOf(
                        "Wyciskanie sztangi na ławce płaskiej" to listOf("Klatka piersiowa", "Triceps", "Barki"),
                        "Wyciskanie hantli na ławce skośnej" to listOf("Klatka piersiowa", "Barki"),
                        "Rozpiętki na maszynie (Butterfly)" to listOf("Klatka piersiowa"),
                        "Podciąganie na drążku nachwytem" to listOf("Plecy", "Biceps", "Przedramiona"),
                        "Wiosłowanie sztangą w opadzie" to listOf("Plecy", "Biceps"),
                        "Ściąganie drążka wyciągu górnego" to listOf("Plecy", "Biceps"),
                        "Wyciskanie żołnierskie (OHP)" to listOf("Barki", "Triceps"),
                        "Wznosy hantli bokiem" to listOf("Barki"),
                        "Bayesian Curl (uginanie na wyciągu)" to listOf("Biceps"),
                        "Uginanie ramion na modlitewniku" to listOf("Biceps"),
                        "Uginanie ramion chwytem młotkowym" to listOf("Biceps", "Przedramiona"),
                        "Uginanie ramion nachwytem (Reverse Curl)" to listOf("Przedramiona", "Biceps"),
                        "Uginanie nadgarstków ze sztangą" to listOf("Przedramiona"),
                        "Prostowanie ramion na wyciągu górnym" to listOf("Triceps"),
                        "Wyciskanie francuskie sztangą łamaną" to listOf("Triceps"),
                        "Przysiad ze sztangą (High Bar)" to listOf("Czworogłowy uda", "Pośladki"),
                        "Przysiad bułgarski z hantlami" to listOf("Czworogłowy uda", "Pośladki"),
                        "Wyprost nóg siedząc na maszynie" to listOf("Czworogłowy uda"),
                        "Martwy ciąg klasyczny" to listOf("Plecy", "Dwugłowy uda", "Pośladki", "Przedramiona"),
                        "Rumuński martwy ciąg (RDL)" to listOf("Dwugłowy uda", "Pośladki"),
                        "Uginanie nóg leżąc na maszynie" to listOf("Dwugłowy uda"),
                        "Hip Thrust ze sztangą" to listOf("Pośladki", "Dwugłowy uda"),
                        "Wspięcia na palce stojąc" to listOf("Łydki"),
                        "Allahy (skłony na wyciągu górnym)" to listOf("Brzuch")
                    )

                    val existingExercisesByName = existingExercises.associateBy { it.name.trim().lowercase() }
                    val existingCrossRefs = exDao.getAllCrossRefsOnce()
                        .map { it.exerciseId to it.muscleGroupId }
                        .toSet()

                    for ((exName, groups) in seededExercises) {
                        val existing = existingExercisesByName[exName.lowercase()]
                        val exId = existing?.id ?: exDao.insert(ExerciseEntity(name = exName, notes = ""))

                        val missingRefs = groups.mapNotNull { gName ->
                            canonicalGroupIds[gName]?.let { gId ->
                                if (!existingCrossRefs.contains(exId to gId)) {
                                    ExerciseMuscleGroupCrossRef(exerciseId = exId, muscleGroupId = gId)
                                } else {
                                    null
                                }
                            }
                        }
                        if (missingRefs.isNotEmpty()) {
                            exDao.insertCrossRefs(missingRefs)
                        }
                    }
                }
            }
        }
    }

    private suspend fun seedDefaultTypeMappings(
        typeMap: Map<String, Long>,
        groupMap: Map<String, Long>,
        existingTypeRefs: List<WorkoutTypeMuscleGroupCrossRef>
    ) {
        val defaultMappings = mapOf(
            "Push" to listOf("Klatka piersiowa", "Barki", "Triceps"),
            "Pull" to listOf("Plecy", "Biceps", "Przedramiona"),
            "Legs" to listOf("Czworogłowy uda", "Dwugłowy uda", "Pośladki", "Łydki", "Brzuch"),
            "Upper" to listOf("Klatka piersiowa", "Plecy", "Barki", "Biceps", "Triceps", "Przedramiona"),
            "Lower" to listOf("Czworogłowy uda", "Dwugłowy uda", "Pośladki", "Łydki", "Brzuch"),
            "FBW" to HardcodedMuscleGroups.ALL_NAMES
        )

        val existingSet = existingTypeRefs.map { it.workoutTypeId to it.muscleGroupId }.toSet()
        val refs = mutableListOf<WorkoutTypeMuscleGroupCrossRef>()
        for ((typeName, groupNames) in defaultMappings) {
            val typeId = typeMap[typeName] ?: continue
            for (gName in groupNames) {
                val gId = groupMap[gName] ?: continue
                if (!existingSet.contains(typeId to gId)) {
                    refs.add(WorkoutTypeMuscleGroupCrossRef(workoutTypeId = typeId, muscleGroupId = gId))
                }
            }
        }
        if (refs.isNotEmpty()) {
            workoutTypeDao().insertTypeMuscleCrossRefs(refs)
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workout_type_muscle_groups` (
                        `workoutTypeId` INTEGER NOT NULL,
                        `muscleGroupId` INTEGER NOT NULL,
                        PRIMARY KEY(`workoutTypeId`, `muscleGroupId`),
                        FOREIGN KEY(`workoutTypeId`) REFERENCES `workout_types`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`muscleGroupId`) REFERENCES `muscle_groups`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_type_muscle_groups_workoutTypeId` ON `workout_type_muscle_groups` (`workoutTypeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_type_muscle_groups_muscleGroupId` ON `workout_type_muscle_groups` (`muscleGroupId`)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `isFavorite` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `workout_sets` ADD COLUMN `isDropSet` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `workout_sets` ADD COLUMN `dropOrder` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `body_measurements` ADD COLUMN `calfCm` REAL")
                db.execSQL("ALTER TABLE `body_measurements` ADD COLUMN `glutesCm` REAL")
            }
        }

        private class OpenDatabaseCallback(private val appContext: Context) : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    getInstance(appContext).ensureSeeded(forceRestoreDefaults = false)
                }
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val appContext = context.applicationContext
                val instance = Room.databaseBuilder(
                    appContext,
                    AppDatabase::class.java,
                    "my_gym_tracker.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .addCallback(OpenDatabaseCallback(appContext))
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}