package com.example.habbittrackerapp.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "habits",
    indices = [Index(value = ["userEmail"]), Index(value = ["title"])]
)
data class HabitEntity(
    @PrimaryKey val id: String,
    val userEmail: String,
    val title: String,
    @ColumnInfo(name = "sortOrder") val sortOrder: Int = 0,
    val target: Int? = null,
    val countToday: Int = 0,
    val doneToday: Boolean = false,
    val streak: Int = 0,
    val longestStreak: Int = 0,
    val lastCompletionDate: String? = null,
    val freezePasses: Int = 1
)
