package com.shafin.gymfolio

import com.shafin.gymfolio.domain.MuscleMapExerciseInput
import com.shafin.gymfolio.domain.MuscleMapMapping
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MuscleMapMappingTest {

    @Test
    fun mergesDeltoidAndLatTagsAndWeightsProperly() {
        val breakdown = MuscleMapMapping.computeBreakdown(
            listOf(
                MuscleMapExerciseInput(
                    exerciseName = "Bench Press",
                    setCount = 4,
                    primaryMuscles = listOf("chest"),
                    secondaryMuscles = listOf("front-delts", "triceps"),
                ),
                MuscleMapExerciseInput(
                    exerciseName = "Overhead Press",
                    setCount = 4,
                    primaryMuscles = listOf("front-delts", "side-delts"),
                    secondaryMuscles = listOf("triceps"),
                ),
            ),
        )

        assertEquals(4.0, breakdown["chest"]!!.effectiveSets, 0.01)
        assertEquals(6.0, breakdown["deltoids"]!!.effectiveSets, 0.01)
        assertEquals(4.0, breakdown["triceps"]!!.effectiveSets, 0.01)
        assertEquals(4, breakdown["deltoids"]!!.level)
        assertEquals(2, breakdown["deltoids"]!!.contributors.size)
        assertTrue("head" in MuscleMapMapping.SILHOUETTE_ONLY_SLUGS)
    }
}
