package com.example.habbittrackerapp.database.daos

import androidx.room.*
import com.example.habbittrackerapp.database.entities.AppSettingsEntity

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE userEmail = :user LIMIT 1")
    suspend fun get(user: String): AppSettingsEntity?

    @Upsert
    suspend fun upsert(entity: AppSettingsEntity)
}
