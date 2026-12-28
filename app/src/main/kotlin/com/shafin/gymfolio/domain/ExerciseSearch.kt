package com.shafin.gymfolio.domain

/** Smart exercise search supporting common gym abbreviations. */
object ExerciseSearch {

    private val ABBREVIATIONS = mapOf(
        "db" to "dumbbell",
        "bb" to "barbell",
        "bw" to "bodyweight",
        "kb" to "kettlebell",
        "tri" to "triceps",
        "tris" to "triceps",
        "bi" to "biceps",
        "bis" to "biceps",
        "ohp" to "overhead press",
        "rdl" to "romanian deadlift",
        "lat" to "lats",
        "delt" to "delts",
        "quad" to "quadriceps",
        "ham" to "hamstring",
        "glute" to "gluteal",
        "ab" to "abs",
        "trap" to "trapezius",
    )

    fun matches(
        rawQuery: String,
        name: String,
        equipment: String,
        group: String,
        primaryMuscles: List<String>,
        secondaryMuscles: List<String>,
    ): Boolean {
        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) return true
        val haystack = buildString {
            append(name).append(' ')
            append(equipment).append(' ')
            append(group).append(' ')
            primaryMuscles.forEach { append(it).append(' ') }
            secondaryMuscles.forEach { append(it).append(' ') }
        }.lowercase()
        val tokens = q.split(Regex("\\s+")).map { ABBREVIATIONS[it] ?: it }
        return tokens.all { haystack.contains(it) }
    }
}
