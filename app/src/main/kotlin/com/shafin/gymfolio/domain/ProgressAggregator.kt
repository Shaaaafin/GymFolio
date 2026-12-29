package com.shafin.gymfolio.domain

import androidx.compose.runtime.Immutable

@Immutable
data class ProgressPoint(
    val dateIso: String,
    val maxWeightKg: Double,
    val est1RmKg: Double,
    val bestReps: Int,
)

data class LoggedSetSnapshot(
    val reps: Int,
    val weightKg: Double?,
)

data class LoggedExerciseSnapshot(
    val exerciseId: String,
    val sets: List<LoggedSetSnapshot>,
)

data class HistoryWorkoutSnapshot(
    val dateIso: String,
    val title: String,
    val kind: String,
    val exercises: List<LoggedExerciseSnapshot>,
)

/**
 * Pure aggregator producing per-exercise chronological time series
 * for Max Weight (kg) and Epley Estimated 1RM (kg).
 */
object ProgressAggregator {

    fun buildSeries(
        history: List<HistoryWorkoutSnapshot>,
        exerciseNames: Map<String, String> = emptyMap(),
        bodyWeightKg: Double? = null,
    ): Map<String, List<ProgressPoint>> {
        val byExercise = linkedMapOf<String, MutableList<ProgressPoint>>()
        val sorted = history
            .filter { it.kind != "activity" }
            .sortedBy { it.dateIso }

        for (workout in sorted) {
            for (ex in workout.exercises) {
                val assisted = ExerciseSemantics.isAssisted(ex.exerciseId, exerciseNames[ex.exerciseId].orEmpty())
                if (assisted) {
                    val assistedSets = ex.sets.filter { it.weightKg != null && it.weightKg >= 0.0 }
                    if (assistedSets.isEmpty()) continue
                    val topSet = assistedSets.minBy { it.weightKg!! }
                    val plottedLoad = if (bodyWeightKg != null && bodyWeightKg > 0.0) {
                        (bodyWeightKg - topSet.weightKg!!).coerceAtLeast(0.0)
                    } else {
                        topSet.weightKg!!
                    }
                    val best1Rm = assistedSets.maxOf { s ->
                        val load = if (bodyWeightKg != null && bodyWeightKg > 0.0) {
                            (bodyWeightKg - s.weightKg!!).coerceAtLeast(0.0)
                        } else {
                            s.weightKg!!
                        }
                        StrengthMetrics.estimateOneRepMaxKg(load, s.reps)
                    }
                    byExercise.getOrPut(ex.exerciseId) { mutableListOf() }.add(
                        ProgressPoint(
                            dateIso = workout.dateIso,
                            maxWeightKg = plottedLoad,
                            est1RmKg = best1Rm,
                            bestReps = topSet.reps,
                        ),
                    )
                } else {
                    val weightedSets = ex.sets.filter { it.weightKg != null && it.weightKg > 0.0 }
                    if (weightedSets.isEmpty()) continue
                    val topSet = weightedSets.maxBy { it.weightKg!! }
                    val best1Rm = weightedSets.maxOf { StrengthMetrics.estimateOneRepMaxKg(it.weightKg, it.reps) }
                    byExercise.getOrPut(ex.exerciseId) { mutableListOf() }.add(
                        ProgressPoint(
                            dateIso = workout.dateIso,
                            maxWeightKg = topSet.weightKg!!,
                            est1RmKg = best1Rm,
                            bestReps = topSet.reps,
                        ),
                    )
                }
            }
        }
        return byExercise
    }

    fun filterByDateRange(
        history: List<HistoryWorkoutSnapshot>,
        minDateIso: String?,
    ): List<HistoryWorkoutSnapshot> {
        val workouts = history.filter { it.kind != "activity" }
        return if (minDateIso == null) workouts else workouts.filter { it.dateIso >= minDateIso }
    }
}
