package com.shafin.gymfolio.domain

import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

data class BodyMetricsResult(
    val bmi: Double?,
    val bmiCategory: String,
    val estimatedBodyFatPct: Double?,
    val leanMassKg: Double?,
    val fatMassKg: Double?,
    val ffmi: Double?,
    val waistToHeightRatio: Double?,
    val whtrCategory: String,
)

/**
 * Pure metric (kg / cm) body composition calculator using WHO BMI,
 * US Navy circumference body fat estimation, Lean/Fat mass, FFMI, and WHtR.
 */
object BodyMetricsCalculator {

    fun calculate(
        weightKg: Double?,
        heightCm: Double?,
        neckCm: Double?,
        waistCm: Double?,
        hipsCm: Double? = null,
        isFemale: Boolean = false,
    ): BodyMetricsResult {
        val w = weightKg ?: 0.0
        val h = heightCm ?: 0.0
        val neck = neckCm ?: 0.0
        val waist = waistCm ?: 0.0
        val hips = hipsCm ?: 0.0
        val hm = h / 100.0

        val bmi = if (w > 0.0 && hm > 0.0) round1(w / hm.pow(2)) else null
        val bmiCat = when {
            bmi == null -> ""
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }

        val rawBf = if (h > 0.0) {
            if (isFemale && (waist + hips - neck) > 0.0) {
                495.0 / (1.29579 - 0.35004 * log10(waist + hips - neck) + 0.22100 * log10(h)) - 450.0
            } else if (!isFemale && (waist - neck) > 0.0) {
                495.0 / (1.0324 - 0.19077 * log10(waist - neck) + 0.15456 * log10(h)) - 450.0
            } else null
        } else null

        val bfPct = rawBf?.takeIf { it.isFinite() }?.coerceIn(3.0, 55.0)?.let(::round1)
        val leanKg = if (w > 0.0 && bfPct != null) round1(w * (1.0 - bfPct / 100.0)) else null
        val fatKg = if (w > 0.0 && leanKg != null) round1(w - leanKg) else null
        val ffmi = if (leanKg != null && hm > 0.0) round1(leanKg / hm.pow(2)) else null
        val whtr = if (waist > 0.0 && h > 0.0) ((waist / h) * 100.0).roundToInt() / 100.0 else null
        val whtrCat = when {
            whtr == null -> ""
            whtr < 0.50 -> "Healthy"
            whtr < 0.60 -> "Elevated"
            else -> "High"
        }

        return BodyMetricsResult(
            bmi = bmi,
            bmiCategory = bmiCat,
            estimatedBodyFatPct = bfPct,
            leanMassKg = leanKg,
            fatMassKg = fatKg,
            ffmi = ffmi,
            waistToHeightRatio = whtr,
            whtrCategory = whtrCat,
        )
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
