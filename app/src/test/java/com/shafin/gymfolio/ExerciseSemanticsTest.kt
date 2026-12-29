package com.shafin.gymfolio

import com.shafin.gymfolio.domain.ExerciseSemantics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseSemanticsTest {

    @Test
    fun detectsAssistedExercisesByIdOrName() {
        assertTrue(ExerciseSemantics.isAssisted("art_assisted-pull-up", "Assisted Pull-Up"))
        assertTrue(ExerciseSemantics.isAssisted("custom_1", "Assisted Dip"))
        assertFalse(ExerciseSemantics.isAssisted("art_bench-press", "Barbell Bench Press"))
    }

    @Test
    fun computesEffectiveLoadForRegularAndAssistedExercises() {
        assertEquals(75.0, ExerciseSemantics.effectiveLoadKg("bench", "Barbell Bench Press", 75.0, 74.5), 0.01)
        assertEquals(0.0, ExerciseSemantics.effectiveLoadKg("bench", "Barbell Bench Press", null, 74.5), 0.01)
        assertEquals(59.5, ExerciseSemantics.effectiveLoadKg("pu", "Assisted Pull-Up", 15.0, 74.5), 0.01)
        assertEquals(74.5, ExerciseSemantics.effectiveLoadKg("pu", "Assisted Pull-Up", 0.0, 74.5), 0.01)
        assertEquals(0.0, ExerciseSemantics.effectiveLoadKg("pu", "Assisted Pull-Up", 90.0, 74.5), 0.01)
        assertEquals(0.0, ExerciseSemantics.effectiveLoadKg("pu", "Assisted Pull-Up", 15.0, null), 0.01)
    }

    @Test
    fun comparesSetsWithInvertedAssistedLogic() {
        // Assisted: lower assist weight is better!
        assertTrue(ExerciseSemantics.isBetterSet(isAssisted = true, weightKg = 15.0, reps = 8, prevWeightKg = 20.0, prevReps = 8))
        assertTrue(ExerciseSemantics.isBetterSet(isAssisted = true, weightKg = 0.0, reps = 6, prevWeightKg = 10.0, prevReps = 10))
        assertTrue(ExerciseSemantics.isBetterSet(isAssisted = true, weightKg = 15.0, reps = 9, prevWeightKg = 15.0, prevReps = 8))
        assertFalse(ExerciseSemantics.isBetterSet(isAssisted = true, weightKg = 20.0, reps = 8, prevWeightKg = 15.0, prevReps = 8))

        // Regular: higher weight is better!
        assertTrue(ExerciseSemantics.isBetterSet(isAssisted = false, weightKg = 75.0, reps = 7, prevWeightKg = 70.0, prevReps = 7))
        assertTrue(ExerciseSemantics.isBetterSet(isAssisted = false, weightKg = 70.0, reps = 8, prevWeightKg = 70.0, prevReps = 7))
        assertFalse(ExerciseSemantics.isBetterSet(isAssisted = false, weightKg = 65.0, reps = 10, prevWeightKg = 70.0, prevReps = 7))
    }

    @Test
    fun sanitizesDecimalsAndNormalizesCommas() {
        assertEquals("72.5", ExerciseSemantics.sanitizeDecimalInput("72,5"))
        assertEquals("72.5", ExerciseSemantics.sanitizeDecimalInput("72..5"))
        assertEquals("72.5", ExerciseSemantics.sanitizeDecimalInput(" 72.5 kg"))
        assertEquals("100", ExerciseSemantics.sanitizeDecimalInput("100abc"))
        assertEquals("", ExerciseSemantics.sanitizeDecimalInput("abc"))
    }
}
