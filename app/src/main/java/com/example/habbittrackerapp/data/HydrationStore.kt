package com.example.habbittrackerapp.data

import android.content.Context
import com.google.gson.Gson
import java.text.SimpleDateFormat
import java.util.*

class HydrationStore(ctx: Context) {
    private val sp = ctx.getSharedPreferences("digicare_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    companion object {
        private const val KEY_HYDRATION = "prefs_hydration_json"
    }

    // --- Dates ---
    fun dayKey(millis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(millis))

    fun load(): HydrationState {
        val json = sp.getString(KEY_HYDRATION, null) ?: return HydrationState()
        return try { gson.fromJson(json, HydrationState::class.java) } catch (_: Exception) { HydrationState() }
    }
    fun save(s: HydrationState) {
        sp.edit().putString(KEY_HYDRATION, gson.toJson(s)).apply()
    }

    // --- Daily rollover (called on open and before scheduling) ---
    fun ensureToday(state: HydrationState): HydrationState {
        val today = dayKey()
        if (state.lastOpenDate == null) state.lastOpenDate = today
        if (state.lastOpenDate != today) {
            // update streak on rollover
            if (state.drankTodayMl >= state.goalMl) {
                state.streak += 1
                if (state.streak > state.longestStreak) state.longestStreak = state.streak
            } else {
                state.streak = 0
            }
            state.entries.clear()
            state.drankTodayMl = 0
            state.lastOpenDate = today
        }
        return state
    }
}
