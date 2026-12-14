package com.example.mygymtracker.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.mygymtracker.data.local.AppDatabase
import com.example.mygymtracker.data.local.BodyMeasurementEntity
import com.example.mygymtracker.data.local.ExerciseEntity
import com.example.mygymtracker.data.local.ExerciseMuscleGroupCrossRef
import com.example.mygymtracker.data.local.MuscleGroupEntity
import com.example.mygymtracker.data.local.WorkoutSessionEntity
import com.example.mygymtracker.data.local.WorkoutSetEntity
import com.example.mygymtracker.data.local.WorkoutTypeEntity
import com.example.mygymtracker.data.local.WorkoutTypeMuscleGroupCrossRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data class BackupPayload(
    val version: Int = 5,
    val exportedAtMillis: Long,
    val workoutTypes: List<WorkoutTypeDto>,
    val muscleGroups: List<MuscleGroupDto> = emptyList(),
    val workoutTypeMuscleGroups: List<WorkoutTypeMuscleGroupDto> = emptyList(),
    val exercises: List<ExerciseDto>,
    val exerciseMuscleGroups: List<ExerciseMuscleGroupDto> = emptyList(),
    val sessions: List<WorkoutSessionDto>,
    val sets: List<WorkoutSetDto>,
    val measurements: List<BodyMeasurementDto>
)

@Serializable
data class WorkoutTypeDto(val id: Long, val name: String, val isArchived: Boolean)

@Serializable
data class MuscleGroupDto(val id: Long, val name: String)

@Serializable
data class WorkoutTypeMuscleGroupDto(val workoutTypeId: Long, val muscleGroupId: Long)

@Serializable
data class ExerciseDto(
    val id: Long,
    val name: String,
    val notes: String,
    val isArchived: Boolean,
    val isFavorite: Boolean = false
)

@Serializable
data class ExerciseMuscleGroupDto(val exerciseId: Long, val muscleGroupId: Long)

@Serializable
data class WorkoutSessionDto(val id: Long, val workoutTypeId: Long, val dateMillis: Long, val notes: String)

@Serializable
data class WorkoutSetDto(
    val id: Long,
    val sessionId: Long,
    val exerciseId: Long,
    val exerciseOrder: Int,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val isDropSet: Boolean = false,
    val dropOrder: Int = 0
)

@Serializable
data class BodyMeasurementDto(
    val id: Long,
    val dateMillis: Long,
    val weightKg: Double?,
    val thighCm: Double?,
    val abdomenCm: Double?,
    val chestCm: Double?,
    val armCm: Double?
)

class BackupManager(private val db: AppDatabase) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportJsonToUri(context: Context, uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = BackupPayload(
                exportedAtMillis = System.currentTimeMillis(),
                workoutTypes = db.workoutTypeDao().getAllWorkoutTypesOnce().map {
                    WorkoutTypeDto(it.id, it.name, it.isArchived)
                },
                muscleGroups = db.muscleGroupDao().getAllMuscleGroupsOnce().map {
                    MuscleGroupDto(it.id, it.name)
                },
                workoutTypeMuscleGroups = db.workoutTypeDao().getAllTypeMuscleCrossRefsOnce().map {
                    WorkoutTypeMuscleGroupDto(it.workoutTypeId, it.muscleGroupId)
                },
                exercises = db.exerciseDao().getAllExercisesOnce().map {
                    ExerciseDto(it.id, it.name, it.notes, it.isArchived, it.isFavorite)
                },
                exerciseMuscleGroups = db.exerciseDao().getAllCrossRefsOnce().map {
                    ExerciseMuscleGroupDto(it.exerciseId, it.muscleGroupId)
                },
                sessions = db.workoutDao().getAllSessionsOnce().map {
                    WorkoutSessionDto(it.id, it.workoutTypeId, it.dateMillis, it.notes)
                },
                sets = db.workoutDao().getAllSetsOnce().map {
                    WorkoutSetDto(
                        it.id,
                        it.sessionId,
                        it.exerciseId,
                        it.exerciseOrder,
                        it.setNumber,
                        it.weightKg,
                        it.reps,
                        it.isDropSet,
                        it.dropOrder
                    )
                },
                measurements = db.measurementDao().getAllMeasurementsOnce().map {
                    BodyMeasurementDto(it.id, it.dateMillis, it.weightKg, it.thighCm, it.abdomenCm, it.chestCm, it.armCm)
                }
            )
            val serialized = json.encodeToString(payload)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(serialized.toByteArray(Charsets.UTF_8))
            } ?: error("Nie udało się otworzyć strumienia zapisu.")
        }
    }

    suspend fun importJsonFromUri(context: Context, uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Nie udało się odczytać pliku.")

            val payload = json.decodeFromString<BackupPayload>(content)

            db.withTransaction {
                db.clearAllData()
                db.workoutTypeDao().insertAll(
                    payload.workoutTypes.map { WorkoutTypeEntity(it.id, it.name, it.isArchived) }
                )
                db.muscleGroupDao().insertAll(
                    payload.muscleGroups.map { MuscleGroupEntity(it.id, it.name) }
                )
                db.workoutTypeDao().insertTypeMuscleCrossRefs(
                    payload.workoutTypeMuscleGroups.map {
                        WorkoutTypeMuscleGroupCrossRef(it.workoutTypeId, it.muscleGroupId)
                    }
                )
                db.exerciseDao().insertAll(
                    payload.exercises.map {
                        ExerciseEntity(it.id, it.name, it.notes, it.isArchived, it.isFavorite)
                    }
                )
                db.exerciseDao().insertCrossRefs(
                    payload.exerciseMuscleGroups.map {
                        ExerciseMuscleGroupCrossRef(it.exerciseId, it.muscleGroupId)
                    }
                )
                db.workoutDao().insertSessions(
                    payload.sessions.map { WorkoutSessionEntity(it.id, it.workoutTypeId, it.dateMillis, it.notes) }
                )
                db.workoutDao().insertSets(
                    payload.sets.map {
                        WorkoutSetEntity(
                            it.id,
                            it.sessionId,
                            it.exerciseId,
                            it.exerciseOrder,
                            it.setNumber,
                            it.weightKg,
                            it.reps,
                            it.isDropSet,
                            it.dropOrder
                        )
                    }
                )
                db.measurementDao().insertAll(
                    payload.measurements.map {
                        BodyMeasurementEntity(it.id, it.dateMillis, it.weightKg, it.thighCm, it.abdomenCm, it.chestCm, it.armCm)
                    }
                )
            }
        }
    }

    suspend fun exportCsvToUri(context: Context, uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val typesMap = db.workoutTypeDao().getAllWorkoutTypesOnce().associateBy { it.id }
            val exercisesMap = db.exerciseDao().getAllExercisesOnce().associateBy { it.id }
            val sessionsMap = db.workoutDao().getAllSessionsOnce().associateBy { it.id }
            val sets = db.workoutDao().getAllSetsOnce()

            val sb = StringBuilder()
            sb.appendLine("Data;TypTreningu;Cwiczenie;Seria;Drop;Ciezar_kg;Powtorzenia")
            for (s in sets.sortedWith(compareBy({ it.sessionId }, { it.exerciseOrder }, { it.setNumber }, { it.dropOrder }))) {
                val session = sessionsMap[s.sessionId]
                val dateStr = session?.let { dateFormat.format(Date(it.dateMillis)) } ?: ""
                val typeName = session?.let { typesMap[it.workoutTypeId]?.name } ?: ""
                val exName = exercisesMap[s.exerciseId]?.name ?: ""
                val dropLabel = if (s.isDropSet) "Drop ${s.dropOrder}" else "Glowna"
                sb.appendLine("$dateStr;$typeName;$exName;${s.setNumber};$dropLabel;${s.weightKg};${s.reps}")
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(sb.toString().toByteArray(Charsets.UTF_8))
            } ?: error("Nie udało się zapisać pliku CSV.")
        }
    }
}