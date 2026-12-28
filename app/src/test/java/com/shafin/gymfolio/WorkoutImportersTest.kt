package com.shafin.gymfolio

import com.shafin.gymfolio.domain.CatalogLookup
import com.shafin.gymfolio.domain.WorkoutImporters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutImportersTest {

    private val catalog = listOf(
        CatalogLookup("bench", "Barbell Bench Press"),
        CatalogLookup("art_chest-supported-row", "Chest-Supported Row"),
        CatalogLookup("art_assisted-pull-up", "Assisted Pull-up"),
        CatalogLookup("art_cable-lateral-raise", "Cable Lateral Raise"),
        CatalogLookup("art_reverse-pec-deck", "Reverse Pec Deck"),
        CatalogLookup("art_preacher-curl", "Preacher Curl"),
        CatalogLookup("art_overhead-tricep-extension", "Overhead Tricep Extension"),
        CatalogLookup("squat", "Back Squat"),
        CatalogLookup("rdl", "Romanian Deadlift"),
        CatalogLookup("leg_press", "Leg Press"),
        CatalogLookup("art_seated-leg-curl", "Seated Leg Curl"),
        CatalogLookup("art_leg-extension", "Leg Extension"),
        CatalogLookup("calf_raise", "Standing Calf Raise"),
        CatalogLookup("cable_crunch", "Cable Crunch"),
        CatalogLookup("lat_pull", "Lat Pulldown"),
        CatalogLookup("art_one-arm-dumbbell-row", "One-Arm Dumbbell Row"),
        CatalogLookup("art_straight-arm-pulldown", "Straight-Arm Pulldown"),
        CatalogLookup("art_incline-dumbbell-curl", "Incline Dumbbell Curl"),
        CatalogLookup("art_hammer-curl", "Dumbbell Hammer Curl"),
        CatalogLookup("art_barbell-shrug", "Barbell Shrug"),
        CatalogLookup("art_wrist-curl", "Wrist Curl"),
        CatalogLookup("art_reverse-wrist-curl", "Reverse Wrist Curl"),
        CatalogLookup("ohp", "Overhead Press"),
        CatalogLookup("incline_db", "Incline Dumbbell Bench Press"),
        CatalogLookup("art_pec-deck", "Pec Deck"),
        CatalogLookup("tricep_push", "Cable Tricep Pushdown"),
        CatalogLookup("deadlift", "Barbell Deadlift"),
        CatalogLookup("lunge", "Dumbbell Lunge"),
        CatalogLookup("hip_thrust", "Hip Thrust"),
        CatalogLookup("lying_leg_curl", "Lying Leg Curl"),
        CatalogLookup("seated_calf", "Seated Calf Raise"),
        CatalogLookup("hanging_leg_raise", "Hanging Leg Raise"),
    )

    @Test
    fun parsesFullFiveDaySplitInAiMarkdown() {
        val md = """
            # Routine: Shafin UL + PPL
            ## Workout: Upper A
            - Barbell Bench Press | 4 x 7
            - Dumbbell Incline Row | 4 x 10
            - Assisted Pull-up | 4 x 8
            - Cable Lateral Raise | 4 x 15
            - Machine Reverse Fly | 3 x 15
            - Barbell Preacher Curl | 3 x 10
            - Cable Overhead Triceps Extension (Rope Attachment) | 3 x 12

            ## Workout: Lower A
            - Barbell Full Squat | 4 x 7
            - Barbell Romanian Deadlift | 3 x 9
            - Leg Press | 3 x 12
            - Seated Leg Curl | 3 x 12
            - Leg Extension | 2 x 15
            - Lever Standing Calf Raise | 3 x 12
            - Cable Kneeling Crunch | 3 x 12

            ## Workout: Pull, Shoulders and Arms
            - Cable Pulldown | 3 x 10
            - One-Arm Dumbbell Row | 3 x 10
            - Straight-Arm Pulldown | 2 x 15
            - Machine Reverse Fly | 3 x 15
            - Cable Lateral Raise | 3 x 15
            - Incline Dumbbell Curl | 3 x 12
            - Dumbbell Hammer Curl | 3 x 12
            - Barbell Shrug | 2 x 12
            - Barbell Wrist Curl | 3 x 18
            - Barbell Reverse Wrist Curl | 2 x 18

            ## Workout: Push
            - Dumbbell Standing Overhead Press | 4 x 8
            - Dumbbell Incline Bench Press | 4 x 10
            - Barbell Bench Press | 3 x 8
            - Pec Deck | 3 x 15
            - Cable Lateral Raise | 4 x 15
            - Rope Tricep Pushdown | 3 x 12
            - Cable Overhead Triceps Extension (Rope Attachment) | 4 x 12

            ## Workout: Lower B
            - Barbell Deadlift | 3 x 5
            - Dumbbell Lunge | 3 x 10
            - Hip Thrust | 3 x 10
            - Leg Extension | 3 x 12
            - Lying Leg Curl | 3 x 12
            - Barbell Seated Calf Raise | 4 x 12
            - Hanging Leg Raise | 4 x 12
        """.trimIndent()

        val routine = WorkoutImporters.parseAiRoutineMarkdown(md, catalog)
        assertNotNull(routine)
        assertEquals("Shafin UL + PPL", routine!!.name)
        assertEquals(5, routine.days.size)
        assertEquals(listOf(7, 7, 10, 7, 7), routine.days.map { it.exercises.size })

        // Verify alias resolution hit catalog IDs cleanly
        assertEquals("bench", routine.days[0].exercises[0].exerciseId)
        assertEquals(4, routine.days[0].exercises[0].sets.size)
        assertEquals(7, routine.days[0].exercises[0].sets[0].reps)
        assertEquals("squat", routine.days[1].exercises[0].exerciseId)
        assertEquals("rdl", routine.days[1].exercises[1].exerciseId)
        assertEquals("lat_pull", routine.days[2].exercises[0].exerciseId)
        assertEquals("tricep_push", routine.days[3].exercises[5].exerciseId)
        assertEquals("seated_calf", routine.days[4].exercises[5].exerciseId)
    }

    @Test
    fun parsesSingleAiWorkoutWithRepsFirstWeightsAndBodyweight() {
        val md = """
            # Workout: Upper A
            - Barbell Bench Press | 7 x 70kg, 7 x 72.5kg, 7 x 75kg
            - Assisted Pull-up | 8 x BW, 8 x BW
        """.trimIndent()

        val day = WorkoutImporters.parseAiWorkoutMarkdown(md, catalog)
        assertNotNull(day)
        assertEquals("Upper A", day!!.name)
        assertEquals(2, day.exercises.size)
        assertEquals(70.0, day.exercises[0].sets[0].weightKg!!, 0.01)
        assertEquals(7, day.exercises[0].sets[0].reps)
        assertNull(day.exercises[1].sets[0].weightKg)
        assertFalse(day.exercises[0].isNewCustom)
    }

    @Test
    fun parsesGymManeJsonWorkoutExport() {
        val json = """
            {
              "name": "Lower A",
              "exercises": [
                { "name": "Barbell Full Squat", "sets": 4, "reps": 7, "weightKg": 100 },
                { "name": "Leg Press", "sets": [{ "reps": 12, "weight": 160 }, { "reps": 12, "weight": 165 }] },
                { "name": "Cable Kneeling Crunch", "sets": 3, "reps": 12 }
              ]
            }
        """.trimIndent()

        val day = WorkoutImporters.parseGymManeWorkoutJson(json, catalog)
        assertNotNull(day)
        assertEquals("Lower A", day!!.name)
        assertEquals(3, day.exercises.size)
        assertEquals("squat", day.exercises[0].exerciseId)
        assertEquals(4, day.exercises[0].sets.size)
        assertEquals(100.0, day.exercises[0].sets[0].weightKg!!, 0.01)
        assertEquals(165.0, day.exercises[1].sets[1].weightKg!!, 0.01)
        assertEquals("cable_crunch", day.exercises[2].exerciseId)
        assertNull(day.exercises[2].sets[0].weightKg)
    }
}
