package com.shafin.gymfolio.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    version = 2,
    exportSchema = false,
)
abstract class GymFolioDatabase : RoomDatabase() {
    abstract fun routineDao(): RoutineDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun historyDao(): HistoryDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao
    abstract fun activeDraftDao(): ActiveDraftDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE history_logs ADD COLUMN inclinePct REAL")
                db.execSQL("ALTER TABLE history_logs ADD COLUMN speedKmh REAL")
                db.execSQL("ALTER TABLE history_logs ADD COLUMN steps INTEGER")
                db.execSQL("ALTER TABLE history_logs ADD COLUMN caloriesKcal INTEGER")
            }
        }

        @Volatile
        private var instance: GymFolioDatabase? = null

        fun getInstance(context: Context): GymFolioDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GymFolioDatabase::class.java,
                    "gymfolio.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { instance = it }
            }
    }
}
