package com.example.habbittrackerapp.data

data class Habit(
    val id: String,            // UUID
    var title: String,
    var target: Int? = null,   // optional per-day target (for now we just display it)
    var doneToday: Boolean = false,
    var lastUpdated: Long = 0L // millis when last toggled (not strictly needed, but handy)
)
