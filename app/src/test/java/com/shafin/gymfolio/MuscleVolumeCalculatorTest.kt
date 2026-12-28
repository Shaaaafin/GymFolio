package com.shafin.gymfolio.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MuscleVolumeCalculatorTest {
    @Test
    fun weightsPrimaryAndSecondaryCorrectly() {
        val result = MuscleVolumeCalculator.compute(
            listOf(
                MuscleSetInput(
                    setCount = 4,
                    primaryMuscles = listOf("chest"),
                    secondaryMuscles = listOf("triceps", "front-delts"),
                ),
            ),
        )
        assertEquals(4.0, result.effectiveSets["chest"]!!, 0.001)
        assertEquals(2.0, result.effectiveSets["triceps"]!!, 0.001)
        assertEquals(4, result.levels["chest"])
        assertEquals(2, result.levels["triceps"])
    }
}
