package com.example.habbittrackerapp.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson

data class AppSettings(
    // Profile
    val userName: String = "User",
    val userEmail: String = "user@example.com",
    
    // Reminders & Notifications
    val hydrationRemindersEnabled: Boolean = true,
    val reminderInterval: Int = 60, // minutes
    val quietStartTime: String = "22:00",
    val quietEndTime: String = "8:00",
    val notificationSound: Boolean = true,
    val notificationVibrate: Boolean = true,
    val snoozeDefault: Int = 10, // minutes
    
    // Hydration
    val dailyGoal: Int = 2000, // ml
    val quickPreset1: Int = 250, // ml
    val quickPreset2: Int = 500, // ml
    val units: String = "ml", // "ml" or "fl oz"
    
    // Habits
    val habitTarget: Int = 5,
    val weekStartsOn: String = "Monday", // "Sunday" or "Monday"
    val streakProtection: Boolean = false,
    
    // Mood Journal
    val moodPromptEnabled: Boolean = true,
    val moodPromptTime: String = "21:00",
    val emojiSet: String = "Classic", // "Classic" or "Extended"
    val privacyMode: Boolean = false,
    
    // Appearance
    val theme: String = "System Default", // "System Default", "Light", "Dark"
    val textSize: String = "Default", // "Small", "Default", "Large"
    
    // Widgets & Quick Actions
    val homeScreenWidget: Boolean = true,
    val quickSettingsTile: Boolean = false
)

class SettingsStore(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    private val gson = Gson()
    
    fun saveSettings(settings: AppSettings) {
        val json = gson.toJson(settings)
        prefs.edit().putString("settings", json).apply()
    }
    
    fun loadSettings(): AppSettings {
        val json = prefs.getString("settings", null) ?: return AppSettings()
        return try {
            gson.fromJson(json, AppSettings::class.java) ?: AppSettings()
        } catch (e: Exception) {
            AppSettings()
        }
    }
    
    fun exportAllData(): String {
        val allPrefs = mutableMapOf<String, Any?>()
        
        // Export app settings
        allPrefs["app_settings"] = prefs.all
        
        // Export hydration data
        val hydrationPrefs = context.getSharedPreferences("hydration", Context.MODE_PRIVATE)
        allPrefs["hydration"] = hydrationPrefs.all
        
        // Export habits data (if exists)
        val habitsPrefs = context.getSharedPreferences("habits", Context.MODE_PRIVATE)
        allPrefs["habits"] = habitsPrefs.all
        
        // Export mood data (if exists)
        val moodPrefs = context.getSharedPreferences("mood", Context.MODE_PRIVATE)
        allPrefs["mood"] = moodPrefs.all
        
        return gson.toJson(allPrefs)
    }
    
    fun clearAllData() {
        // Clear all shared preferences
        prefs.edit().clear().apply()
        
        context.getSharedPreferences("hydration", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("habits", Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences("mood", Context.MODE_PRIVATE).edit().clear().apply()
    }
}