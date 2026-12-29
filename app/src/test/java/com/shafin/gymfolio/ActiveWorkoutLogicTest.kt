package com.shafin.gymfolio

import com.shafin.gymfolio.domain.ActiveExerciseState
import com.shafin.gymfolio.domain.ActiveSetState
import com.shafin.gymfolio.domain.ActiveWorkoutLogic
import com.shafin.gymfolio.domain.ActiveWorkoutPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveWorkoutLogicTest {

    private fun samplePayload(
        benchSets: List<ActiveSetState> = listOf(
            ActiveSetState(reps = 7, weightKg = 70.0, done = true),
            ActiveSetState(reps = 7, weightKg = 75.0, done = true),
        ),
        originalCounts: List<Int> = listOf(2, 1),
    ) = ActiveWorkoutPayload(
        routineId = "r1",
        routineName = "UL + PPL",
        dayId = "d1",
        dayName = "Upper A",
        originalSetCounts = originalCounts,
        exercises = listOf(
            ActiveExerciseState(
                exerciseId = "bench",
                displayName = "Barbell Bench Press",
                prevBestKg = 72.5,
                sets = benchSets,
            ),
            ActiveExerciseState(
                exerciseId = "pullup",
                displayName = "Assisted Pull-up",
                prevBestKg = 0.0,
                sets = listOf(ActiveSetState(reps = 8, weightKg = null, done = false)),
            ),
        ),
    )

    @Test
    fun roundTripsDraftPayloadJson() {
        val original = samplePayload()
        val encoded = ActiveWorkoutLogic.encodePayload(original)
        val decoded = ActiveWorkoutLogic.decodePayload(encoded)
        assertNotNull(decoded)
        assertEquals(original, decoded)
    }

    @Test
    fun formatsElapsedDurationCleanly() {
        assertEquals("00:00", ActiveWorkoutLogic.formatElapsed(0))
        assertEquals("01:05", ActiveWorkoutLogic.formatElapsed(65))
        assertEquals("1:01:01", ActiveWorkoutLogic.formatElapsed(3661))
        assertEquals("00:00", ActiveWorkoutLogic.formatElapsed(-12))
    }

    @Test
    fun detectsPrsVolumeAndCompletion() {
        val payload = samplePayload()
        val prs = ActiveWorkoutLogic.detectPrs(payload)
        assertEquals(listOf("Barbell Bench Press: 75 kg"), prs)
        assertEquals(1015.0, ActiveWorkoutLogic.totalVolumeKg(payload), 0.01)
        assertEquals(2, ActiveWorkoutLogic.completedSets(payload))
        assertEquals(3, ActiveWorkoutLogic.totalSets(payload))
        assertTrue(ActiveWorkoutLogic.isExerciseCompleted(payload.exercises[0]))
        assertFalse(ActiveWorkoutLogic.isExerciseCompleted(payload.exercises[1]))

        val noPr = samplePayload(
            benchSets = listOf(ActiveSetState(reps = 7, weightKg = 72.5, done = true)),
            originalCounts = listOf(1, 1),
        )
        assertTrue(ActiveWorkoutLogic.detectPrs(noPr).isEmpty())
    }

    @Test
    fun detectsTemplateStructureChanges() {
        assertFalse(ActiveWorkoutLogic.hasStructureChanged(samplePayload()))
        assertTrue(ActiveWorkoutLogic.hasStructureChanged(samplePayload(originalCounts = listOf(3, 1))))
        assertTrue(ActiveWorkoutLogic.hasStructureChanged(samplePayload(originalCounts = listOf(2))))
        val matchingIds = samplePayload().copy(originalExerciseIds = listOf("bench", "pullup"))
        assertFalse(ActiveWorkoutLogic.hasStructureChanged(matchingIds))
        val swappedIds = samplePayload().copy(originalExerciseIds = listOf("incline_bench", "pullup"))
        assertTrue(ActiveWorkoutLogic.hasStructureChanged(swappedIds))
    }

    @Test
    fun detectsAssistedPrsAndComputesEffectiveVolume() {
        val payload = ActiveWorkoutPayload(
            routineId = "",
            routineName = "Single Workout",
            dayId = "single_1",
            dayName = "Single Workout",
            originalSetCounts = emptyList(),
            bodyWeightKg = 74.5,
            exercises = listOf(
                ActiveExerciseState(
                    exerciseId = "art_assisted-pull-up",
                    displayName = "Assisted Pull-Up",
                    prevBestAssistKg = 20.0,
                    sets = listOf(
                        ActiveSetState(reps = 8, weightKg = 15.0, done = true),
                        ActiveSetState(reps = 6, weightKg = 0.0, done = true),
                        ActiveSetState(reps = 8, weightKg = 20.0, done = false),
                    ),
                ),
            ),
        )
        assertEquals(listOf("Assisted Pull-Up: 0 kg assist (BW)"), ActiveWorkoutLogic.detectPrs(payload))
        // Effective load for done sets only: (74.5 - 15)*8 + (74.5 - 0)*6 = 476 + 447 = 923
        assertEquals(923.0, ActiveWorkoutLogic.totalVolumeKg(payload, onlyCompleted = true), 0.01)
    }
}
