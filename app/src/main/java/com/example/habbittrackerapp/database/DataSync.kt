package com.example.habbittrackerapp.database

import android.content.Context
import com.example.habbittrackerapp.database.repositories.AppSettingsRepository
import com.example.habbittrackerapp.database.repositories.HabitRepository
import com.example.habbittrackerapp.database.repositories.HydrationRecordRepository
import com.example.habbittrackerapp.database.repositories.MoodEntryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Synchronizes Room DB data into SharedPreferences when user switches.
 * Call onUserSwitched(email) after login to refresh prefs with that user's data.
 */
object DataSync {

    suspend fun onUserSwitched(context: Context, userEmail: String) = withContext(Dispatchers.IO) {
        // Force-refresh seeded flags so repos will load from DB
        val flags = context.getSharedPreferences("db_flags", Context.MODE_PRIVATE)
        flags.edit().clear().apply()

        // Instantiate repos (they read session from context)
        val habitRepo = HabitRepository(context)
        val hydrationRepo = HydrationRecordRepository(context)
        val moodRepo = MoodEntryRepository(context)
        val settingsRepo = AppSettingsRepository(context)

        // Trigger seeding + mirroring by calling getAll, which populates prefs
        habitRepo.getAll()
        hydrationRepo.getToday() // seeds all, mirrors
        moodRepo.getAll()
        
        // Load and mirror app settings
        val settings = settingsRepo.get(userEmail)
        settingsRepo.save(userEmail, settings) // will mirror to prefs via repo
    }
}
