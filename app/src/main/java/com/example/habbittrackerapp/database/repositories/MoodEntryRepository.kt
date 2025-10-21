package com.example.habbittrackerapp.database.repositories

import android.content.Context
import com.example.habbittrackerapp.data.MoodEntry
import com.example.habbittrackerapp.data.MoodStore
import com.example.habbittrackerapp.database.AppDatabase
import com.example.habbittrackerapp.database.mappers.toEntity
import com.example.habbittrackerapp.database.mappers.toModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MoodEntryRepository(private val context: Context) {
    private val db = AppDatabase.get(context)
    private val dao = db.moodEntryDao()
    private val store = MoodStore(context)
    private val flag = context.getSharedPreferences("db_flags", Context.MODE_PRIVATE)

    fun observeAll(): Flow<List<MoodEntry>> =
        dao.observeAll(currentUser()).map { it.map { e -> e.toModel() } }

    suspend fun getAll(): List<MoodEntry> {
        ensureSeeded()
        return dao.getAll(currentUser()).map { it.toModel() }
    }

    suspend fun upsert(entry: MoodEntry) {
        dao.upsert(entry.toEntity(currentUser()))
        mirrorPrefs()
    }

    suspend fun upsertAll(list: List<MoodEntry>) {
        dao.upsertAll(list.map { it.toEntity(currentUser()) })
        mirrorPrefs()
    }

    suspend fun deleteById(id: String) {
        dao.deleteById(id, currentUser())
        mirrorPrefs()
    }

    private suspend fun ensureSeeded() {
        val seeded = flag.getBoolean("moods_seeded", false)
        if (seeded) return
        val any = dao.getAll(currentUser()).isNotEmpty()
        if (!any) {
            val fromPrefs = store.load()
            if (fromPrefs.isNotEmpty()) dao.upsertAll(fromPrefs.map { it.toEntity(currentUser()) })
        }
        flag.edit().putBoolean("moods_seeded", true).apply()
    }

    private suspend fun mirrorPrefs() {
        val snapshot = dao.getAll(currentUser()).map { it.toModel() }
        store.save(snapshot)
    }

    private fun currentUser(): String =
        com.example.habbittrackerapp.database.SessionManager(context).currentUserEmail()
            ?: "guest@local"
}
