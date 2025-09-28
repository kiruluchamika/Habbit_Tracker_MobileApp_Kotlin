package com.example.habbittrackerapp.data

data class DrinkEntry(
    val timeMillis: Long,
    var amountMl: Int
)

data class HydrationState(
    var goalMl: Int = 2000,
    var drankTodayMl: Int = 0,
    var entries: MutableList<DrinkEntry> = mutableListOf(),

    var lastOpenDate: String? = null,
    var streak: Int = 0,
    var longestStreak: Int = 0,

    var reminderEnabled: Boolean = true,
    var intervalMin: Int = 60,
    var nextAlarmAt: Long? = null,

    // UI personalization
    var presetA: Int = 150,
    var presetB: Int = 250,
    var presetC: Int = 500,
    var bottleSize: Int = 600   // “bottle mode”
)
