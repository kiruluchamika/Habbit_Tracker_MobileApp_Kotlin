package com.example.habbittrackerapp.data

data class MoodEntry(
    val id: String,                     // UUID
    var date: String,                   // yyyy-MM-dd
    var emoji: String,                  // e.g., "🙂"
    var score: Int,                     // 1..5
    var note: String? = null,
    var timeMillis: Long = System.currentTimeMillis(),
    var tags: List<String> = emptyList(),
    var period: Period = Period.AUTO,
    var source: String? = null          // "relog","hydration","habits100"...
)

enum class Period { MORNING, AFTERNOON, EVENING, AUTO }
