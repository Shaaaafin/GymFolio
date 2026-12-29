package com.shafin.gymfolio.domain

/**
 * Pure domain helpers for exercise semantics:
 * - Assisted counterweight exercises (e.g. Assisted Pull-Up, Chin-Up, Dip):
 *   lower assistance weight means harder / closer to unassisted bodyweight (`0 kg` = full BW).
 * - Decimal input sanitization (accepts comma or dot decimals cleanly).
 */
object ExerciseSemantics {

    fun isAssisted(exerciseId: String, exerciseName: String = ""): Boolean =
        exerciseId.contains("assisted", ignoreCase = true) ||
            exerciseName.contains("assisted", ignoreCase = true)

    fun effectiveLoadKg(
        exerciseId: String,
        exerciseName: String,
        enteredKg: Double?,
        bodyWeightKg: Double?,
    ): Double {
        if (!isAssisted(exerciseId, exerciseName)) {
            return (enteredKg ?: 0.0).coerceAtLeast(0.0)
        }
        return if (bodyWeightKg != null && bodyWeightKg > 0.0) {
            (bodyWeightKg - (enteredKg ?: 0.0)).coerceAtLeast(0.0)
        } else {
            0.0
        }
    }

    fun isBetterSet(
        isAssisted: Boolean,
        weightKg: Double?,
        reps: Int,
        prevWeightKg: Double?,
        prevReps: Int,
    ): Boolean = if (isAssisted) {
        weightKg != null && prevWeightKg != null &&
            (weightKg < prevWeightKg || (weightKg == prevWeightKg && reps > prevReps))
    } else {
        val cur = weightKg ?: 0.0
        val prev = prevWeightKg ?: 0.0
        cur > prev || (cur == prev && reps > prevReps)
    }

    fun sanitizeDecimalInput(raw: String, maxLen: Int = 6): String {
        val sb = StringBuilder(minOf(raw.length, maxLen))
        var seenDot = false
        for (ch in raw) {
            val normalized = if (ch == ',') '.' else ch
            if (normalized.isDigit()) {
                sb.append(normalized)
            } else if (normalized == '.' && !seenDot) {
                seenDot = true
                sb.append('.')
            }
            if (sb.length >= maxLen) break
        }
        return sb.toString()
    }
}
