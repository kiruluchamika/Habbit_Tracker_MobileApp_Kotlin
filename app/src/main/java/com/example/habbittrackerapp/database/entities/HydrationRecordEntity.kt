package com.example.habbittrackerapp.database.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "hydration_records",
    indices = [Index(value = ["userEmail"]), Index(value = ["date"])]
)
data class HydrationRecordEntity(
    @PrimaryKey val id: String,
    val userEmail: String,
    val amount: Int,
    val timestamp: Long,
    val date: String
)
