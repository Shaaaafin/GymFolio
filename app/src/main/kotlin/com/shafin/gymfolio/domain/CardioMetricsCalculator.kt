package com.shafin.gymfolio.domain

import kotlin.math.floor
import kotlin.math.roundToInt

data class CardioEstimate(
    val caloriesKcal: Int,
    val estimatedSteps: Int?,
    val paceText: String,
    val formulaLabel: String,
)

/**
 * Pure cardio / treadmill estimator using official ACSM metabolic equations
 * for walking/running with incline grade, plus Compendium MET fallbacks.
 */
object CardioMetricsCalculator {

    private const val MIN_BODY_WEIGHT_KG = 30.0
    private const val MAX_INCLINE_PCT = 30.0

    fun isTreadmillStyle(name: String): Boolean {
        val lower = name.trim().lowercase()
        return lower.contains("treadmill") ||
            lower.contains("walk") ||
            lower.contains("run") ||
            lower.contains("jog")
    }

    fun distanceFromSpeed(speedKmh: Double, durationMin: Double): Double {
        if (speedKmh <= 0.0 || durationMin <= 0.0) return 0.0
        return round2((speedKmh * durationMin) / 60.0)
    }

    fun speedFromDistance(distanceKm: Double, durationMin: Double): Double {
        if (distanceKm <= 0.0 || durationMin <= 0.0) return 0.0
        return round1((distanceKm / durationMin) * 60.0)
    }

    fun calculate(
        activityName: String,
        durationMin: Double,
        speedKmh: Double?,
        distanceKm: Double?,
        inclinePct: Double?,
        steps: Int?,
        bodyWeightKg: Double,
    ): CardioEstimate {
        val weight = bodyWeightKg.coerceAtLeast(MIN_BODY_WEIGHT_KG)
        val dur = durationMin.coerceAtLeast(0.0)
        val derivedSpeed = speedKmh?.takeIf { it > 0.0 }
            ?: if (distanceKm != null && distanceKm > 0.0 && dur > 0.0) {
                speedFromDistance(distanceKm, dur)
            } else {
                null
            }
        val derivedDist = distanceKm?.takeIf { it > 0.0 }
            ?: if (derivedSpeed != null && dur > 0.0) {
                distanceFromSpeed(derivedSpeed, dur)
            } else {
                null
            }
        val grade = (inclinePct ?: 0.0).coerceIn(0.0, MAX_INCLINE_PCT) / 100.0
        val treadmill = isTreadmillStyle(activityName)

        val caloriesKcal: Int
        val formulaLabel: String
        val estSteps: Int?

        if (treadmill && dur > 0.0 && derivedSpeed != null && derivedSpeed > 0.0) {
            val vMetersPerMin = (derivedSpeed * 1000.0) / 60.0
            val isRun = derivedSpeed >= 8.0
            val vo2 = if (isRun) {
                3.5 + 0.2 * vMetersPerMin + 0.9 * vMetersPerMin * grade
            } else {
                3.5 + 0.1 * vMetersPerMin + 1.8 * vMetersPerMin * grade
            }
            caloriesKcal = (((vo2 * weight) / 200.0) * dur).roundToInt().coerceAtLeast(0)
            formulaLabel = if (isRun) {
                "ACSM Run · VO2 ${round1(vo2)}"
            } else {
                "ACSM Walk · VO2 ${round1(vo2)}"
            }
            val stepsPerKm = when {
                isRun -> 1050.0
                derivedSpeed >= 5.5 -> 1240.0
                else -> 1320.0
            }
            estSteps = derivedDist?.let { (it * stepsPerKm).roundToInt() }
        } else if (dur > 0.0) {
            val met = metFor(activityName)
            caloriesKcal = (((met * 3.5 * weight) / 200.0) * dur).roundToInt().coerceAtLeast(0)
            formulaLabel = "MET ${round1(met)} · ${formatKgCompact(weight)} kg"
            estSteps = if (activityName.contains("stair", ignoreCase = true)) {
                (dur * 112.0).roundToInt()
            } else {
                null
            }
        } else if (steps != null && steps > 0) {
            caloriesKcal = (steps * 0.04 * (weight / 70.0)).roundToInt().coerceAtLeast(0)
            formulaLabel = "Steps est. · ${formatKgCompact(weight)} kg"
            estSteps = steps
        } else {
            caloriesKcal = 0
            formulaLabel = "Enter duration"
            estSteps = null
        }

        val paceText = if (derivedDist != null && derivedDist > 0.0 && dur > 0.0) {
            val paceMin = dur / derivedDist
            val pm = floor(paceMin).toInt()
            val ps = ((paceMin - pm) * 60.0).roundToInt()
            if (ps == 60) "${pm + 1}:00 /km" else "$pm:${"%02d".format(ps)} /km"
        } else {
            "—"
        }

        return CardioEstimate(
            caloriesKcal = caloriesKcal,
            estimatedSteps = estSteps,
            paceText = paceText,
            formulaLabel = formulaLabel,
        )
    }

    private fun metFor(name: String): Double {
        val lower = name.trim().lowercase()
        return when {
            lower.contains("cycl") || lower.contains("bike") -> 7.5
            lower.contains("stair") -> 9.0
            lower.contains("sport") || lower.contains("foot") || lower.contains("basket") -> 7.0
            lower.contains("stretch") || lower.contains("yoga") || lower.contains("mobil") -> 2.3
            else -> 5.0
        }
    }

    private fun formatKgCompact(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else round1(v).toString()

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0
}
