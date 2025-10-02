package com.example.habbittrackerapp.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.*

class MoodStore(ctx: Context) {
    private val sp = ctx.getSharedPreferences("digicare_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    companion object {
        private const val KEY_MOODS_JSON = "prefs_moods_json"
        private const val KEY_MOOD_SETTINGS = "prefs_mood_settings" // JSON (see below)
    }

    // -------- Date helpers --------
    fun dayKey(millis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(millis))

    fun weekRange(now: Long = System.currentTimeMillis()): Pair<String, String> {
        val cal = Calendar.getInstance().apply { timeInMillis = now; firstDayOfWeek = Calendar.MONDAY }
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        val start = dayKey(cal.timeInMillis)
        cal.add(Calendar.DAY_OF_YEAR, 6)
        val end = dayKey(cal.timeInMillis)
        return start to end
    }

    // -------- CRUD --------
    fun load(): MutableList<MoodEntry> {
        val json = sp.getString(KEY_MOODS_JSON, null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<MoodEntry>>() {}.type
        return gson.fromJson(json, type)
    }

    fun save(list: List<MoodEntry>) {
        sp.edit().putString(KEY_MOODS_JSON, gson.toJson(list)).apply()
    }

    fun add(entry: MoodEntry, singleEntryPerDay: Boolean): MutableList<MoodEntry> {
        val all = load()
        if (singleEntryPerDay) {
            // keep newest for that date
            val idx = all.indexOfFirst { it.date == entry.date }
            if (idx >= 0) all.removeAt(idx)
        }
        all.add(0, entry) // newest first
        save(all)
        return all
    }

    fun update(id: String, change: (MoodEntry) -> Unit): MoodEntry? {
        val all = load()
        val idx = all.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val e = all[idx]
            change(e)
            save(all)
            return e
        }
        return null
    }

    fun delete(id: String): MoodEntry? {
        val all = load()
        val idx = all.indexOfFirst { it.id == id }
        val removed = if (idx >= 0) all.removeAt(idx) else null
        if (removed != null) save(all)
        return removed
    }

    // -------- Settings (simple JSON map) --------
    data class MoodSettings(
        var singleEntryPerDay: Boolean = true,
        var privateMode: Boolean = false,
        var blurOnLock: Boolean = false,
        var weeklyGoalDays: Int = 5,
        var keepMonths: Int = 12,
        var quickTags: MutableList<String> =
            mutableListOf("Work", "Study", "Family", "Health", "Social"),
        var last3Emojis: MutableList<String> = mutableListOf("🙂","😃","🤩"),
        var lastFilterTag: String? = null,
        var lastFilterScore: Int? = null,
        var lastFilterText: String? = null
    )

    fun loadSettings(): MoodSettings {
        val json = sp.getString(KEY_MOOD_SETTINGS, null) ?: return MoodSettings()
        return gson.fromJson(json, MoodSettings::class.java)
    }

    fun saveSettings(s: MoodSettings) {
        sp.edit().putString(KEY_MOOD_SETTINGS, gson.toJson(s)).apply()
    }

    // -------- Stats --------
    fun emojiToScore(emoji: String): Int = when (emoji) {
        "😢" -> 1; "😕" -> 2; "🙂" -> 3; "😃" -> 4; "🤩" -> 5
        else -> 3
    }

    fun scoreToEmoji(score: Int): String = when (score) {
        1 -> "😢"; 2 -> "😕"; 3 -> "🙂"; 4 -> "😃"; else -> "🤩"
    }

    /** Map date -> daily average (if multiple entries per day). */
    fun dailyAverages(entries: List<MoodEntry>): Map<String, Double> {
        if (entries.isEmpty()) return emptyMap()
        val byDate = entries.groupBy { it.date }
        return byDate.mapValues { (_, list) -> list.map { it.score }.average() }
    }

    /** Smart weekly avg: average per day, then average days in range. */
    fun weeklyAverageSmart(entries: List<MoodEntry>): Double {
        val m = dailyAverages(entries)
        return if (m.isEmpty()) 0.0 else m.values.average()
    }

    fun entriesForWeek(all: List<MoodEntry>, start: String, end: String): List<MoodEntry> =
        all.filter { it.date >= start && it.date <= end }
    
    // -------- Summary helpers --------
    fun getTodayMood(): MoodEntry? {
        val todayKey = dayKey()
        return load().firstOrNull { it.date == todayKey }
    }
    
    fun getThisWeekEntries(): List<MoodEntry> {
        val (start, end) = weekRange()
        return entriesForWeek(load(), start, end)
    }
}
