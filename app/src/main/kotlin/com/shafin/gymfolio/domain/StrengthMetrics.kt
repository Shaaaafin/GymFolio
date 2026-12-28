package com.shafin.gymfolio.domain

import kotlin.math.roundToInt

/** Pure strength metrics and weekday-free rotation queue helper. */
object StrengthMetrics {

    /** Epley estimated 1RM (kg). Returns weight directly when reps <= 1. */
    fun estimateOneRepMaxKg(weightKg: Double?, reps: Int): Double {
        val w = weightKg ?: return 0.0
        if (w <= 0.0) return 0.0
        if (reps <= 1) return round1(w)
        return round1(w * (1.0 + reps / 30.0))
    }

    /** Returns the next index in a circular workout rotation. */
    fun nextRotationIndex(dayIds: List<String>, lastCompletedDayId: String?): Int {
        if (dayIds.isEmpty()) return 0
        val lastIdx = dayIds.indexOf(lastCompletedDayId)
        return if (lastIdx >= 0) (lastIdx + 1) % dayIds.size else 0
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
