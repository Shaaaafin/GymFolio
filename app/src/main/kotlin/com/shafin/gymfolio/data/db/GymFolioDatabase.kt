package com.shafin.gymfolio.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RoutineEntity::class,
        WorkoutDayEntity::class,
        TemplateExerciseEntity::class,
        TemplateSetEntity::class,
        ExerciseEntity::class,
        HistoryLogEntity::class,
        LoggedExerciseEntity::class,
        LoggedSetEntity::class,
        BodyMeasurementEntity::class,
        ActiveDraftEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class GymFolioDatabase : RoomDatabase() {
    abstract fun routineDao(): RoutineDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun historyDao(): HistoryDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao
    abstract fun activeDraftDao(): ActiveDraftDao

    companion object {
        @Volatile
        private var instance: GymFolioDatabase? = null

        fun getInstance(context: Context): GymFolioDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GymFolioDatabase::class.java,
                    "gymfolio.db",
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { instance = it }
            }
    }
}
