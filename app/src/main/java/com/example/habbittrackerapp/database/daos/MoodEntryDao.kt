package com.example.habbittrackerapp.database.daos

import androidx.room.*
import com.example.habbittrackerapp.database.entities.MoodEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MoodEntryDao {
    @Query("SELECT * FROM mood_entries WHERE userEmail = :user ORDER BY date DESC, timeMillis DESC")
    fun observeAll(user: String): Flow<List<MoodEntryEntity>>

    @Query("SELECT * FROM mood_entries WHERE userEmail = :user ORDER BY date DESC, timeMillis DESC")
    suspend fun getAll(user: String): List<MoodEntryEntity>

    @Query("SELECT * FROM mood_entries WHERE userEmail = :user AND date = :date ORDER BY timeMillis DESC")
    suspend fun getByDate(user: String, date: String): List<MoodEntryEntity>

    @Upsert
    suspend fun upsert(entity: MoodEntryEntity)

    @Upsert
    suspend fun upsertAll(entities: List<MoodEntryEntity>)

    @Query("DELETE FROM mood_entries WHERE id = :id AND userEmail = :user")
    suspend fun deleteById(id: String, user: String)
}
