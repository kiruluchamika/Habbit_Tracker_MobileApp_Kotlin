package com.example.habbittrackerapp.database.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "mood_entries",
    indices = [Index(value = ["userEmail"]), Index(value = ["date"])]
)
data class MoodEntryEntity(
    @PrimaryKey val id: String,
    val userEmail: String,
    val date: String,
    val emoji: String,
    val score: Int,
    val note: String?,
    val timeMillis: Long,
    val tags: List<String>?,
    val period: String?,
    val source: String?
)
