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
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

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

    @Test
    fun movesExercisesAndMarksStructureChanged() {
        val base = samplePayload().copy(originalExerciseIds = listOf("bench", "pullup"))
        val moved = ActiveWorkoutLogic.moveExercise(base, 0, 1)
        assertEquals(listOf("pullup", "bench"), moved.exercises.map { it.exerciseId })
        assertTrue(ActiveWorkoutLogic.hasStructureChanged(moved))

        // No-op & out-of-bounds return unchanged payload
        assertEquals(base, ActiveWorkoutLogic.moveExercise(base, 0, 0))
        assertEquals(base, ActiveWorkoutLogic.moveExercise(base, -1, 1))
        assertEquals(base, ActiveWorkoutLogic.moveExercise(base, 0, 5))
    }

    @Test
    fun removesExercisesAndMarksStructureChanged() {
        val base = samplePayload().copy(originalExerciseIds = listOf("bench", "pullup"))
        val afterFirst = ActiveWorkoutLogic.removeExercise(base, 0)
        assertEquals(listOf("pullup"), afterFirst.exercises.map { it.exerciseId })
        assertTrue(ActiveWorkoutLogic.hasStructureChanged(afterFirst))

        val empty = ActiveWorkoutLogic.removeExercise(afterFirst, 0)
        assertTrue(empty.exercises.isEmpty())
        assertTrue(ActiveWorkoutLogic.hasStructureChanged(empty))

        // Out-of-bounds returns unchanged payload
        assertEquals(base, ActiveWorkoutLogic.removeExercise(base, -1))
        assertEquals(base, ActiveWorkoutLogic.removeExercise(base, 2))
    }

    @Test
    fun computesStableExerciseKeysAcrossReorderAndDuplicates() {
        val withIds = listOf(
            ActiveExerciseState(exerciseId = "bench", displayName = "Bench", sets = emptyList(), instanceId = "id-a"),
            ActiveExerciseState(exerciseId = "bench", displayName = "Bench", sets = emptyList(), instanceId = "id-b"),
            ActiveExerciseState(exerciseId = "pullup", displayName = "Pullup", sets = emptyList(), instanceId = "id-c"),
        )
        assertEquals(listOf("id-a", "id-b", "id-c"), ActiveWorkoutLogic.computeStableExerciseKeys(withIds))
        val reordered = listOf(withIds[2], withIds[1], withIds[0])
        assertEquals(listOf("id-c", "id-b", "id-a"), ActiveWorkoutLogic.computeStableExerciseKeys(reordered))

        val legacy = listOf(
            ActiveExerciseState(exerciseId = "curl", displayName = "Curl", sets = emptyList()),
            ActiveExerciseState(exerciseId = "curl", displayName = "Curl", sets = emptyList()),
            ActiveExerciseState(exerciseId = "row", displayName = "Row", sets = emptyList()),
        )
        assertEquals(listOf("curl_0", "curl_1", "row_0"), ActiveWorkoutLogic.computeStableExerciseKeys(legacy))
        val legacyMoved = listOf(legacy[2], legacy[0], legacy[1])
        assertEquals(listOf("row_0", "curl_0", "curl_1"), ActiveWorkoutLogic.computeStableExerciseKeys(legacyMoved))
    }

    @Test
    fun convertsDatesAndTimesWithoutTimezoneDateShift() {
        val dhaka = ZoneId.of("Asia/Dhaka") // UTC+6
        val date = LocalDate.of(2027, 1, 1)
        val time = LocalTime.of(18, 30)

        val utcPickerMillis = ActiveWorkoutLogic.dateToUtcPickerMillis(date)
        assertEquals(date, ActiveWorkoutLogic.utcPickerMillisToDate(utcPickerMillis))

        val epoch = ActiveWorkoutLogic.toEpochMillis(date, time, dhaka)
        assertEquals("6:30 PM", ActiveWorkoutLogic.formatTimeOfDay(epoch, dhaka))
        assertEquals("6:30 PM", ActiveWorkoutLogic.formatTimeOfDay(time))
        assertEquals("", ActiveWorkoutLogic.formatTimeOfDay(0L, dhaka))
        assertEquals("", ActiveWorkoutLogic.formatTimeOfDay(-100L, dhaka))
    }
}
