package com.example.mygymtracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutTypeDao {
    @Query("SELECT * FROM workout_types WHERE isArchived = 0 ORDER BY id ASC")
    fun getActiveWorkoutTypes(): Flow<List<WorkoutTypeEntity>>

    @Transaction
    @Query("SELECT * FROM workout_types WHERE isArchived = 0 ORDER BY id ASC")
    fun getActiveWorkoutTypesWithGroups(): Flow<List<WorkoutTypeWithMuscleGroups>>

    @Transaction
    @Query("SELECT * FROM workout_types ORDER BY isArchived ASC, id ASC")
    fun getAllWorkoutTypesWithGroups(): Flow<List<WorkoutTypeWithMuscleGroups>>

    @Query("SELECT * FROM workout_types ORDER BY isArchived ASC, id ASC")
    fun getAllWorkoutTypes(): Flow<List<WorkoutTypeEntity>>

    @Query("SELECT * FROM workout_types")
    suspend fun getAllWorkoutTypesOnce(): List<WorkoutTypeEntity>

    @Query("SELECT * FROM workout_type_muscle_groups")
    suspend fun getAllTypeMuscleCrossRefsOnce(): List<WorkoutTypeMuscleGroupCrossRef>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(type: WorkoutTypeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(types: List<WorkoutTypeEntity>): List<Long>

    @Update
    suspend fun update(type: WorkoutTypeEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTypeMuscleCrossRefs(refs: List<WorkoutTypeMuscleGroupCrossRef>)

    @Query("DELETE FROM workout_type_muscle_groups WHERE workoutTypeId = :workoutTypeId")
    suspend fun deleteTypeMuscleCrossRefs(workoutTypeId: Long)
}

@Dao
interface MuscleGroupDao {
    @Query("SELECT * FROM muscle_groups ORDER BY id ASC")
    fun getAllMuscleGroups(): Flow<List<MuscleGroupEntity>>

    @Query("SELECT * FROM muscle_groups")
    suspend fun getAllMuscleGroupsOnce(): List<MuscleGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(group: MuscleGroupEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(groups: List<MuscleGroupEntity>): List<Long>

    @Update
    suspend fun update(group: MuscleGroupEntity)
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises WHERE isArchived = 0 ORDER BY isFavorite DESC, name COLLATE NOCASE ASC")
    fun getActiveExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY isArchived ASC, isFavorite DESC, name COLLATE NOCASE ASC")
    fun getAllExercises(): Flow<List<ExerciseEntity>>

    @Transaction
    @Query("SELECT * FROM exercises WHERE isArchived = 0 ORDER BY isFavorite DESC, name COLLATE NOCASE ASC")
    fun getActiveExercisesWithGroups(): Flow<List<ExerciseWithMuscleGroups>>

    @Transaction
    @Query("SELECT * FROM exercises ORDER BY isArchived ASC, isFavorite DESC, name COLLATE NOCASE ASC")
    fun getAllExercisesWithGroups(): Flow<List<ExerciseWithMuscleGroups>>

    @Query("SELECT * FROM exercises")
    suspend fun getAllExercisesOnce(): List<ExerciseEntity>

    @Query("SELECT * FROM exercise_muscle_groups")
    suspend fun getAllCrossRefsOnce(): List<ExerciseMuscleGroupCrossRef>

    @Query("SELECT COUNT(*) FROM workout_sets WHERE exerciseId = :exerciseId")
    suspend fun getUsageCountForExercise(exerciseId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(exercise: ExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    @Update
    suspend fun update(exercise: ExerciseEntity)

    @Delete
    suspend fun delete(exercise: ExerciseEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRefs(refs: List<ExerciseMuscleGroupCrossRef>)

    @Query("DELETE FROM exercise_muscle_groups WHERE exerciseId = :exerciseId")
    suspend fun deleteCrossRefsForExercise(exerciseId: Long)
}

@Dao
interface WorkoutDao {
    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY dateMillis DESC, id DESC")
    fun getAllSessionsWithSets(): Flow<List<SessionWithSets>>

    @Query("SELECT * FROM workout_sessions")
    suspend fun getAllSessionsOnce(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sets")
    suspend fun getAllSetsOnce(): List<WorkoutSetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<WorkoutSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<WorkoutSetEntity>)

    @Query("DELETE FROM workout_sets WHERE sessionId = :sessionId")
    suspend fun deleteSetsForSession(sessionId: Long)

    @Delete
    suspend fun deleteSession(session: WorkoutSessionEntity)

    @Query(
        """
        SELECT ws.* FROM workout_sets ws
        INNER JOIN workout_sessions s ON ws.sessionId = s.id
        WHERE ws.exerciseId = :exerciseId
          AND s.id = (
              SELECT s2.id FROM workout_sessions s2
              INNER JOIN workout_sets ws2 ON ws2.sessionId = s2.id
              WHERE ws2.exerciseId = :exerciseId
              ORDER BY s2.dateMillis DESC, s2.id DESC
              LIMIT 1
          )
        ORDER BY ws.setNumber ASC, ws.dropOrder ASC
        """
    )
    suspend fun getLastSessionSetsForExercise(exerciseId: Long): List<WorkoutSetEntity>

    @Query(
        """
        SELECT * FROM workout_sets
        WHERE exerciseId = :exerciseId
        ORDER BY weightKg DESC, reps DESC
        LIMIT 1
        """
    )
    suspend fun getPersonalBestSetForExercise(exerciseId: Long): WorkoutSetEntity?

    @Query(
        """
        SELECT ws.id AS setId,
               ws.sessionId AS sessionId,
               s.dateMillis AS dateMillis,
               ws.exerciseId AS exerciseId,
               ws.setNumber AS setNumber,
               ws.weightKg AS weightKg,
               ws.reps AS reps
        FROM workout_sets ws
        INNER JOIN workout_sessions s ON ws.sessionId = s.id
        WHERE ws.exerciseId = :exerciseId
        ORDER BY s.dateMillis ASC, ws.setNumber ASC, ws.dropOrder ASC
        """
    )
    fun getExerciseHistory(exerciseId: Long): Flow<List<SetWithDate>>
}

@Dao
interface MeasurementDao {
    @Query("SELECT * FROM body_measurements ORDER BY dateMillis DESC, id DESC")
    fun getAllMeasurementsDesc(): Flow<List<BodyMeasurementEntity>>

    @Query("SELECT * FROM body_measurements ORDER BY dateMillis ASC, id ASC")
    fun getAllMeasurementsAsc(): Flow<List<BodyMeasurementEntity>>

    @Query("SELECT * FROM body_measurements")
    suspend fun getAllMeasurementsOnce(): List<BodyMeasurementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(measurement: BodyMeasurementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(measurements: List<BodyMeasurementEntity>)

    @Update
    suspend fun update(measurement: BodyMeasurementEntity)

    @Delete
    suspend fun delete(measurement: BodyMeasurementEntity)
}