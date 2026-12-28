package com.shafin.gymfolio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BodyMetricsCalculatorTest {
    @Test
    fun maleSampleComputesAccurateMetrics() {
        val res = BodyMetricsCalculator.calculate(
            weightKg = 77.6,
            heightCm = 178.0,
            neckCm = 38.2,
            waistCm = 81.0,
            isFemale = false,
        )
        assertEquals(24.5, res.bmi!!, 0.05)
        assertEquals("Normal", res.bmiCategory)
        assertEquals(13.1, res.estimatedBodyFatPct!!, 0.2)
        assertEquals(67.4, res.leanMassKg!!, 0.2)
        assertEquals(10.2, res.fatMassKg!!, 0.2)
        assertEquals(21.3, res.ffmi!!, 0.2)
        assertEquals(0.46, res.waistToHeightRatio!!, 0.01)
        assertEquals("Healthy", res.whtrCategory)
    }

    @Test
    fun femaleUsesHipMeasurement() {
        val res = BodyMetricsCalculator.calculate(
            weightKg = 62.0,
            heightCm = 165.0,
            neckCm = 32.0,
            waistCm = 70.0,
            hipsCm = 95.0,
            isFemale = true,
        )
        assertEquals(22.8, res.bmi!!, 0.05)
        assertEquals("Normal", res.bmiCategory)
        assertEquals(25.2, res.estimatedBodyFatPct!!, 0.5)
    }

    @Test
    fun invalidMeasurementsReturnNullGracefully() {
        val res = BodyMetricsCalculator.calculate(
            weightKg = null,
            heightCm = 175.0,
            neckCm = 40.0,
            waistCm = 38.0,
        )
        assertNull(res.bmi)
        assertNull(res.estimatedBodyFatPct)
    }
}
