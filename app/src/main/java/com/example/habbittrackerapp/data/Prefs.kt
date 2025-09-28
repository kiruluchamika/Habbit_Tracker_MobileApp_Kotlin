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
        private const val KEY_XP_TOTAL = "prefs_xp_total"
        private const val KEY_FREEZE_WEEK = "prefs_freeze_week"       // yyyy-ww (ISO-ish)
    }

    // region Dates
    fun todayString(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    fun yesterdayString(): String {
        val c = Calendar.getInstance(); c.add(Calendar.DATE, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(c.time)
    }
    fun currentWeekKey(): String = SimpleDateFormat("yyyy-ww", Locale.getDefault()).format(Date())
    // endregion

    // region Habits CRUD
    fun loadHabits(): MutableList<Habit> {
        val json = sp.getString(KEY_HABITS_JSON, null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<Habit>>() {}.type
        return gson.fromJson(json, type)
    }
    fun saveHabits(list: List<Habit>) {
        sp.edit().putString(KEY_HABITS_JSON, gson.toJson(list)).apply()
    }
    // endregion

    // region Day tracking
    fun getLastOpenDate(): String? = sp.getString(KEY_LAST_OPEN_DATE, null)
    fun setLastOpenDate(date: String = todayString()) {
        sp.edit().putString(KEY_LAST_OPEN_DATE, date).apply()
    }
    // endregion

    // region XP & Levels
    fun addXp(points: Int) {
        val cur = sp.getInt(KEY_XP_TOTAL, 0)
        sp.edit().putInt(KEY_XP_TOTAL, cur + points).apply()
    }
    fun getXp(): Int = sp.getInt(KEY_XP_TOTAL, 0)
    fun currentLevel(): Pair<Int, Int> {
        // Simple curve: Level up every 100 XP
        val xp = getXp()
        val level = (xp / 100) + 1
        val into = xp % 100
        return level to into
    }
    // endregion

    // region Freeze passes weekly refresh
    fun ensureWeeklyFreeze(list: MutableList<Habit>) {
        val week = currentWeekKey()
        val saved = sp.getString(KEY_FREEZE_WEEK, null)
        if (saved != week) {
            // Give 1 pass per habit at start of each week
            list.forEach { if (it.freezePasses < 1) it.freezePasses = 1 }
            sp.edit().putString(KEY_FREEZE_WEEK, week).apply()
            saveHabits(list)
        }
    }
    // endregion
}
