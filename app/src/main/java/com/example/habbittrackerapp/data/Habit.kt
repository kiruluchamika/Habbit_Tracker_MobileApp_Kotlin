package com.example.habbittrackerapp.data

data class Habit(
    val id: String,              // UUID
    var title: String,
    var order: Int = 0,          // for drag-to-reorder
    var target: Int? = null,     // e.g., 2 (times/day); null = simple checkbox habit
    var countToday: Int = 0,     // increments toward target
    var doneToday: Boolean = false,

    // streaks
    var streak: Int = 0,
    var longestStreak: Int = 0,
    var lastCompletionDate: String? = null,   // yyyy-MM-dd of last day completed

    // Streak Freeze: number of 1-day passes available
    var freezePasses: Int = 1,  // give 1 by default; you can replenish weekly
)
