package com.example.habbittrackerapp.database.daos

import androidx.room.*
import com.example.habbittrackerapp.database.entities.HydrationRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HydrationRecordDao {
    @Query("SELECT * FROM hydration_records WHERE userEmail = :user AND date = :date ORDER BY timestamp DESC")
    fun observeByDate(user: String, date: String): Flow<List<HydrationRecordEntity>>

    @Query("SELECT * FROM hydration_records WHERE userEmail = :user AND date = :date ORDER BY timestamp DESC")
    suspend fun getByDate(user: String, date: String): List<HydrationRecordEntity>

    @Query("SELECT * FROM hydration_records WHERE userEmail = :user ORDER BY timestamp DESC")
    suspend fun getAll(user: String): List<HydrationRecordEntity>

    @Upsert
    suspend fun upsert(entity: HydrationRecordEntity)

    @Upsert
    suspend fun upsertAll(entities: List<HydrationRecordEntity>)

    @Query("DELETE FROM hydration_records WHERE id = :id AND userEmail = :user")
    suspend fun deleteById(id: String, user: String)
}
