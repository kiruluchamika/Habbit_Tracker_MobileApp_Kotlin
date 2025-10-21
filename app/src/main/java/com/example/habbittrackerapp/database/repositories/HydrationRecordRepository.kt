package com.example.habbittrackerapp.database.repositories

import android.content.Context
import com.example.habbittrackerapp.data.HydrationEntry
import com.example.habbittrackerapp.data.HydrationStore
import com.example.habbittrackerapp.database.AppDatabase
import com.example.habbittrackerapp.database.mappers.toEntity
import com.example.habbittrackerapp.database.mappers.toModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.*

class HydrationRecordRepository(private val context: Context) {
    private val db = AppDatabase.get(context)
    private val dao = db.hydrationRecordDao()
    private val store = HydrationStore(context)
    private val flag = context.getSharedPreferences("db_flags", Context.MODE_PRIVATE)

    fun observeToday(): Flow<List<HydrationEntry>> {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        return dao.observeByDate(currentUser(), today).map { it.map { e -> e.toModel() } }
    }

    suspend fun getToday(): List<HydrationEntry> {
        ensureSeeded()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        return dao.getByDate(currentUser(), today).map { it.toModel() }
    }

    suspend fun add(entry: HydrationEntry) {
        dao.upsert(entry.toEntity(currentUser()))
        mirrorPrefs()
    }

    suspend fun addAll(entries: List<HydrationEntry>) {
        dao.upsertAll(entries.map { it.toEntity(currentUser()) })
        mirrorPrefs()
    }

    suspend fun deleteById(id: String) {
        dao.deleteById(id, currentUser())
        mirrorPrefs()
    }

    private suspend fun ensureSeeded() {
        val seeded = flag.getBoolean("hydration_seeded", false)
        if (seeded) return
        val any = dao.getAll(currentUser()).isNotEmpty()
        if (!any) {
            val fromPrefs = store.loadEntries()
            if (fromPrefs.isNotEmpty()) dao.upsertAll(fromPrefs.map { it.toEntity(currentUser()) })
        }
        flag.edit().putBoolean("hydration_seeded", true).apply()
    }

    private suspend fun mirrorPrefs() {
        val all = db.hydrationRecordDao().getAll(currentUser()).map { it.toModel() }
        val prefs = context.getSharedPreferences("hydration", Context.MODE_PRIVATE)
        prefs.edit().putString("entries", com.google.gson.Gson().toJson(all)).apply()
    }

    private fun currentUser(): String =
        com.example.habbittrackerapp.database.SessionManager(context).currentUserEmail()
            ?: "guest@local"
}
