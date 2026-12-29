package com.shafin.gymfolio.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines ORDER BY sortOrder ASC, createdAtMs ASC")
    fun observeRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM workout_days WHERE routineId = :routineId ORDER BY sortOrder ASC")
    fun observeDays(routineId: String): Flow<List<WorkoutDayEntity>>

    @Query("SELECT * FROM workout_days ORDER BY sortOrder ASC")
    fun observeAllDays(): Flow<List<WorkoutDayEntity>>

    @Query("SELECT * FROM template_exercises ORDER BY sortOrder ASC")
    fun observeAllTemplateExercises(): Flow<List<TemplateExerciseEntity>>

    @Query("SELECT * FROM template_sets ORDER BY sortOrder ASC")
    fun observeAllTemplateSets(): Flow<List<TemplateSetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(routine: RoutineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDay(day: WorkoutDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplateExercises(items: List<TemplateExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplateSets(items: List<TemplateSetEntity>)

    @Query("UPDATE routines SET name = :name WHERE id = :routineId")
    suspend fun renameRoutine(routineId: String, name: String)

    @Query("UPDATE routines SET lastCompletedDayId = :dayId WHERE id = :routineId")
    suspend fun updateLastCompletedDay(routineId: String, dayId: String)

    @Query("DELETE FROM template_exercises WHERE workoutDayId = :dayId")
    suspend fun deleteTemplateExercisesForDay(dayId: String)

    @Query("SELECT * FROM workout_days WHERE id = :dayId LIMIT 1")
    suspend fun getDayById(dayId: String): WorkoutDayEntity?

    @Query("DELETE FROM workout_days WHERE id = :dayId")
    suspend fun deleteDay(dayId: String)

    @Transaction
    suspend fun replaceDayContent(
        day: WorkoutDayEntity,
        exercises: List<TemplateExerciseEntity>,
        sets: List<TemplateSetEntity>,
    ) {
        upsertDay(day)
        deleteTemplateExercisesForDay(day.id)
        if (exercises.isNotEmpty()) upsertTemplateExercises(exercises)
        if (sets.isNotEmpty()) upsertTemplateSets(sets)
    }

    @Query("UPDATE routines SET isDefault = CASE WHEN id = :routineId THEN 1 ELSE 0 END")
    suspend fun setDefaultRoutine(routineId: String)

    @Query("UPDATE routines SET isDefault = 0 WHERE id = :routineId")
    suspend fun clearDefaultRoutine(routineId: String)

    @Query("DELETE FROM routines WHERE id = :routineId")
    suspend fun deleteRoutine(routineId: String)
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises ORDER BY name ASC")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ExerciseEntity)

    @Query("DELETE FROM exercises WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustom(id: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history_logs ORDER BY dateIso DESC, timestampMs DESC")
    fun observeAll(): Flow<List<HistoryLogEntity>>

    @Query("SELECT * FROM logged_exercises ORDER BY sortOrder ASC")
    fun observeAllLoggedExercises(): Flow<List<LoggedExerciseEntity>>

    @Query("SELECT * FROM logged_sets ORDER BY sortOrder ASC")
    fun observeAllLoggedSets(): Flow<List<LoggedSetEntity>>

    @Query("SELECT * FROM history_logs WHERE kind != 'activity' ORDER BY dateIso DESC, timestampMs DESC")
    suspend fun getAllWorkoutLogsOrdered(): List<HistoryLogEntity>

    @Query("SELECT * FROM logged_exercises")
    suspend fun getAllLoggedExercises(): List<LoggedExerciseEntity>

    @Query("SELECT * FROM logged_sets")
    suspend fun getAllLoggedSets(): List<LoggedSetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HistoryLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercises(items: List<LoggedExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSets(items: List<LoggedSetEntity>)

    @Query("DELETE FROM history_logs WHERE id = :id")
    suspend fun deleteLog(id: String)

    @Transaction
    suspend fun saveFullWorkout(
        log: HistoryLogEntity,
        exercises: List<LoggedExerciseEntity>,
        sets: List<LoggedSetEntity>,
    ) {
        upsertLog(log)
        upsertExercises(exercises)
        upsertSets(sets)
    }
}

@Dao
interface BodyMeasurementDao {
    @Query("SELECT * FROM body_measurements ORDER BY dateIso ASC")
    fun observeAll(): Flow<List<BodyMeasurementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: BodyMeasurementEntity)

    @Query("DELETE FROM body_measurements WHERE dateIso = :dateIso")
    suspend fun delete(dateIso: String)
}

@Dao
interface ActiveDraftDao {
    @Query("SELECT * FROM active_draft WHERE singletonId = 1")
    fun observeDraft(): Flow<ActiveDraftEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDraft(draft: ActiveDraftEntity)

    @Query("DELETE FROM active_draft WHERE singletonId = 1")
    suspend fun clearDraft()
}
