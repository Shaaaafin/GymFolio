package com.shafin.gymfolio.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StrengthMetricsTest {
    @Test
    fun epleyEstimateMatchesExpected() {
        assertEquals(100.0, StrengthMetrics.estimateOneRepMaxKg(100.0, 1), 0.05)
        assertEquals(100.0, StrengthMetrics.estimateOneRepMaxKg(75.0, 10), 0.05)
        assertEquals(0.0, StrengthMetrics.estimateOneRepMaxKg(null, 10), 0.001)
    }

    @Test
    fun rotationWrapsAfterLastDay() {
        val days = listOf("upper_a", "lower_a", "pull_sa", "push", "lower_b")
        assertEquals(0, StrengthMetrics.nextRotationIndex(days, "lower_b"))
        assertEquals(2, StrengthMetrics.nextRotationIndex(days, "lower_a"))
        assertEquals(0, StrengthMetrics.nextRotationIndex(days, null))
    }
}
