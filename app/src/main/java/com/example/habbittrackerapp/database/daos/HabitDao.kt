package com.example.habbittrackerapp.database.daos

import androidx.room.*
import com.example.habbittrackerapp.database.entities.HabitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE userEmail = :user ORDER BY sortOrder ASC")
    fun observeAll(user: String): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE userEmail = :user ORDER BY sortOrder ASC")
    suspend fun getAll(user: String): List<HabitEntity>

    @Upsert
    suspend fun upsert(entity: HabitEntity)

    @Upsert
    suspend fun upsertAll(entities: List<HabitEntity>)

    @Delete
    suspend fun delete(entity: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id AND userEmail = :user")
    suspend fun deleteById(id: String, user: String)
}
