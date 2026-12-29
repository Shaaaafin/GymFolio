package com.shafin.gymfolio

import com.shafin.gymfolio.domain.CardioMetricsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardioMetricsCalculatorTest {

    @Test
    fun computesClassic12330TreadmillCalories() {
        // 12% incline, 4.8 km/h (3 mph), 30 min, 75 kg -> ~324 kcal via ACSM walk equation
        val est = CardioMetricsCalculator.calculate(
            activityName = "Treadmill",
            durationMin = 30.0,
            speedKmh = 4.8,
            distanceKm = 2.4,
            inclinePct = 12.0,
            steps = null,
            bodyWeightKg = 75.0,
        )
        assertTrue("Expected ~324 kcal, got ${est.caloriesKcal}", est.caloriesKcal in 315..335)
        assertEquals("12:30 /km", est.paceText)
        assertTrue(est.formulaLabel.startsWith("ACSM Walk"))
        assertNotNull(est.estimatedSteps)
        assertTrue(est.estimatedSteps!! > 2500)
    }

    @Test
    fun usesRunningEquationAtOrAbove8Kmh() {
        val est = CardioMetricsCalculator.calculate(
            activityName = "Run",
            durationMin = 30.0,
            speedKmh = 10.0,
            distanceKm = 5.0,
            inclinePct = 1.0,
            steps = null,
            bodyWeightKg = 70.0,
        )
        assertTrue(est.formulaLabel.startsWith("ACSM Run"))
        assertTrue(est.caloriesKcal > 350)
        assertEquals("6:00 /km", est.paceText)
    }

    @Test
    fun syncsSpeedAndDistanceBothWays() {
        assertEquals(2.4, CardioMetricsCalculator.distanceFromSpeed(4.8, 30.0), 0.01)
        assertEquals(4.8, CardioMetricsCalculator.speedFromDistance(2.4, 30.0), 0.1)
    }

    @Test
    fun handlesNonTreadmillMetFallbackAndZeroDuration() {
        val cyc = CardioMetricsCalculator.calculate("Cycling", 30.0, null, null, null, null, 70.0)
        assertTrue(cyc.formulaLabel.startsWith("MET"))
        assertTrue(cyc.caloriesKcal > 200)

        val stepsOnly = CardioMetricsCalculator.calculate("Walk", 0.0, null, null, null, 5000, 70.0)
        assertEquals(200, stepsOnly.caloriesKcal)
    }
}
