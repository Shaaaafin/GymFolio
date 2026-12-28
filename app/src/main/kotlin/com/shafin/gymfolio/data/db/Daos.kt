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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(routine: RoutineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDay(day: WorkoutDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplateExercises(items: List<TemplateExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplateSets(items: List<TemplateSetEntity>)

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
