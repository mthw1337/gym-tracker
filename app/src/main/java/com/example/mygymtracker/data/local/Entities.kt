package com.example.mygymtracker.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

object HardcodedMuscleGroups {
    val ALL_NAMES: List<String> = listOf(
        "Klatka piersiowa",
        "Plecy",
        "Barki",
        "Biceps",
        "Triceps",
        "Przedramiona",
        "Czworogłowy uda",
        "Dwugłowy uda",
        "Pośladki",
        "Łydki",
        "Brzuch"
    )
}

@Entity(tableName = "workout_types")
data class WorkoutTypeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isArchived: Boolean = false
)

@Entity(tableName = "muscle_groups")
data class MuscleGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

@Entity(
    tableName = "workout_type_muscle_groups",
    primaryKeys = ["workoutTypeId", "muscleGroupId"],
    foreignKeys = [
        ForeignKey(
            entity = WorkoutTypeEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutTypeId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MuscleGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["muscleGroupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workoutTypeId"), Index("muscleGroupId")]
)
data class WorkoutTypeMuscleGroupCrossRef(
    val workoutTypeId: Long,
    val muscleGroupId: Long
)

data class WorkoutTypeWithMuscleGroups(
    @Embedded val workoutType: WorkoutTypeEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = WorkoutTypeMuscleGroupCrossRef::class,
            parentColumn = "workoutTypeId",
            entityColumn = "muscleGroupId"
        )
    )
    val muscleGroups: List<MuscleGroupEntity>
)

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val notes: String = "",
    val isArchived: Boolean = false,
    val isFavorite: Boolean = false
)

@Entity(
    tableName = "exercise_muscle_groups",
    primaryKeys = ["exerciseId", "muscleGroupId"],
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MuscleGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["muscleGroupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("exerciseId"), Index("muscleGroupId")]
)
data class ExerciseMuscleGroupCrossRef(
    val exerciseId: Long,
    val muscleGroupId: Long
)

data class ExerciseWithMuscleGroups(
    @Embedded val exercise: ExerciseEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = ExerciseMuscleGroupCrossRef::class,
            parentColumn = "exerciseId",
            entityColumn = "muscleGroupId"
        )
    )
    val muscleGroups: List<MuscleGroupEntity>
)

@Entity(
    tableName = "workout_sessions",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutTypeEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutTypeId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("workoutTypeId"), Index("dateMillis")]
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutTypeId: Long,
    val dateMillis: Long,
    val notes: String = ""
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("sessionId"), Index("exerciseId")]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val exerciseOrder: Int,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val isDropSet: Boolean = false,
    val dropOrder: Int = 0
)

@Entity(
    tableName = "body_measurements",
    indices = [Index("dateMillis")]
)
data class BodyMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateMillis: Long,
    val weightKg: Double? = null,
    val thighCm: Double? = null,
    val abdomenCm: Double? = null,
    val chestCm: Double? = null,
    val armCm: Double? = null,
    val calfCm: Double? = null,
    val glutesCm: Double? = null
)

data class SessionWithSets(
    @Embedded val session: WorkoutSessionEntity,
    @Relation(
        parentColumn = "workoutTypeId",
        entityColumn = "id"
    )
    val workoutType: WorkoutTypeEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "sessionId"
    )
    val sets: List<WorkoutSetEntity>
)

data class SetWithDate(
    val setId: Long,
    val sessionId: Long,
    val dateMillis: Long,
    val exerciseId: Long,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int
)