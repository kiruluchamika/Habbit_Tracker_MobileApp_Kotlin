package com.example.habbittrackerapp.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.*

data class HydrationEntry(
    val id: String = UUID.randomUUID().toString(),
    val amount: Int, // ml
    val timestamp: Long = System.currentTimeMillis(),
    val date: String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
)

data class HydrationSettings(
    val dailyGoal: Int = 2000, // ml
    val reminderInterval: Int = 60, // minutes
    val startTime: Int = 8, // 8 AM
    val endTime: Int = 22, // 10 PM
    val isEnabled: Boolean = true,
    val cupSize: Int = 250 // ml
)

class HydrationStore(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("hydration", Context.MODE_PRIVATE)
    private val gson = Gson()
    
    fun saveEntry(entry: HydrationEntry) {
        val entries = loadEntries().toMutableList()
        entries.add(entry)
        
        val json = gson.toJson(entries)
        prefs.edit().putString("entries", json).apply()
    }
    
    fun loadEntries(): List<HydrationEntry> {
        val json = prefs.getString("entries", null) ?: return emptyList()
        val type = object : TypeToken<List<HydrationEntry>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }
    
    fun getTodayEntries(): List<HydrationEntry> {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        return loadEntries().filter { it.date == today }
    }
    
    fun getTodayTotal(): Int {
        return getTodayEntries().sumOf { it.amount }
    }
    
    fun deleteEntry(entryId: String) {
        val entries = loadEntries().filterNot { it.id == entryId }
        val json = gson.toJson(entries)
        prefs.edit().putString("entries", json).apply()
    }
    
    fun saveSettings(settings: HydrationSettings) {
        val json = gson.toJson(settings)
        prefs.edit().putString("settings", json).apply()
    }
    
    fun loadSettings(): HydrationSettings {
        val json = prefs.getString("settings", null) ?: return HydrationSettings()
        return gson.fromJson(json, HydrationSettings::class.java) ?: HydrationSettings()
    }
    
    fun getProgressPercentage(): Int {
        val settings = loadSettings()
        val todayTotal = getTodayTotal()
        return ((todayTotal.toDouble() / settings.dailyGoal) * 100).toInt().coerceAtMost(100)
    }
    
    fun getRemainingAmount(): Int {
        val settings = loadSettings()
        val todayTotal = getTodayTotal()
        return (settings.dailyGoal - todayTotal).coerceAtLeast(0)
    }
}