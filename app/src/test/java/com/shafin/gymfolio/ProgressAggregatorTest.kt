package com.shafin.gymfolio

import com.shafin.gymfolio.domain.HistoryWorkoutSnapshot
import com.shafin.gymfolio.domain.LoggedExerciseSnapshot
import com.shafin.gymfolio.domain.LoggedSetSnapshot
import com.shafin.gymfolio.domain.ProgressAggregator
import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressAggregatorTest {

    @Test
    fun buildsMaxWeightAndEpley1RmSeriesIgnoringActivities() {
        val history = listOf(
            HistoryWorkoutSnapshot(
                dateIso = "2026-12-20",
                title = "Upper A",
                kind = "workout",
                exercises = listOf(
                    LoggedExerciseSnapshot(
                        exerciseId = "bench",
                        sets = listOf(
                            LoggedSetSnapshot(reps = 8, weightKg = 60.0),
                            LoggedSetSnapshot(reps = 6, weightKg = 70.0),
                        ),
                    ),
                ),
            ),
            HistoryWorkoutSnapshot(
                dateIso = "2026-12-22",
                title = "Treadmill",
                kind = "activity",
                exercises = emptyList(),
            ),
            HistoryWorkoutSnapshot(
                dateIso = "2026-12-27",
                title = "Upper A",
                kind = "workout",
                exercises = listOf(
                    LoggedExerciseSnapshot(
                        exerciseId = "bench",
                        sets = listOf(
                            LoggedSetSnapshot(reps = 7, weightKg = 75.0),
                        ),
                    ),
                ),
            ),
        )

        val series = ProgressAggregator.buildSeries(history)
        val bench = series["bench"]!!
        assertEquals(2, bench.size)
        assertEquals(70.0, bench[0].maxWeightKg, 0.01)
        assertEquals(84.0, bench[0].est1RmKg, 0.01)
        assertEquals(75.0, bench[1].maxWeightKg, 0.01)
        assertEquals(92.5, bench[1].est1RmKg, 0.01)
    }
}
