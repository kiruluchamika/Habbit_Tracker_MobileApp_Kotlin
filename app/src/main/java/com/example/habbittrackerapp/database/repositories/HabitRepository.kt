package com.example.habbittrackerapp.database.repositories

import android.content.Context
import com.example.habbittrackerapp.data.Habit
import com.example.habbittrackerapp.data.Prefs
import com.example.habbittrackerapp.database.AppDatabase
import com.example.habbittrackerapp.database.mappers.toEntity
import com.example.habbittrackerapp.database.mappers.toModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class HabitRepository(private val context: Context) {
    private val db = AppDatabase.get(context)
    private val dao = db.habitDao()
    private val prefs = Prefs(context)
    private val flag = context.getSharedPreferences("db_flags", Context.MODE_PRIVATE)

    fun observe(): Flow<List<Habit>> =
        dao.observeAll(currentUser()).map { it.map { e -> e.toModel() } }

    suspend fun getAll(): List<Habit> {
        ensureSeeded()
        return dao.getAll(currentUser()).map { it.toModel() }
    }

    suspend fun upsert(habit: Habit) {
        dao.upsert(habit.toEntity(currentUser()))
        mirrorPrefs()
    }

    suspend fun upsertAll(list: List<Habit>) {
        dao.upsertAll(list.map { it.toEntity(currentUser()) })
        mirrorPrefs()
    }

    suspend fun delete(habit: Habit) {
        dao.delete(habit.toEntity(currentUser()))
        mirrorPrefs()
    }

    private suspend fun ensureSeeded() {
        val seeded = flag.getBoolean("habits_seeded", false)
        if (seeded) return
        val empty = dao.getAll(currentUser()).isEmpty()
        if (empty) {
            val fromPrefs = prefs.loadHabits()
            if (fromPrefs.isNotEmpty()) dao.upsertAll(fromPrefs.map { it.toEntity(currentUser()) })
        }
        flag.edit().putBoolean("habits_seeded", true).apply()
    }

    private suspend fun mirrorPrefs() {
        val snapshot = dao.getAll(currentUser()).map { it.toModel() }
        prefs.saveHabits(snapshot)
    }

    private fun currentUser(): String =
        com.example.habbittrackerapp.database.SessionManager(context).currentUserEmail()
            ?: "guest@local"
}
