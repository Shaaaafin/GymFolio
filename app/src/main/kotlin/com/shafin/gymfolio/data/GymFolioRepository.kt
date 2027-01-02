package com.shafin.gymfolio.data

import androidx.compose.runtime.Immutable
import androidx.room.withTransaction
import com.shafin.gymfolio.data.assets.AssetCatalogLoader
import com.shafin.gymfolio.data.db.ActiveDraftEntity
import com.shafin.gymfolio.data.db.BodyMeasurementEntity
import com.shafin.gymfolio.data.db.ExerciseEntity
import com.shafin.gymfolio.data.db.GymFolioDatabase
import com.shafin.gymfolio.data.db.HistoryLogEntity
import com.shafin.gymfolio.data.db.LoggedExerciseEntity
import com.shafin.gymfolio.data.db.LoggedSetEntity
import com.shafin.gymfolio.data.db.RoutineEntity
import com.shafin.gymfolio.data.db.TemplateExerciseEntity
import com.shafin.gymfolio.data.db.TemplateSetEntity
import com.shafin.gymfolio.data.db.WorkoutDayEntity
import com.shafin.gymfolio.domain.ActiveExerciseState
import com.shafin.gymfolio.domain.ActiveSetState
import com.shafin.gymfolio.domain.ActiveWorkoutLogic
import com.shafin.gymfolio.domain.ActiveWorkoutPayload
import com.shafin.gymfolio.domain.BackupBodyMeasurement
import com.shafin.gymfolio.domain.BackupExerciseRef
import com.shafin.gymfolio.domain.BackupHistoryLog
import com.shafin.gymfolio.domain.BackupRoutine
import com.shafin.gymfolio.domain.BackupSet
import com.shafin.gymfolio.domain.BackupWorkoutDay
import com.shafin.gymfolio.domain.CompletedWorkoutSummary
import com.shafin.gymfolio.domain.ExerciseSemantics
import com.shafin.gymfolio.domain.GymFolioBackupV1
import com.shafin.gymfolio.domain.ParsedExercise
import com.shafin.gymfolio.domain.ParsedRoutine
import com.shafin.gymfolio.domain.ParsedSet
import com.shafin.gymfolio.domain.ParsedWorkoutDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.UUID

@Immutable
data class TemplateExerciseWithSets(
    val entity: TemplateExerciseEntity,
    val sets: List<TemplateSetEntity>,
)

@Immutable
data class WorkoutDayWithExercises(
    val day: WorkoutDayEntity,
    val exercises: List<TemplateExerciseWithSets>,
) {
    val totalSets: Int get() = exercises.sumOf { it.sets.size }
}

@Immutable
data class RoutineWithDays(
    val routine: RoutineEntity,
    val days: List<WorkoutDayWithExercises>,
)

@Immutable
data class HistoryExerciseWithSets(
    val entity: LoggedExerciseEntity,
    val sets: List<LoggedSetEntity>,
)

@Immutable
data class HistoryEntryWithExercises(
    val log: HistoryLogEntity,
    val exercises: List<HistoryExerciseWithSets>,
)

/**
 * Single repository coordinating Room persistence, catalog seeding,
 * routines/rotation queue mutations, and workout/routine imports.
 */
class GymFolioRepository(
    private val db: GymFolioDatabase,
    private val assetCatalog: AssetCatalogLoader,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun ensureCatalogSeeded() = withContext(Dispatchers.IO) {
        if (db.exerciseDao().count() > 0) return@withContext
        val bundled = assetCatalog.loadExercises()
        val entities = bundled.map { ex ->
            ExerciseEntity(
                id = ex.id,
                artKey = ex.art,
                name = ex.name,
                equipment = ex.eq,
                muscleGroup = ex.group,
                defaultWeightKg = ex.defaultWeightKg,
                primaryMusclesJson = json.encodeToString(ex.primary),
                secondaryMusclesJson = json.encodeToString(ex.secondary),
                cuesJson = json.encodeToString(ex.cues),
                isCustom = false,
            )
        }
        db.exerciseDao().upsertAll(entities)
    }

    fun observeExercises(): Flow<List<ExerciseEntity>> = db.exerciseDao().observeAll().distinctUntilChanged()

    suspend fun createCustomExercise(
        name: String,
        equipment: String,
        primaryMuscle: String,
        defaultWeightKg: Double?,
        customMediaUri: String?,
    ): String = withContext(Dispatchers.IO) {
        val id = "cx_${UUID.randomUUID().toString().take(8)}"
        db.exerciseDao().upsert(
            ExerciseEntity(
                id = id,
                artKey = null,
                name = name.trim(),
                equipment = equipment,
                muscleGroup = primaryMuscle.replaceFirstChar { it.uppercase() },
                defaultWeightKg = defaultWeightKg,
                primaryMusclesJson = json.encodeToString(listOf(primaryMuscle)),
                secondaryMusclesJson = "[]",
                cuesJson = json.encodeToString(listOf("Custom exercise created by you.")),
                customMediaUri = customMediaUri,
                isCustom = true,
            ),
        )
        id
    }

    fun observeHistory(): Flow<List<HistoryLogEntity>> = db.historyDao().observeAll()

    fun observeFullHistory(): Flow<List<HistoryEntryWithExercises>> =
        combine(
            db.historyDao().observeAll(),
            db.historyDao().observeAllLoggedExercises(),
            db.historyDao().observeAllLoggedSets(),
        ) { logs, exercises, sets ->
            val setsByEx = sets.groupBy { it.loggedExerciseId }
            val exByLog = exercises.groupBy { it.historyLogId }
            logs.map { log ->
                HistoryEntryWithExercises(
                    log = log,
                    exercises = (exByLog[log.id] ?: emptyList())
                        .sortedBy { it.sortOrder }
                        .map { ex ->
                            HistoryExerciseWithSets(
                                entity = ex,
                                sets = (setsByEx[ex.id] ?: emptyList()).sortedBy { it.sortOrder },
                            )
                        },
                )
            }
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    suspend fun logActivity(
        title: String,
        category: String,
        dateIso: String,
        durationMin: Int,
        distanceKm: Double?,
        notes: String,
        inclinePct: Double? = null,
        speedKmh: Double? = null,
        steps: Int? = null,
        caloriesKcal: Int? = null,
    ) = withContext(Dispatchers.IO) {
        db.historyDao().upsertLog(
            HistoryLogEntity(
                id = "a_${UUID.randomUUID().toString().take(8)}",
                kind = "activity",
                dateIso = dateIso,
                timestampMs = System.currentTimeMillis(),
                title = title.trim(),
                category = category,
                durationSec = durationMin.coerceAtLeast(0) * 60L,
                distanceKm = distanceKm?.takeIf { it > 0.0 },
                inclinePct = inclinePct?.takeIf { it >= 0.0 },
                speedKmh = speedKmh?.takeIf { it > 0.0 },
                steps = steps?.takeIf { it > 0 },
                caloriesKcal = caloriesKcal?.takeIf { it > 0 },
                notes = notes.trim(),
            ),
        )
    }

    suspend fun deleteHistoryEntry(id: String) = withContext(Dispatchers.IO) {
        db.historyDao().deleteLog(id)
    }

    suspend fun saveBodyMeasurement(entry: BodyMeasurementEntity) = withContext(Dispatchers.IO) {
        db.bodyMeasurementDao().upsert(entry)
    }

    suspend fun exportBackupV1(
        routines: List<RoutineWithDays>,
        history: List<HistoryEntryWithExercises>,
        bodyLogs: List<BodyMeasurementEntity>,
    ): GymFolioBackupV1 = withContext(Dispatchers.Default) {
        GymFolioBackupV1(
            app = "GymFolio",
            schemaVersion = 1,
            exportedDateIso = LocalDate.now().toString(),
            routines = routines.map { r ->
                BackupRoutine(
                    id = r.routine.id,
                    name = r.routine.name,
                    isDefault = r.routine.isDefault,
                    lastCompletedDayId = r.routine.lastCompletedDayId,
                    createdAtMs = r.routine.createdAtMs,
                    sortOrder = r.routine.sortOrder,
                    days = r.days.map { d ->
                        BackupWorkoutDay(
                            id = d.day.id,
                            name = d.day.name,
                            sortOrder = d.day.sortOrder,
                            lastPerformedIso = d.day.lastPerformedIso,
                            lastDelta = d.day.lastDelta,
                            exercises = d.exercises.map { ex ->
                                BackupExerciseRef(
                                    exerciseId = ex.entity.exerciseId,
                                    note = ex.entity.note,
                                    sets = ex.sets.map { s -> BackupSet(s.reps, s.weightKg) },
                                )
                            },
                        )
                    },
                )
            },
            history = history.map { h ->
                BackupHistoryLog(
                    id = h.log.id,
                    kind = h.log.kind,
                    dateIso = h.log.dateIso,
                    timestampMs = h.log.timestampMs,
                    title = h.log.title,
                    routineName = h.log.routineName,
                    durationSec = h.log.durationSec,
                    distanceKm = h.log.distanceKm,
                    inclinePct = h.log.inclinePct,
                    speedKmh = h.log.speedKmh,
                    steps = h.log.steps,
                    caloriesKcal = h.log.caloriesKcal,
                    notes = h.log.notes,
                    category = h.log.category,
                    prsJson = h.log.prsJson,
                    deltaText = h.log.deltaText,
                    exercises = h.exercises.map { ex ->
                        BackupExerciseRef(
                            exerciseId = ex.entity.exerciseId,
                            sets = ex.sets.map { s -> BackupSet(s.reps, s.weightKg) },
                        )
                    },
                )
            },
            bodyLogs = bodyLogs.map { b ->
                BackupBodyMeasurement(
                    dateIso = b.dateIso,
                    weightKg = b.weightKg,
                    heightCm = b.heightCm,
                    neckCm = b.neckCm,
                    shouldersCm = b.shouldersCm,
                    chestCm = b.chestCm,
                    waistCm = b.waistCm,
                    hipsCm = b.hipsCm,
                    bicepLCm = b.bicepLCm,
                    bicepRCm = b.bicepRCm,
                    forearmLCm = b.forearmLCm,
                    forearmRCm = b.forearmRCm,
                    wristLCm = b.wristLCm,
                    wristRCm = b.wristRCm,
                    thighLCm = b.thighLCm,
                    thighRCm = b.thighRCm,
                    calfLCm = b.calfLCm,
                    calfRCm = b.calfRCm,
                    ankleLCm = b.ankleLCm,
                    ankleRCm = b.ankleRCm,
                )
            },
        )
    }

    suspend fun restoreBackupAtomically(backup: GymFolioBackupV1) = withContext(Dispatchers.IO) {
        db.withTransaction {
            for (r in backup.routines) {
                db.routineDao().upsertRoutine(
                    RoutineEntity(
                        id = r.id,
                        name = r.name,
                        isDefault = r.isDefault,
                        lastCompletedDayId = r.lastCompletedDayId,
                        createdAtMs = r.createdAtMs,
                        sortOrder = r.sortOrder,
                    ),
                )
                for (d in r.days) {
                    val teList = mutableListOf<TemplateExerciseEntity>()
                    val tsList = mutableListOf<TemplateSetEntity>()
                    d.exercises.forEachIndexed { ei, ex ->
                        val teId = "te_${UUID.randomUUID().toString().take(8)}"
                        teList.add(TemplateExerciseEntity(teId, d.id, ex.exerciseId, ex.note, ei))
                        ex.sets.forEachIndexed { si, s ->
                            tsList.add(TemplateSetEntity("ts_${UUID.randomUUID().toString().take(8)}", teId, s.reps.coerceAtLeast(1), s.weightKg, si))
                        }
                    }
                    db.routineDao().replaceDayContent(
                        WorkoutDayEntity(d.id, r.id, d.name, d.sortOrder, d.lastPerformedIso, d.lastDelta),
                        teList,
                        tsList,
                    )
                }
            }
            for (h in backup.history) {
                val leList = mutableListOf<LoggedExerciseEntity>()
                val lsList = mutableListOf<LoggedSetEntity>()
                h.exercises.forEachIndexed { ei, ex ->
                    val leId = "le_${UUID.randomUUID().toString().take(8)}"
                    leList.add(LoggedExerciseEntity(leId, h.id, ex.exerciseId, ei))
                    ex.sets.forEachIndexed { si, s ->
                        lsList.add(LoggedSetEntity("ls_${UUID.randomUUID().toString().take(8)}", leId, s.reps.coerceAtLeast(1), s.weightKg, si))
                    }
                }
                db.historyDao().saveFullWorkout(
                    HistoryLogEntity(
                        id = h.id,
                        kind = h.kind,
                        dateIso = h.dateIso,
                        timestampMs = h.timestampMs,
                        title = h.title,
                        routineName = h.routineName,
                        durationSec = h.durationSec,
                        distanceKm = h.distanceKm,
                        inclinePct = h.inclinePct,
                        speedKmh = h.speedKmh,
                        steps = h.steps,
                        caloriesKcal = h.caloriesKcal,
                        notes = h.notes,
                        category = h.category,
                        prsJson = h.prsJson,
                        deltaText = h.deltaText,
                    ),
                    leList,
                    lsList,
                )
            }
            for (b in backup.bodyLogs) {
                db.bodyMeasurementDao().upsert(
                    BodyMeasurementEntity(
                        dateIso = b.dateIso,
                        weightKg = b.weightKg,
                        heightCm = b.heightCm,
                        neckCm = b.neckCm,
                        shouldersCm = b.shouldersCm,
                        chestCm = b.chestCm,
                        waistCm = b.waistCm,
                        hipsCm = b.hipsCm,
                        bicepLCm = b.bicepLCm,
                        bicepRCm = b.bicepRCm,
                        forearmLCm = b.forearmLCm,
                        forearmRCm = b.forearmRCm,
                        wristLCm = b.wristLCm,
                        wristRCm = b.wristRCm,
                        thighLCm = b.thighLCm,
                        thighRCm = b.thighRCm,
                        calfLCm = b.calfLCm,
                        calfRCm = b.calfRCm,
                        ankleLCm = b.ankleLCm,
                        ankleRCm = b.ankleRCm,
                    ),
                )
            }
        }
    }

    fun observeBodyMeasurements(): Flow<List<BodyMeasurementEntity>> = db.bodyMeasurementDao().observeAll().distinctUntilChanged()

    fun observeActiveDraft(): Flow<ActiveDraftEntity?> = db.activeDraftDao().observeDraft()

    suspend fun saveActiveDraft(
        payload: ActiveWorkoutPayload,
        startedAtMs: Long,
        restEndAtMs: Long? = null,
    ) = withContext(Dispatchers.IO) {
        db.activeDraftDao().saveDraft(
            ActiveDraftEntity(
                singletonId = 1,
                dayId = payload.dayId,
                dayName = payload.dayName,
                routineName = payload.routineName,
                startedAtMs = startedAtMs,
                restEndAtMs = restEndAtMs,
                payloadJson = ActiveWorkoutLogic.encodePayload(payload),
            ),
        )
    }

    suspend fun clearActiveDraft() = withContext(Dispatchers.IO) {
        db.activeDraftDao().clearDraft()
    }

    suspend fun startSingleWorkoutDraft(
        title: String = "Single Workout",
        bodyWeightKg: Double? = null,
    ): Pair<ActiveWorkoutPayload, Long> = withContext(Dispatchers.IO) {
        val payload = ActiveWorkoutPayload(
            routineId = "",
            routineName = "Single Workout",
            dayId = "single_${UUID.randomUUID().toString().take(8)}",
            dayName = title.ifBlank { "Single Workout" },
            originalSetCounts = emptyList(),
            exercises = emptyList(),
            originalExerciseIds = emptyList(),
            bodyWeightKg = bodyWeightKg,
        )
        val startedAtMs = System.currentTimeMillis()
        saveActiveDraft(payload, startedAtMs, null)
        payload to startedAtMs
    }

    suspend fun startWorkoutDraft(
        routine: RoutineWithDays,
        day: WorkoutDayWithExercises,
        exercisesById: Map<String, ExerciseEntity>,
        bodyWeightKg: Double? = null,
    ): Pair<ActiveWorkoutPayload, Long> = withContext(Dispatchers.IO) {
        val workoutLogs = db.historyDao().getAllWorkoutLogsOrdered()
        val loggedExercises = db.historyDao().getAllLoggedExercises()
        val loggedSetsByEx = db.historyDao().getAllLoggedSets().groupBy { it.loggedExerciseId }
        val loggedExByLog = loggedExercises.groupBy { it.historyLogId }
        val latestSetsByExercise = mutableMapOf<String, List<LoggedSetEntity>>()
        for (wl in workoutLogs) {
            for (le in (loggedExByLog[wl.id] ?: emptyList()).sortedBy { it.sortOrder }) {
                if (le.exerciseId !in latestSetsByExercise) {
                    latestSetsByExercise[le.exerciseId] = (loggedSetsByEx[le.id] ?: emptyList()).sortedBy { it.sortOrder }
                }
            }
        }
        val bestKgByExercise = mutableMapOf<String, Double>()
        val bestAssistKgByExercise = mutableMapOf<String, Double>()
        for (le in loggedExercises) {
            val sets = loggedSetsByEx[le.id] ?: continue
            val maxW = sets.mapNotNull { it.weightKg }.maxOrNull()
            if (maxW != null && maxW > (bestKgByExercise[le.exerciseId] ?: 0.0)) {
                bestKgByExercise[le.exerciseId] = maxW
            }
            val minAssist = sets.mapNotNull { it.weightKg }.filter { it >= 0.0 }.minOrNull()
            if (minAssist != null) {
                val prevAssist = bestAssistKgByExercise[le.exerciseId]
                if (prevAssist == null || minAssist < prevAssist) {
                    bestAssistKgByExercise[le.exerciseId] = minAssist
                }
            }
        }

        val activeExercises = day.exercises.map { te ->
            val exMeta = exercisesById[te.entity.exerciseId]
            val displayName = exMeta?.name ?: te.entity.exerciseId
            val assisted = ExerciseSemantics.isAssisted(te.entity.exerciseId, displayName)
            val lastSets = latestSetsByExercise[te.entity.exerciseId]
            ActiveExerciseState(
                exerciseId = te.entity.exerciseId,
                displayName = displayName,
                note = te.entity.note,
                prevBestKg = if (assisted) 0.0 else (bestKgByExercise[te.entity.exerciseId] ?: 0.0),
                prevBestAssistKg = if (assisted) bestAssistKgByExercise[te.entity.exerciseId] else null,
                instanceId = UUID.randomUUID().toString(),
                sets = te.sets.mapIndexed { si, s ->
                    val prevSet = lastSets?.getOrNull(si) ?: lastSets?.lastOrNull()
                    ActiveSetState(
                        reps = s.reps,
                        weightKg = s.weightKg,
                        prevReps = prevSet?.reps ?: 0,
                        prevWeightKg = prevSet?.weightKg,
                        done = false,
                    )
                },
            )
        }

        val payload = ActiveWorkoutPayload(
            routineId = routine.routine.id,
            routineName = routine.routine.name,
            dayId = day.day.id,
            dayName = day.day.name,
            originalSetCounts = activeExercises.map { it.sets.size },
            exercises = activeExercises,
            originalExerciseIds = activeExercises.map { it.exerciseId },
            bodyWeightKg = bodyWeightKg,
        )
        val startedAtMs = System.currentTimeMillis()
        saveActiveDraft(payload, startedAtMs, null)
        payload to startedAtMs
    }

    suspend fun completeActiveWorkout(
        payload: ActiveWorkoutPayload,
        startedAtMs: Long,
        updateTemplate: Boolean,
        completedSetsOnly: Boolean = false,
    ): CompletedWorkoutSummary = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val durationSec = ((nowMs - startedAtMs) / 1000L).coerceAtLeast(1L)
        val effectivePayload = if (completedSetsOnly) {
            payload.copy(
                exercises = payload.exercises.mapNotNull { ex ->
                    val doneSets = ex.sets.filter { it.done }
                    if (doneSets.isEmpty()) null else ex.copy(sets = doneSets)
                },
            )
        } else {
            payload.copy(
                exercises = payload.exercises.map { ex ->
                    ex.copy(sets = ex.sets.map { it.copy(done = true) })
                },
            )
        }
        val prs = ActiveWorkoutLogic.detectPrs(effectivePayload)
        val volumeKg = ActiveWorkoutLogic.totalVolumeKg(effectivePayload)
        val totalSetsCount = ActiveWorkoutLogic.totalSets(effectivePayload)
        val logId = "h_${UUID.randomUUID().toString().take(8)}"
        val todayIso = LocalDate.now().toString()

        val logEntity = HistoryLogEntity(
            id = logId,
            kind = "workout",
            dateIso = todayIso,
            timestampMs = nowMs,
            title = payload.dayName,
            routineName = payload.routineName,
            durationSec = durationSec,
            prsJson = json.encodeToString(prs),
            deltaText = if (prs.isNotEmpty()) "${prs.size} PR${if (prs.size == 1) "" else "s"}" else "",
        )
        val loggedEx = mutableListOf<LoggedExerciseEntity>()
        val loggedSets = mutableListOf<LoggedSetEntity>()
        effectivePayload.exercises.forEachIndexed { ei, ex ->
            val leId = "le_${UUID.randomUUID().toString().take(8)}"
            loggedEx.add(
                LoggedExerciseEntity(
                    id = leId,
                    historyLogId = logId,
                    exerciseId = ex.exerciseId,
                    sortOrder = ei,
                ),
            )
            ex.sets.forEachIndexed { si, s ->
                loggedSets.add(
                    LoggedSetEntity(
                        id = "ls_${UUID.randomUUID().toString().take(8)}",
                        loggedExerciseId = leId,
                        reps = s.reps.coerceAtLeast(1),
                        weightKg = s.weightKg,
                        sortOrder = si,
                    ),
                )
            }
        }
        db.historyDao().saveFullWorkout(logEntity, loggedEx, loggedSets)
        if (payload.routineId.isNotBlank()) {
            db.routineDao().updateLastCompletedDay(payload.routineId, payload.dayId)
        }

        if (updateTemplate && payload.routineId.isNotBlank()) {
            val existingSortOrder = db.routineDao().getDayById(payload.dayId)?.sortOrder ?: 0
            val parsedExercises = effectivePayload.exercises.map { ex ->
                ParsedExercise(
                    exerciseId = ex.exerciseId,
                    displayName = ex.displayName,
                    note = ex.note,
                    sets = ex.sets.map { s -> ParsedSet(reps = s.reps.coerceAtLeast(1), weightKg = s.weightKg) },
                    isNewCustom = false,
                )
            }
            saveWorkoutDay(
                routineId = payload.routineId,
                existingDayId = payload.dayId,
                dayName = payload.dayName,
                sortOrder = existingSortOrder,
                exercises = parsedExercises,
            )
        }

        db.activeDraftDao().clearDraft()

        CompletedWorkoutSummary(
            dayName = payload.dayName,
            durationText = ActiveWorkoutLogic.formatElapsed(durationSec),
            totalSets = totalSetsCount,
            volumeKg = volumeKg,
            prs = prs,
        )
    }

    suspend fun logCompletedWorkout(
        dateIso: String,
        timestampMs: Long,
        durationSec: Long,
        title: String,
        routineId: String,
        routineName: String,
        dayId: String?,
        exercises: List<ActiveExerciseState>,
        bodyWeightKg: Double?,
        advanceRotation: Boolean,
        notes: String = "",
    ): CompletedWorkoutSummary = withContext(Dispatchers.IO) {
        val safeDuration = durationSec.coerceAtLeast(60L)
        val normalizedExercises = exercises.map { ex ->
            ex.copy(sets = ex.sets.map { it.copy(done = true) })
        }
        val effectivePayload = ActiveWorkoutPayload(
            routineId = routineId,
            routineName = routineName,
            dayId = dayId ?: "past_${UUID.randomUUID().toString().take(8)}",
            dayName = title,
            originalSetCounts = normalizedExercises.map { it.sets.size },
            exercises = normalizedExercises,
            originalExerciseIds = normalizedExercises.map { it.exerciseId },
            bodyWeightKg = bodyWeightKg,
        )
        val prs = ActiveWorkoutLogic.detectPrs(effectivePayload)
        val volumeKg = ActiveWorkoutLogic.totalVolumeKg(effectivePayload)
        val totalSetsCount = ActiveWorkoutLogic.totalSets(effectivePayload)
        val logId = "h_${UUID.randomUUID().toString().take(8)}"

        val logEntity = HistoryLogEntity(
            id = logId,
            kind = "workout",
            dateIso = dateIso,
            timestampMs = timestampMs,
            title = title,
            routineName = routineName,
            durationSec = safeDuration,
            notes = notes,
            prsJson = json.encodeToString(prs),
            deltaText = if (prs.isNotEmpty()) "${prs.size} PR${if (prs.size == 1) "" else "s"}" else "",
        )
        val loggedEx = mutableListOf<LoggedExerciseEntity>()
        val loggedSets = mutableListOf<LoggedSetEntity>()
        normalizedExercises.forEachIndexed { ei, ex ->
            val leId = "le_${UUID.randomUUID().toString().take(8)}"
            loggedEx.add(
                LoggedExerciseEntity(
                    id = leId,
                    historyLogId = logId,
                    exerciseId = ex.exerciseId,
                    sortOrder = ei,
                ),
            )
            ex.sets.forEachIndexed { si, s ->
                loggedSets.add(
                    LoggedSetEntity(
                        id = "ls_${UUID.randomUUID().toString().take(8)}",
                        loggedExerciseId = leId,
                        reps = s.reps.coerceAtLeast(1),
                        weightKg = s.weightKg,
                        sortOrder = si,
                    ),
                )
            }
        }
        db.historyDao().saveFullWorkout(logEntity, loggedEx, loggedSets)
        if (advanceRotation && routineId.isNotBlank() && !dayId.isNullOrBlank()) {
            db.routineDao().updateLastCompletedDay(routineId, dayId)
        }

        CompletedWorkoutSummary(
            dayName = title,
            durationText = ActiveWorkoutLogic.formatElapsed(safeDuration),
            totalSets = totalSetsCount,
            volumeKg = volumeKg,
            prs = prs,
        )
    }

    fun observeRecentExerciseIds(limit: Int = 8): Flow<List<String>> =
        combine(
            db.historyDao().observeAll(),
            db.historyDao().observeAllLoggedExercises(),
            db.routineDao().observeAllTemplateExercises(),
        ) { logs, logged, template ->
            val logOrder = logs.mapIndexed { idx, l -> l.id to idx }.toMap()
            val fromHistory = logged
                .sortedBy { logOrder[it.historyLogId] ?: Int.MAX_VALUE }
                .map { it.exerciseId }
            val fallback = template.map { it.exerciseId }
            (fromHistory + fallback).distinct().take(limit)
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    fun observeRoutinesWithDays(): Flow<List<RoutineWithDays>> =
        combine(
            db.routineDao().observeRoutines(),
            db.routineDao().observeAllDays(),
            db.routineDao().observeAllTemplateExercises(),
            db.routineDao().observeAllTemplateSets(),
        ) { routines, days, exercises, sets ->
            val setsByEx = sets.groupBy { it.templateExerciseId }
            val exByDay = exercises.groupBy { it.workoutDayId }
            val daysByRoutine = days.groupBy { it.routineId }

            routines.map { routine ->
                val dayModels = (daysByRoutine[routine.id] ?: emptyList())
                    .sortedBy { it.sortOrder }
                    .map { d ->
                        val exModels = (exByDay[d.id] ?: emptyList())
                            .sortedBy { it.sortOrder }
                            .map { ex ->
                                TemplateExerciseWithSets(
                                    entity = ex,
                                    sets = (setsByEx[ex.id] ?: emptyList()).sortedBy { it.sortOrder },
                                )
                            }
                        WorkoutDayWithExercises(day = d, exercises = exModels)
                    }
                RoutineWithDays(routine = routine, days = dayModels)
            }
        }.flowOn(Dispatchers.Default).distinctUntilChanged()

    suspend fun createRoutine(
        name: String,
        firstDayName: String?,
        makeDefault: Boolean,
    ): String = withContext(Dispatchers.IO) {
        val id = "r_${UUID.randomUUID().toString().take(8)}"
        db.routineDao().upsertRoutine(
            RoutineEntity(id = id, name = name.trim(), isDefault = false),
        )
        if (makeDefault) db.routineDao().setDefaultRoutine(id)
        if (!firstDayName.isNullOrBlank()) {
            db.routineDao().upsertDay(
                WorkoutDayEntity(
                    id = "d_${UUID.randomUUID().toString().take(8)}",
                    routineId = id,
                    name = firstDayName.trim(),
                    sortOrder = 0,
                ),
            )
        }
        id
    }

    suspend fun renameRoutine(routineId: String, name: String) = withContext(Dispatchers.IO) {
        db.routineDao().renameRoutine(routineId, name.trim())
    }

    suspend fun setDefaultRoutine(routineId: String) = withContext(Dispatchers.IO) {
        db.routineDao().setDefaultRoutine(routineId)
    }

    suspend fun clearDefaultRoutine(routineId: String) = withContext(Dispatchers.IO) {
        db.routineDao().clearDefaultRoutine(routineId)
    }

    suspend fun deleteRoutine(routineId: String) = withContext(Dispatchers.IO) {
        db.routineDao().deleteRoutine(routineId)
    }

    suspend fun deleteWorkoutDay(dayId: String) = withContext(Dispatchers.IO) {
        db.routineDao().deleteDay(dayId)
    }

    suspend fun saveWorkoutDay(
        routineId: String,
        existingDayId: String?,
        dayName: String,
        sortOrder: Int,
        exercises: List<ParsedExercise>,
    ): String = withContext(Dispatchers.IO) {
        // Ensure any custom imported exercises exist in the local catalog table.
        exercises.filter { it.isNewCustom }.forEach { ex ->
            db.exerciseDao().upsert(
                ExerciseEntity(
                    id = ex.exerciseId,
                    artKey = null,
                    name = ex.displayName,
                    equipment = "Custom",
                    muscleGroup = "Core",
                    defaultWeightKg = ex.sets.firstOrNull()?.weightKg,
                    primaryMusclesJson = "[]",
                    secondaryMusclesJson = "[]",
                    cuesJson = "[\"Custom exercise added from workout builder.\"]",
                    isCustom = true,
                ),
            )
        }

        val dayId = existingDayId ?: "d_${UUID.randomUUID().toString().take(8)}"
        val dayEntity = WorkoutDayEntity(
            id = dayId,
            routineId = routineId,
            name = dayName.trim(),
            sortOrder = sortOrder,
        )
        val exEntities = mutableListOf<TemplateExerciseEntity>()
        val setEntities = mutableListOf<TemplateSetEntity>()
        exercises.forEachIndexed { ei, ex ->
            val teId = "te_${UUID.randomUUID().toString().take(8)}"
            exEntities.add(
                TemplateExerciseEntity(
                    id = teId,
                    workoutDayId = dayId,
                    exerciseId = ex.exerciseId,
                    note = ex.note,
                    sortOrder = ei,
                ),
            )
            ex.sets.forEachIndexed { si, s ->
                setEntities.add(
                    TemplateSetEntity(
                        id = "ts_${UUID.randomUUID().toString().take(8)}",
                        templateExerciseId = teId,
                        reps = s.reps.coerceAtLeast(1),
                        weightKg = s.weightKg,
                        sortOrder = si,
                    ),
                )
            }
        }
        db.routineDao().replaceDayContent(dayEntity, exEntities, setEntities)
        dayId
    }

    suspend fun importParsedRoutine(
        parsed: ParsedRoutine,
        makeDefault: Boolean,
    ): String = withContext(Dispatchers.IO) {
        val routineId = createRoutine(
            name = parsed.name,
            firstDayName = null,
            makeDefault = makeDefault,
        )
        parsed.days.forEachIndexed { idx, day ->
            saveWorkoutDay(
                routineId = routineId,
                existingDayId = null,
                dayName = day.name,
                sortOrder = idx,
                exercises = day.exercises,
            )
        }
        routineId
    }

    suspend fun importParsedWorkoutIntoRoutine(
        routineId: String,
        parsed: ParsedWorkoutDay,
        sortOrder: Int,
    ): String = saveWorkoutDay(
        routineId = routineId,
        existingDayId = null,
        dayName = parsed.name,
        sortOrder = sortOrder,
        exercises = parsed.exercises,
    )

    suspend fun saveOnboardingMeasurements(
        weightKg: Double?,
        heightCm: Double?,
    ) = withContext(Dispatchers.IO) {
        if (weightKg == null && heightCm == null) return@withContext
        val todayIso = LocalDate.now().toString()
        db.bodyMeasurementDao().upsert(
            BodyMeasurementEntity(
                dateIso = todayIso,
                weightKg = weightKg,
                heightCm = heightCm,
            ),
        )
    }
}
