package com.shafin.gymfolio.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseSearchTest {
    @Test
    fun expandsCommonGymAbbreviations() {
        assertTrue(
            ExerciseSearch.matches(
                rawQuery = "db chest",
                name = "Dumbbell Incline Press",
                equipment = "Dumbbell",
                group = "Chest",
                primaryMuscles = listOf("chest"),
                secondaryMuscles = listOf("triceps"),
            ),
        )
        assertFalse(
            ExerciseSearch.matches(
                rawQuery = "bb",
                name = "Dumbbell Lateral Raise",
                equipment = "Dumbbell",
                group = "Shoulders",
                primaryMuscles = listOf("side-delts"),
                secondaryMuscles = emptyList(),
            ),
        )
    }
}
