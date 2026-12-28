package com.shafin.gymfolio

import com.shafin.gymfolio.data.RoutineWithDays
import com.shafin.gymfolio.data.WorkoutDayWithExercises
import com.shafin.gymfolio.data.db.BodyMeasurementEntity
import com.shafin.gymfolio.data.db.RoutineEntity
import com.shafin.gymfolio.data.db.WorkoutDayEntity
import com.shafin.gymfolio.data.prefs.AppPreferences
import com.shafin.gymfolio.data.prefs.HeightUnit
import com.shafin.gymfolio.domain.BackupBodyMeasurement
import com.shafin.gymfolio.domain.DataPortability
import com.shafin.gymfolio.domain.GymFolioBackupV1
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataPortabilityTest {

    @Test
    fun roundTripsBackupJsonAndRejectsCorruptFiles() {
        val backup = GymFolioBackupV1(
            exportedDateIso = "2026-12-28",
            bodyLogs = listOf(BackupBodyMeasurement(dateIso = "2026-12-28", weightKg = 77.6, heightCm = 178.0)),
        )
        val raw = DataPortability.encodeBackup(backup)
        val decoded = DataPortability.decodeAndValidateBackup(raw)
        assertTrue(decoded.isSuccess)
        assertEquals(77.6, decoded.getOrThrow().bodyLogs[0].weightKg!!, 0.01)

        assertTrue(DataPortability.decodeAndValidateBackup("{\"app\":\"OtherApp\"}").isFailure)
        assertTrue(DataPortability.decodeAndValidateBackup("not json").isFailure)
    }

    @Test
    fun buildsAiMarkdownWithBodyCompositionAndPlans() {
        val md = DataPortability.buildAiOverviewMarkdown(
            prefs = AppPreferences(userName = "Shafin", heightUnit = HeightUnit.FT),
            routines = listOf(
                RoutineWithDays(
                    routine = RoutineEntity("r1", "UL Split", isDefault = true),
                    days = listOf(WorkoutDayWithExercises(WorkoutDayEntity("d1", "r1", "Upper A"), emptyList())),
                ),
            ),
            history = emptyList(),
            bodyLogs = listOf(
                BodyMeasurementEntity(
                    dateIso = "2026-12-28",
                    weightKg = 77.6,
                    heightCm = 178.0,
                    neckCm = 38.2,
                    waistCm = 81.0,
                ),
            ),
            exercisesById = emptyMap(),
        )

        assertTrue(md.contains("# GymFolio Training Overview"))
        assertTrue(md.contains("5'10\" (178 cm)"))
        assertTrue(md.contains("Est. Body Fat (US Navy)"))
        assertTrue(md.contains("### UL Split (Default)"))
        assertTrue(md.contains("Upper A"))
    }
}
