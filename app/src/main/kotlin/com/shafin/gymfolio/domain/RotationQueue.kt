package com.shafin.gymfolio.domain

data class NextWorkoutInfo<T>(
    val day: T?,
    val index: Int,
    val prevDay: T?,
)

/**
 * Pure rotation queue calculator with no weekday dependencies.
 * Automatically wraps around from the last workout day back to index 0.
 */
object RotationQueue {
    fun <T> computeNextDay(
        days: List<T>,
        lastCompletedId: String?,
        idOf: (T) -> String,
    ): NextWorkoutInfo<T> {
        if (days.isEmpty()) return NextWorkoutInfo(day = null, index = 0, prevDay = null)
        val lastIdx = if (lastCompletedId != null) {
            days.indexOfFirst { idOf(it) == lastCompletedId }
        } else {
            -1
        }
        val nextIdx = if (lastIdx >= 0) (lastIdx + 1) % days.size else 0
        val prevDay = if (lastIdx >= 0) days[lastIdx] else null
        return NextWorkoutInfo(day = days[nextIdx], index = nextIdx, prevDay = prevDay)
    }
}
