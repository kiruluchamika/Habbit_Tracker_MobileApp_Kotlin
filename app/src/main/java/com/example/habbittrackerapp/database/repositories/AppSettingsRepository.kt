package com.example.habbittrackerapp.database.repositories

import android.content.Context
import com.example.habbittrackerapp.data.AppSettings
import com.example.habbittrackerapp.data.SettingsStore
import com.example.habbittrackerapp.database.AppDatabase
import com.example.habbittrackerapp.database.entities.AppSettingsEntity
import com.google.gson.Gson

class AppSettingsRepository(private val context: Context) {
    private val db = AppDatabase.get(context)
    private val dao = db.appSettingsDao()
    private val gson = Gson()

    suspend fun get(userEmail: String): AppSettings {
        val entity = dao.get(userEmail)
        return if (entity != null) {
            gson.fromJson(entity.json, AppSettings::class.java)
        } else {
            AppSettings() // default
        }
    }

    suspend fun save(userEmail: String, settings: AppSettings) {
        val entity = AppSettingsEntity(userEmail, gson.toJson(settings))
        dao.upsert(entity)
        // Mirror to SharedPreferences for the current user
        val store = SettingsStore(context)
        store.saveSettings(settings)
    }
}
