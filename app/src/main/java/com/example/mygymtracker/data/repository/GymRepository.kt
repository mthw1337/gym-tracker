package com.example.mygymtracker.data.repository

import androidx.room.withTransaction
import com.example.mygymtracker.data.local.AppDatabase
import com.example.mygymtracker.data.local.BodyMeasurementEntity
import com.example.mygymtracker.data.local.ExerciseEntity
import com.example.mygymtracker.data.local.ExerciseMuscleGroupCrossRef
import com.example.mygymtracker.data.local.ExerciseWithMuscleGroups
import com.example.mygymtracker.data.local.HardcodedMuscleGroups
import com.example.mygymtracker.data.local.MuscleGroupEntity
import com.example.mygymtracker.data.local.SessionWithSets
import com.example.mygymtracker.data.local.SetWithDate
import com.example.mygymtracker.data.local.WorkoutSessionEntity
import com.example.mygymtracker.data.local.WorkoutSetEntity
import com.example.mygymtracker.data.local.WorkoutTypeEntity
import com.example.mygymtracker.data.local.WorkoutTypeMuscleGroupCrossRef
import com.example.mygymtracker.data.local.WorkoutTypeWithMuscleGroups
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GymRepository(private val db: AppDatabase) {

    private val workoutTypeDao = db.workoutTypeDao()
    private val muscleGroupDao = db.muscleGroupDao()
    private val exerciseDao = db.exerciseDao()
    private val workoutDao = db.workoutDao()
    private val measurementDao = db.measurementDao()

    suspend fun ensureDefaultData(forceRestoreDefaults: Boolean = false) {
        db.ensureSeeded(forceRestoreDefaults = forceRestoreDefaults)
    }

    // Rodzaje treningów
    fun getActiveWorkoutTypes(): Flow<List<WorkoutTypeEntity>> = workoutTypeDao.getActiveWorkoutTypes()
    fun getActiveWorkoutTypesWithGroups(): Flow<List<WorkoutTypeWithMuscleGroups>> =
        workoutTypeDao.getActiveWorkoutTypesWithGroups()
    fun getAllWorkoutTypesWithGroups(): Flow<List<WorkoutTypeWithMuscleGroups>> =
        workoutTypeDao.getAllWorkoutTypesWithGroups()
    fun getAllWorkoutTypes(): Flow<List<WorkoutTypeEntity>> = workoutTypeDao.getAllWorkoutTypes()

    suspend fun addWorkoutTypeWithGroups(name: String, muscleGroupIds: List<Long>) {
        if (name.isBlank()) return
        db.withTransaction {
            val typeId = workoutTypeDao.insert(WorkoutTypeEntity(name = name.trim()))
            if (muscleGroupIds.isNotEmpty()) {
                workoutTypeDao.insertTypeMuscleCrossRefs(
                    muscleGroupIds.distinct().map { gId ->
                        WorkoutTypeMuscleGroupCrossRef(workoutTypeId = typeId, muscleGroupId = gId)
                    }
                )
            }
        }
    }

    suspend fun updateWorkoutTypeWithGroups(type: WorkoutTypeEntity, muscleGroupIds: List<Long>) {
        db.withTransaction {
            workoutTypeDao.update(type)
            workoutTypeDao.deleteTypeMuscleCrossRefs(type.id)
            if (muscleGroupIds.isNotEmpty()) {
                workoutTypeDao.insertTypeMuscleCrossRefs(
                    muscleGroupIds.distinct().map { gId ->
                        WorkoutTypeMuscleGroupCrossRef(workoutTypeId = type.id, muscleGroupId = gId)
                    }
                )
            }
        }
    }

    suspend fun updateWorkoutType(type: WorkoutTypeEntity) = workoutTypeDao.update(type)

    // Zhardcodowane partie mięśniowe (stała kolejność, bez możliwości edycji)
    fun getAllMuscleGroups(): Flow<List<MuscleGroupEntity>> =
        muscleGroupDao.getAllMuscleGroups().map { list ->
            val orderMap = HardcodedMuscleGroups.ALL_NAMES.withIndex()
                .associate { it.value.lowercase() to it.index }
            list.filter { orderMap.containsKey(it.name.trim().lowercase()) }
                .distinctBy { it.name.trim().lowercase() }
                .sortedBy { orderMap[it.name.trim().lowercase()] ?: Int.MAX_VALUE }
        }

    // Ćwiczenia
    fun getActiveExercises(): Flow<List<ExerciseEntity>> = exerciseDao.getActiveExercises()
    fun getAllExercises(): Flow<List<ExerciseEntity>> = exerciseDao.getAllExercises()
    fun getActiveExercisesWithGroups(): Flow<List<ExerciseWithMuscleGroups>> =
        exerciseDao.getActiveExercisesWithGroups()
    fun getAllExercisesWithGroups(): Flow<List<ExerciseWithMuscleGroups>> =
        exerciseDao.getAllExercisesWithGroups()

    suspend fun addExercise(
        name: String,
        notes: String,
        muscleGroupIds: List<Long>,
        isFavorite: Boolean = false
    ): Long {
        return db.withTransaction {
            val exId = exerciseDao.insert(
                ExerciseEntity(
                    name = name.trim(),
                    notes = notes.trim(),
                    isFavorite = isFavorite
                )
            )
            if (muscleGroupIds.isNotEmpty()) {
                exerciseDao.insertCrossRefs(
                    muscleGroupIds.distinct().map { gId ->
                        ExerciseMuscleGroupCrossRef(exerciseId = exId, muscleGroupId = gId)
                    }
                )
            }
            exId
        }
    }

    suspend fun updateExercise(exercise: ExerciseEntity) = exerciseDao.update(exercise)

    suspend fun toggleFavoriteExercise(exercise: ExerciseEntity) {
        exerciseDao.update(exercise.copy(isFavorite = !exercise.isFavorite))
    }

    suspend fun updateExerciseWithGroups(exercise: ExerciseEntity, muscleGroupIds: List<Long>) {
        db.withTransaction {
            exerciseDao.update(exercise)
            exerciseDao.deleteCrossRefsForExercise(exercise.id)
            if (muscleGroupIds.isNotEmpty()) {
                exerciseDao.insertCrossRefs(
                    muscleGroupIds.distinct().map { gId ->
                        ExerciseMuscleGroupCrossRef(exerciseId = exercise.id, muscleGroupId = gId)
                    }
                )
            }
        }
    }

    suspend fun isExerciseUsed(exerciseId: Long): Boolean {
        return exerciseDao.getUsageCountForExercise(exerciseId) > 0
    }

    suspend fun deleteExerciseIfUnused(exercise: ExerciseEntity): Boolean {
        return db.withTransaction {
            val usageCount = exerciseDao.getUsageCountForExercise(exercise.id)
            if (usageCount > 0) {
                false
            } else {
                exerciseDao.delete(exercise)
                true
            }
        }
    }

    // Sesje treningowe i serie
    fun getAllSessionsWithSets(): Flow<List<SessionWithSets>> = workoutDao.getAllSessionsWithSets()

    suspend fun getLastSessionSetsForExercise(exerciseId: Long): List<WorkoutSetEntity> =
        workoutDao.getLastSessionSetsForExercise(exerciseId)

    suspend fun getPersonalBestSetForExercise(exerciseId: Long): WorkoutSetEntity? =
        workoutDao.getPersonalBestSetForExercise(exerciseId)

    fun getExerciseHistory(exerciseId: Long): Flow<List<SetWithDate>> =
        workoutDao.getExerciseHistory(exerciseId)

    suspend fun saveWorkoutSession(
        workoutTypeId: Long,
        dateMillis: Long,
        notes: String,
        sets: List<WorkoutSetEntity>,
        editingSessionId: Long? = null
    ) {
        db.withTransaction {
            val sessionId = if (editingSessionId != null) {
                workoutDao.updateSession(
                    WorkoutSessionEntity(
                        id = editingSessionId,
                        workoutTypeId = workoutTypeId,
                        dateMillis = dateMillis,
                        notes = notes.trim()
                    )
                )
                workoutDao.deleteSetsForSession(editingSessionId)
                editingSessionId
            } else {
                workoutDao.insertSession(
                    WorkoutSessionEntity(
                        workoutTypeId = workoutTypeId,
                        dateMillis = dateMillis,
                        notes = notes.trim()
                    )
                )
            }
            val setsWithSession = sets.map { it.copy(id = 0, sessionId = sessionId) }
            workoutDao.insertSets(setsWithSession)
        }
    }

    suspend fun deleteWorkoutSession(session: WorkoutSessionEntity) {
        workoutDao.deleteSession(session)
    }

    // Pomiary ciała
    fun getAllMeasurementsDesc(): Flow<List<BodyMeasurementEntity>> = measurementDao.getAllMeasurementsDesc()
    fun getAllMeasurementsAsc(): Flow<List<BodyMeasurementEntity>> = measurementDao.getAllMeasurementsAsc()

    suspend fun addMeasurement(measurement: BodyMeasurementEntity) {
        measurementDao.insert(measurement)
    }

    suspend fun updateMeasurement(measurement: BodyMeasurementEntity) {
        measurementDao.update(measurement)
    }

    suspend fun deleteMeasurement(measurement: BodyMeasurementEntity) {
        measurementDao.delete(measurement)
    }
}