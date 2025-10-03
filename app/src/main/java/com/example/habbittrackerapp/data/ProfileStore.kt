package com.example.habbittrackerapp.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class ProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences("user_profile", Context.MODE_PRIVATE)
    private val gson = Gson()
    
    fun saveProfile(profile: UserProfile) {
        val json = gson.toJson(profile)
        prefs.edit().putString("profile_data", json).apply()
    }
    
    fun loadProfile(): UserProfile {
        val json = prefs.getString("profile_data", null)
        return if (json != null) {
            try {
                gson.fromJson(json, UserProfile::class.java)
            } catch (e: Exception) {
                UserProfile()
            }
        } else {
            UserProfile()
        }
    }
    
    fun updateProfileImage(imagePath: String) {
        val profile = loadProfile()
        saveProfile(profile.copy(profileImagePath = imagePath))
    }
}

