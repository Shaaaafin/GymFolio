package com.shafin.gymfolio.domain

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

    fun buildSeries(history: List<HistoryWorkoutSnapshot>): Map<String, List<ProgressPoint>> {
        val byExercise = linkedMapOf<String, MutableList<ProgressPoint>>()
        val sorted = history
            .filter { it.kind != "activity" }
            .sortedBy { it.dateIso }

        for (workout in sorted) {
            for (ex in workout.exercises) {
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
