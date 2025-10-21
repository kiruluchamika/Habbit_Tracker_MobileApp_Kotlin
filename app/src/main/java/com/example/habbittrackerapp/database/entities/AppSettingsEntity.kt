package com.example.habbittrackerapp.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val userEmail: String,
    val json: String // store full AppSettings JSON snapshot per user
)
