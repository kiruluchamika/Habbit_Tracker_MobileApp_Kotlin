package com.example.habbittrackerapp.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.*

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("digicare_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    companion object {
        private const val KEY_HABITS_JSON = "prefs_habits_json"
        private const val KEY_LAST_OPEN_DATE = "prefs_last_open_date" // yyyy-MM-dd
    }

    // ----- Habits list -----
    fun loadHabits(): MutableList<Habit> {
        val json = sp.getString(KEY_HABITS_JSON, null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<Habit>>() {}.type
        return gson.fromJson(json, type)
    }

    fun saveHabits(list: List<Habit>) {
        sp.edit().putString(KEY_HABITS_JSON, gson.toJson(list)).apply()
    }

    // ----- Day tracking -----
    fun todayString(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    fun getLastOpenDate(): String? = sp.getString(KEY_LAST_OPEN_DATE, null)
    fun setLastOpenDate(date: String = todayString()) {
        sp.edit().putString(KEY_LAST_OPEN_DATE, date).apply()
    }
}
