package com.shafin.gymfolio.domain

data class MuscleSetInput(
    val setCount: Int,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
)

data class MuscleHeatResult(
    val effectiveSets: Map<String, Double>,
    val maxEffective: Double,
    val levels: Map<String, Int>, // 0..4
)

/** Weighted effective sets: Primary = 1.0, Secondary = 0.5. */
object MuscleVolumeCalculator {

    fun compute(entries: List<MuscleSetInput>): MuscleHeatResult {
        val totals = linkedMapOf<String, Double>()
        for (entry in entries) {
            if (entry.setCount <= 0) continue
            for (m in entry.primaryMuscles) {
                totals[m] = (totals[m] ?: 0.0) + entry.setCount * 1.0
            }
            for (m in entry.secondaryMuscles) {
                totals[m] = (totals[m] ?: 0.0) + entry.setCount * 0.5
            }
        }
        val maxEff = totals.values.maxOrNull() ?: 0.0
        val levels = totals.mapValues { (_, eff) ->
            if (maxEff <= 0.0 || eff <= 0.0) 0
            else {
                val ratio = eff / maxEff
                when {
                    ratio <= 0.25 -> 1
                    ratio <= 0.50 -> 2
                    ratio <= 0.78 -> 3
                    else -> 4
                }
            }
        }
        return MuscleHeatResult(totals, maxEff, levels)
    }
}
