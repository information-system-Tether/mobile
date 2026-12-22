package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LoggedFoodEntity::class,
        CustomProductEntity::class,
        DailyGoalsEntity::class,
        WaterLogEntity::class,
        WaterEntryEntity::class,
        WeightEntryEntity::class,
        FavoriteProductEntity::class,
        WorkoutEntity::class,
        DailyStepEntity::class,
        WorkoutSessionEntity::class,
        CustomRoutineEntity::class,
        CustomExerciseEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun foodDao(): FoodDao

    companion object {
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE custom_products ADD COLUMN productType TEXT NOT NULL DEFAULT 'other'")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS water_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, date TEXT NOT NULL, amountMl INTEGER NOT NULL, timestamp INTEGER NOT NULL, serverEntryId INTEGER)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS weight_logs (date TEXT PRIMARY KEY NOT NULL, weightKg REAL NOT NULL, timestamp INTEGER NOT NULL, isSynced INTEGER NOT NULL DEFAULT 0)"
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "calorie_tracker.db"
                )
                    .addMigrations(MIGRATION_6_7)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun getInstance(context: Context): AppDatabase = getDatabase(context)
    }
}
