package com.shafin.gymfolio.domain

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

@Immutable
@Serializable
data class ActiveSetState(
    val reps: Int,
    val weightKg: Double?,
    val prevReps: Int = 0,
    val prevWeightKg: Double? = null,
    val done: Boolean = false,
)

@Immutable
@Serializable
data class ActiveExerciseState(
    val exerciseId: String,
    val displayName: String,
    val note: String = "",
    val prevBestKg: Double = 0.0,
    val sets: List<ActiveSetState>,
    val prevBestAssistKg: Double? = null,
)

@Immutable
@Serializable
data class ActiveWorkoutPayload(
    val routineId: String,
    val routineName: String,
    val dayId: String,
    val dayName: String,
    val originalSetCounts: List<Int>,
    val exercises: List<ActiveExerciseState>,
    val originalExerciseIds: List<String> = emptyList(),
    val bodyWeightKg: Double? = null,
)

@Immutable
data class CompletedWorkoutSummary(
    val dayName: String,
    val durationText: String,
    val totalSets: Int,
    val volumeKg: Double,
    val prs: List<String>,
)

/**
 * Pure domain helpers for active workout state, draft serialization,
 * elapsed stopwatch formatting, template drift detection, and PR detection.
 */
object ActiveWorkoutLogic {

    private val json = Json { ignoreUnknownKeys = true }

    fun encodePayload(payload: ActiveWorkoutPayload): String =
        json.encodeToString(payload)

    fun decodePayload(raw: String): ActiveWorkoutPayload? =
        runCatching { json.decodeFromString<ActiveWorkoutPayload>(raw) }.getOrNull()

    fun formatElapsed(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val h = safe / 3600L
        val m = (safe % 3600L) / 60L
        val s = safe % 60L
        return if (h > 0L) {
            "%d:%02d:%02d".format(h, m, s)
        } else {
            "%02d:%02d".format(m, s)
        }
    }

    fun hasStructureChanged(payload: ActiveWorkoutPayload): Boolean {
        if (payload.exercises.size != payload.originalSetCounts.size) return true
        if (payload.originalExerciseIds.isNotEmpty() &&
            payload.exercises.map { it.exerciseId } != payload.originalExerciseIds
        ) return true
        return payload.exercises.indices.any { i ->
            payload.exercises[i].sets.size != payload.originalSetCounts[i]
        }
    }

    fun detectPrs(payload: ActiveWorkoutPayload): List<String> {
        val prs = mutableListOf<String>()
        for (ex in payload.exercises) {
            if (ExerciseSemantics.isAssisted(ex.exerciseId, ex.displayName)) {
                val prevBest = ex.prevBestAssistKg ?: continue
                val lowestToday = ex.sets
                    .filter { it.done && it.weightKg != null && it.weightKg >= 0.0 }
                    .minOfOrNull { it.weightKg!! }
                    ?: continue
                if (lowestToday < prevBest) {
                    if (lowestToday == 0.0) {
                        prs.add("${ex.displayName}: 0 kg assist (BW)")
                    } else {
                        val formatted = if (lowestToday % 1.0 == 0.0) lowestToday.toInt().toString() else round1(lowestToday).toString()
                        prs.add("${ex.displayName}: $formatted kg assist")
                    }
                }
            } else {
                if (ex.prevBestKg <= 0.0) continue
                val bestToday = ex.sets
                    .filter { it.done && it.weightKg != null && it.weightKg > 0.0 }
                    .maxOfOrNull { it.weightKg!! }
                    ?: continue
                if (bestToday > ex.prevBestKg) {
                    val formatted = if (bestToday % 1.0 == 0.0) bestToday.toInt().toString() else round1(bestToday).toString()
                    prs.add("${ex.displayName}: $formatted kg")
                }
            }
        }
        return prs
    }

    fun totalVolumeKg(payload: ActiveWorkoutPayload, onlyCompleted: Boolean = false): Double {
        val raw = payload.exercises.sumOf { ex ->
            ex.sets
                .filter { !onlyCompleted || it.done }
                .sumOf { s ->
                    ExerciseSemantics.effectiveLoadKg(
                        ex.exerciseId,
                        ex.displayName,
                        s.weightKg,
                        payload.bodyWeightKg,
                    ) * s.reps
                }
        }
        return round1(raw)
    }

    fun totalSets(payload: ActiveWorkoutPayload): Int =
        payload.exercises.sumOf { it.sets.size }

    fun completedSets(payload: ActiveWorkoutPayload): Int =
        payload.exercises.sumOf { ex -> ex.sets.count { it.done } }

    fun isExerciseCompleted(ex: ActiveExerciseState): Boolean =
        ex.sets.isNotEmpty() && ex.sets.all { it.done }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
