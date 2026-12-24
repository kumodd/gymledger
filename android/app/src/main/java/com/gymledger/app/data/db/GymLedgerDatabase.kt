package com.gymledger.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        BodyMeasurementEntity::class,
        MuscleGroupEntity::class,
        EquipmentEntity::class,
        ExerciseEntity::class,
        ExerciseSecondaryMuscleEntity::class,
        ExerciseAlternativeEntity::class,
        WorkoutPlanEntity::class,
        WorkoutPlanExerciseEntity::class,
        WorkoutScheduleEntity::class,
        WorkoutSessionEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSetEntity::class,
        PersonalRecordEntity::class,
        ExerciseNoteEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class GymLedgerDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun planDao(): PlanDao
    abstract fun sessionDao(): SessionDao
    abstract fun personalRecordDao(): PersonalRecordDao

    companion object {
        const val DB_NAME = "gymledger.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `user_profile` ADD COLUMN `age` INTEGER")
                db.execSQL("ALTER TABLE `user_profile` ADD COLUMN `height_cm` REAL")
                db.execSQL("ALTER TABLE `user_profile` ADD COLUMN `target_weight_kg` REAL")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `body_measurements` (" +
                        "`id` TEXT NOT NULL, " +
                        "`recorded_at` INTEGER NOT NULL, " +
                        "`weight_kg` REAL, " +
                        "`entered_weight` REAL, " +
                        "`entered_unit` TEXT NOT NULL, " +
                        "`height_cm` REAL, " +
                        "`body_fat_pct` REAL, " +
                        "`chest_cm` REAL, " +
                        "`waist_cm` REAL, " +
                        "`hips_cm` REAL, " +
                        "`arms_cm` REAL, " +
                        "`thighs_cm` REAL, " +
                        "`notes` TEXT, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_body_measurements_recorded_at` " +
                        "ON `body_measurements` (`recorded_at`)"
                )
            }
        }

        fun create(context: Context): GymLedgerDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                GymLedgerDatabase::class.java,
                DB_NAME
            )
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        db.execSQL("PRAGMA foreign_keys = ON;")
                    }
                })
                .build()
        }
    }
}
