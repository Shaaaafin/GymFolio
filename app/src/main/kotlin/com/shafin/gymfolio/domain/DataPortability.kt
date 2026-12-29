package com.shafin.gymfolio.domain

import com.shafin.gymfolio.data.HistoryEntryWithExercises
import com.shafin.gymfolio.data.RoutineWithDays
import com.shafin.gymfolio.data.db.BodyMeasurementEntity
import com.shafin.gymfolio.data.db.ExerciseEntity
import com.shafin.gymfolio.data.prefs.AppPreferences
import com.shafin.gymfolio.data.prefs.BodyFigure
import com.shafin.gymfolio.data.prefs.HeightUnit
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import kotlin.math.roundToInt

@Serializable
data class BackupSet(val reps: Int, val weightKg: Double? = null)

@Serializable
data class BackupExerciseRef(val exerciseId: String, val note: String = "", val sets: List<BackupSet>)

@Serializable
data class BackupWorkoutDay(
    val id: String,
    val name: String,
    val sortOrder: Int,
    val lastPerformedIso: String? = null,
    val lastDelta: String = "",
    val exercises: List<BackupExerciseRef>,
)

@Serializable
data class BackupRoutine(
    val id: String,
    val name: String,
    val isDefault: Boolean = false,
    val lastCompletedDayId: String? = null,
    val createdAtMs: Long = 0L,
    val sortOrder: Int = 0,
    val days: List<BackupWorkoutDay>,
)

@Serializable
data class BackupHistoryLog(
    val id: String,
    val kind: String,
    val dateIso: String,
    val timestampMs: Long = 0L,
    val title: String,
    val routineName: String = "",
    val durationSec: Long = 0L,
    val distanceKm: Double? = null,
    val inclinePct: Double? = null,
    val speedKmh: Double? = null,
    val steps: Int? = null,
    val caloriesKcal: Int? = null,
    val notes: String = "",
    val category: String = "",
    val prsJson: String = "[]",
    val deltaText: String = "",
    val exercises: List<BackupExerciseRef> = emptyList(),
)

@Serializable
data class BackupBodyMeasurement(
    val dateIso: String,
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

@Serializable
data class GymFolioBackupV1(
    val app: String = "GymFolio",
    val schemaVersion: Int = 1,
    val exportedDateIso: String = "",
    val routines: List<BackupRoutine> = emptyList(),
    val history: List<BackupHistoryLog> = emptyList(),
    val bodyLogs: List<BackupBodyMeasurement> = emptyList(),
)

/**
 * Pure domain builders & validators for AI Markdown overview export
 * and versioned offline JSON backup/restore.
 */
object DataPortability {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun encodeBackup(backup: GymFolioBackupV1): String = json.encodeToString(backup)

    fun decodeAndValidateBackup(raw: String): Result<GymFolioBackupV1> = runCatching {
        val parsed = json.decodeFromString<GymFolioBackupV1>(raw)
        require(parsed.app == "GymFolio") { "Not a GymFolio backup file" }
        require(parsed.schemaVersion >= 1) { "Unsupported backup schema version" }
        parsed
    }

    fun buildAiOverviewMarkdown(
        prefs: AppPreferences,
        routines: List<RoutineWithDays>,
        history: List<HistoryEntryWithExercises>,
        bodyLogs: List<BodyMeasurementEntity>,
        exercisesById: Map<String, ExerciseEntity>,
    ): String {
        val out = StringBuilder()
        val today = LocalDate.now().toString()
        out.appendLine("# GymFolio Training Overview")
        out.appendLine("Exported: **$today** · Units: **kg / ${if (prefs.heightUnit == HeightUnit.FT) "ft-in (cm)" else "cm"}**")
        if (prefs.userName.isNotBlank() || prefs.userAge != null) {
            out.appendLine("Profile: ${prefs.userName.ifBlank { "Unnamed" }}${prefs.userAge?.let { " · Age $it" } ?: ""}")
        }
        out.appendLine()

        // 1. Body Measurements & Estimated Composition
        out.appendLine("## 1. Body Measurements & Estimated Composition")
        val latest = bodyLogs.lastOrNull()
        if (latest == null) {
            out.appendLine("_No body measurements logged yet._")
        } else {
            val comp = BodyMetricsCalculator.calculate(
                weightKg = latest.weightKg,
                heightCm = latest.heightCm,
                neckCm = latest.neckCm,
                waistCm = latest.waistCm,
                hipsCm = latest.hipsCm,
                isFemale = prefs.bodyFigure == BodyFigure.FEMALE,
            )
            val heightText = HeightFormatter.formatHeight(latest.heightCm, prefs.heightUnit) +
                if (prefs.heightUnit == HeightUnit.FT && latest.heightCm != null) " (${fmt(latest.heightCm)} cm)" else ""
            out.appendLine("Latest entry: **${latest.dateIso}**")
            out.appendLine("- **Weight**: ${latest.weightKg?.let { "${fmt(it)} kg" } ?: "—"} · **Height**: $heightText")
            out.appendLine(
                "- **BMI**: ${comp.bmi?.let { "${fmt(it)} (${comp.bmiCategory})" } ?: "—"} · " +
                    "**Est. Body Fat (US Navy)**: ${comp.estimatedBodyFatPct?.let { "~${fmt(it)}%" } ?: "—"} · " +
                    "**Lean Mass**: ${comp.leanMassKg?.let { "${fmt(it)} kg" } ?: "—"} · " +
                    "**Fat Mass**: ${comp.fatMassKg?.let { "${fmt(it)} kg" } ?: "—"} · " +
                    "**FFMI**: ${comp.ffmi?.let(::fmt) ?: "—"} · " +
                    "**WHtR**: ${comp.waistToHeightRatio?.let { "$it (${comp.whtrCategory})" } ?: "—"}",
            )
        }
        out.appendLine()

        // 2. Saved Plans & Ordered Workouts
        out.appendLine("## 2. Saved Plans & Ordered Workouts")
        if (routines.isEmpty()) {
            out.appendLine("_No saved plans._")
        } else {
            for (r in routines) {
                out.appendLine("### ${r.routine.name}${if (r.routine.isDefault) " (Default)" else ""}")
                r.days.forEachIndexed { idx, d ->
                    out.appendLine("- **#${idx + 1} ${d.day.name}**")
                    for (ex in d.exercises) {
                        val name = exercisesById[ex.entity.exerciseId]?.name ?: ex.entity.exerciseId
                        val setsStr = ex.sets.joinToString(", ") { s ->
                            s.weightKg?.let { "${s.reps} x ${fmt(it)}kg" } ?: "${s.reps} x BW"
                        }
                        out.appendLine("  - $name | $setsStr")
                    }
                }
                out.appendLine()
            }
        }

        // 3. Serial Workout & Activity History
        out.appendLine("## 3. Workout & Activity History (Serial)")
        out.appendLine("Total entries: **${history.size}**")
        if (history.isEmpty()) {
            out.appendLine("_No sessions logged yet._")
        } else {
            for (h in history) {
                val dur = ActiveWorkoutLogic.formatElapsed(h.log.durationSec)
                if (h.log.kind == "activity") {
                    val dist = h.log.distanceKm?.let { " · ${fmt(it)} km" } ?: ""
                    val spd = h.log.speedKmh?.let { " · ${fmt(it)} km/h" } ?: ""
                    val inc = h.log.inclinePct?.takeIf { it > 0.0 }?.let { " · ${fmt(it)}% incline" } ?: ""
                    val stp = h.log.steps?.takeIf { it > 0 }?.let { " · $it steps" } ?: ""
                    val cal = h.log.caloriesKcal?.takeIf { it > 0 }?.let { " · ~$it kcal" } ?: ""
                    val note = if (h.log.notes.isNotBlank()) " · ${h.log.notes}" else ""
                    out.appendLine("- **${h.log.dateIso}** — **${h.log.title}** (${h.log.category.ifBlank { "Activity" }}) · $dur$dist$spd$inc$stp$cal$note")
                } else {
                    out.appendLine("- **${h.log.dateIso}** — **${h.log.title}** (${h.log.routineName}) · $dur")
                    for (ex in h.exercises) {
                        val name = exercisesById[ex.entity.exerciseId]?.name ?: ex.entity.exerciseId
                        val setsStr = ex.sets.joinToString(", ") { s ->
                            s.weightKg?.let { "${s.reps} x ${fmt(it)}kg" } ?: "${s.reps} x BW"
                        }
                        out.appendLine("  - $name: $setsStr")
                    }
                }
            }
        }
        out.appendLine()

        // 4. 30-Day Muscle Volume Balance
        val cutoff30 = LocalDate.now().minusDays(29).toString()
        val muscleInputs = history
            .filter { it.log.kind != "activity" && it.log.dateIso >= cutoff30 }
            .flatMap { h ->
                h.exercises.map { ex ->
                    val meta = exercisesById[ex.entity.exerciseId]
                    val pri = meta?.let { runCatching { json.decodeFromString<List<String>>(it.primaryMusclesJson) }.getOrDefault(emptyList()) }.orEmpty()
                    val sec = meta?.let { runCatching { json.decodeFromString<List<String>>(it.secondaryMusclesJson) }.getOrDefault(emptyList()) }.orEmpty()
                    MuscleMapExerciseInput(meta?.name ?: ex.entity.exerciseId, ex.sets.size, pri, sec)
                }
            }
        val m30 = MuscleMapMapping.computeBreakdown(muscleInputs).values
            .filter { it.effectiveSets > 0.0 }
            .sortedByDescending { it.effectiveSets }
        out.appendLine("## 4. 30-Day Muscle Volume Balance (Primary 1.0, Secondary 0.5)")
        if (m30.isEmpty()) {
            out.appendLine("_No sets logged in the last 30 days._")
        } else {
            for (m in m30) {
                out.appendLine("- **${m.displayName}**: ${fmt(m.effectiveSets)} effective sets (${m.primarySets} primary, ${m.secondarySets} secondary)")
            }
        }
        return out.toString()
    }

    private fun fmt(v: Double): String {
        val r = (v * 10.0).roundToInt() / 10.0
        return if (r % 1.0 == 0.0) r.toInt().toString() else r.toString()
    }
}
