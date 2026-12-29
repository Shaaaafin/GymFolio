package com.shafin.gymfolio.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isDefault: Boolean = false,
    val lastCompletedDayId: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "workout_days",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("routineId")],
)
data class WorkoutDayEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val name: String,
    val sortOrder: Int = 0,
    val lastPerformedIso: String? = null,
    val lastDelta: String = "",
)

@Entity(
    tableName = "template_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutDayEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutDayId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workoutDayId")],
)
data class TemplateExerciseEntity(
    @PrimaryKey val id: String,
    val workoutDayId: String,
    val exerciseId: String,
    val note: String = "",
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "template_sets",
    foreignKeys = [
        ForeignKey(
            entity = TemplateExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateExerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("templateExerciseId")],
)
data class TemplateSetEntity(
    @PrimaryKey val id: String,
    val templateExerciseId: String,
    val reps: Int,
    val weightKg: Double? = null,
    val sortOrder: Int = 0,
)

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val artKey: String? = null,
    val name: String,
    val equipment: String,
    val muscleGroup: String,
    val defaultWeightKg: Double? = null,
    val primaryMusclesJson: String,
    val secondaryMusclesJson: String,
    val cuesJson: String,
    val customMediaUri: String? = null,
    val isCustom: Boolean = false,
)

@Entity(
    tableName = "history_logs",
    indices = [Index(value = ["dateIso", "timestampMs"])],
)
data class HistoryLogEntity(
    @PrimaryKey val id: String,
    val kind: String, // "workout" | "activity"
    val dateIso: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val title: String,
    val routineName: String = "",
    val durationSec: Long = 0,
    val distanceKm: Double? = null,
    val inclinePct: Double? = null,
    val speedKmh: Double? = null,
    val steps: Int? = null,
    val caloriesKcal: Int? = null,
    val notes: String = "",
    val category: String = "",
    val prsJson: String = "[]",
    val deltaText: String = "",
)

@Entity(
    tableName = "logged_exercises",
    foreignKeys = [
        ForeignKey(
            entity = HistoryLogEntity::class,
            parentColumns = ["id"],
            childColumns = ["historyLogId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("historyLogId")],
)
data class LoggedExerciseEntity(
    @PrimaryKey val id: String,
    val historyLogId: String,
    val exerciseId: String,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "logged_sets",
    foreignKeys = [
        ForeignKey(
            entity = LoggedExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["loggedExerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("loggedExerciseId")],
)
data class LoggedSetEntity(
    @PrimaryKey val id: String,
    val loggedExerciseId: String,
    val reps: Int,
    val weightKg: Double? = null,
    val sortOrder: Int = 0,
)

@Entity(tableName = "body_measurements")
data class BodyMeasurementEntity(
    @PrimaryKey val dateIso: String,
    val weightKg: Double? = null,
    val heightCm: Double? = null,
    val neckCm: Double? = null,
    val shouldersCm: Double? = null,
    val chestCm: Double? = null,
    val waistCm: Double? = null,
    val hipsCm: Double? = null,
    val bicepLCm: Double? = null,
    val bicepRCm: Double? = null,
    val forearmLCm: Double? = null,
    val forearmRCm: Double? = null,
    val wristLCm: Double? = null,
    val wristRCm: Double? = null,
    val thighLCm: Double? = null,
    val thighRCm: Double? = null,
    val calfLCm: Double? = null,
    val calfRCm: Double? = null,
    val ankleLCm: Double? = null,
    val ankleRCm: Double? = null,
)

@Entity(tableName = "active_draft")
data class ActiveDraftEntity(
    @PrimaryKey val singletonId: Int = 1,
    val dayId: String,
    val dayName: String,
    val routineName: String,
    val startedAtMs: Long,
    val restEndAtMs: Long? = null,
    val payloadJson: String,
)
