package com.shafin.gymfolio.domain

import androidx.compose.runtime.Immutable

@Immutable
data class MuscleContributor(
    val exerciseName: String,
    val role: String, // "Primary" | "Secondary"
    val sets: Int,
    val effectivePoints: Double,
)

@Immutable
data class MuscleSlugBreakdown(
    val slug: String,
    val displayName: String,
    val effectiveSets: Double,
    val primarySets: Int,
    val secondarySets: Int,
    val level: Int, // 0..4
    val contributors: List<MuscleContributor>,
)

data class MuscleMapExerciseInput(
    val exerciseName: String,
    val setCount: Int,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
)

/**
 * Maps catalog muscle tags onto MIT MuscleMap geometry slugs
 * and computes weighted effective sets (Primary = 1.0, Secondary = 0.5).
 */
object MuscleMapMapping {

    val SILHOUETTE_ONLY_SLUGS = setOf("head", "hair", "hands", "feet", "knees", "ankles")

    private val TAG_TO_SLUGS: Map<String, List<String>> = mapOf(
        "chest" to listOf("chest"),
        "abs" to listOf("abs"),
        "obliques" to listOf("obliques"),
        "biceps" to listOf("biceps"),
        "triceps" to listOf("triceps"),
        "forearm" to listOf("forearm"),
        "forearms" to listOf("forearm"),
        "front-delts" to listOf("deltoids"),
        "side-delts" to listOf("deltoids"),
        "rear-delts" to listOf("deltoids"),
        "deltoids" to listOf("deltoids"),
        "shoulders" to listOf("deltoids"),
        "trapezius" to listOf("trapezius"),
        "traps" to listOf("trapezius"),
        "lats" to listOf("upper-back"),
        "upper-back" to listOf("upper-back"),
        "lower-back" to listOf("lower-back"),
        "gluteal" to listOf("gluteal"),
        "glutes" to listOf("gluteal"),
        "abductors" to listOf("gluteal"),
        "quadriceps" to listOf("quadriceps"),
        "quads" to listOf("quadriceps"),
        "hamstring" to listOf("hamstring"),
        "hamstrings" to listOf("hamstring"),
        "adductors" to listOf("adductors"),
        "calves" to listOf("calves"),
        "calf" to listOf("calves"),
        "tibialis" to listOf("tibialis"),
        "neck" to listOf("neck"),
        "hip-flexors" to listOf("hip-flexors"),
        "serratus" to listOf("serratus"),
    )

    private val DISPLAY_NAMES: Map<String, String> = mapOf(
        "chest" to "Chest",
        "abs" to "Abs",
        "obliques" to "Obliques",
        "biceps" to "Biceps",
        "triceps" to "Triceps",
        "forearm" to "Forearms",
        "deltoids" to "Shoulders (Deltoids)",
        "trapezius" to "Trapezius",
        "upper-back" to "Upper Back & Lats",
        "lower-back" to "Lower Back",
        "gluteal" to "Glutes",
        "quadriceps" to "Quadriceps",
        "hamstring" to "Hamstrings",
        "adductors" to "Adductors",
        "calves" to "Calves",
        "tibialis" to "Tibialis",
        "neck" to "Neck",
        "hip-flexors" to "Hip Flexors",
        "serratus" to "Serratus",
    )

    fun mapTagToSlugs(tag: String): List<String> {
        val low = tag.trim().lowercase()
        return TAG_TO_SLUGS[low] ?: listOf(low)
    }

    fun displayNameFor(slug: String): String =
        DISPLAY_NAMES[slug] ?: slug.replace('-', ' ').replaceFirstChar { it.uppercase() }

    fun computeBreakdown(inputs: List<MuscleMapExerciseInput>): Map<String, MuscleSlugBreakdown> {
        val effMap = linkedMapOf<String, Double>()
        val priMap = mutableMapOf<String, Int>()
        val secMap = mutableMapOf<String, Int>()
        val contribMap = mutableMapOf<String, MutableList<MuscleContributor>>()

        for (entry in inputs) {
            if (entry.setCount <= 0) continue

            val primarySlugs = entry.primaryMuscles.flatMap(::mapTagToSlugs).distinct()
            val secondarySlugs = entry.secondaryMuscles.flatMap(::mapTagToSlugs).distinct()
                .filterNot { it in primarySlugs }

            for (slug in primarySlugs) {
                val pts = entry.setCount * 1.0
                effMap[slug] = (effMap[slug] ?: 0.0) + pts
                priMap[slug] = (priMap[slug] ?: 0) + entry.setCount
                contribMap.getOrPut(slug) { mutableListOf() }.add(
                    MuscleContributor(entry.exerciseName, "Primary", entry.setCount, pts),
                )
            }
            for (slug in secondarySlugs) {
                val pts = entry.setCount * 0.5
                effMap[slug] = (effMap[slug] ?: 0.0) + pts
                secMap[slug] = (secMap[slug] ?: 0) + entry.setCount
                contribMap.getOrPut(slug) { mutableListOf() }.add(
                    MuscleContributor(entry.exerciseName, "Secondary", entry.setCount, pts),
                )
            }
        }

        val maxEff = effMap.values.maxOrNull() ?: 0.0
        return effMap.mapValues { (slug, eff) ->
            val ratio = if (maxEff > 0.0) eff / maxEff else 0.0
            val level = when {
                eff <= 0.0 -> 0
                ratio <= 0.25 -> 1
                ratio <= 0.50 -> 2
                ratio <= 0.78 -> 3
                else -> 4
            }
            MuscleSlugBreakdown(
                slug = slug,
                displayName = displayNameFor(slug),
                effectiveSets = eff,
                primarySets = priMap[slug] ?: 0,
                secondarySets = secMap[slug] ?: 0,
                level = level,
                contributors = (contribMap[slug] ?: emptyList()).sortedByDescending { it.effectivePoints },
            )
        }
    }
}
