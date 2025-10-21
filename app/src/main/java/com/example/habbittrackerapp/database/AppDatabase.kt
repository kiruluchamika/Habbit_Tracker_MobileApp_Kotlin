package com.example.habbittrackerapp.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.habbittrackerapp.database.daos.HabitDao
import com.example.habbittrackerapp.database.daos.HydrationRecordDao
import com.example.habbittrackerapp.database.daos.MoodEntryDao
import com.example.habbittrackerapp.database.entities.HabitEntity
import com.example.habbittrackerapp.database.entities.HydrationRecordEntity
import com.example.habbittrackerapp.database.entities.MoodEntryEntity

@Database(
    entities = [
        HabitEntity::class,
        HydrationRecordEntity::class,
        MoodEntryEntity::class,
        com.example.habbittrackerapp.database.entities.UserEntity::class,
        com.example.habbittrackerapp.database.entities.AppSettingsEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun hydrationRecordDao(): HydrationRecordDao
    abstract fun moodEntryDao(): MoodEntryDao
    abstract fun userDao(): com.example.habbittrackerapp.database.daos.UserDao
    abstract fun appSettingsDao(): com.example.habbittrackerapp.database.daos.AppSettingsDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "digicare.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
