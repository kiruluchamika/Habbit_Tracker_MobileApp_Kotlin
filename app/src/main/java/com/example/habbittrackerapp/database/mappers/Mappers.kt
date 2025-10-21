package com.example.habbittrackerapp.database.mappers

import com.example.habbittrackerapp.data.Habit
import com.example.habbittrackerapp.data.HydrationEntry
import com.example.habbittrackerapp.data.MoodEntry
import com.example.habbittrackerapp.database.entities.HabitEntity
import com.example.habbittrackerapp.database.entities.HydrationRecordEntity
import com.example.habbittrackerapp.database.entities.MoodEntryEntity

fun Habit.toEntity(userEmail: String): HabitEntity = HabitEntity(
    id = id,
    userEmail = userEmail,
    title = title,
    sortOrder = order,
    target = target,
    countToday = countToday,
    doneToday = doneToday,
    streak = streak,
    longestStreak = longestStreak,
    lastCompletionDate = lastCompletionDate,
    freezePasses = freezePasses
)

fun HabitEntity.toModel(): Habit = Habit(
    id = id,
    title = title,
    order = sortOrder,
    target = target,
    countToday = countToday,
    doneToday = doneToday,
    streak = streak,
    longestStreak = longestStreak,
    lastCompletionDate = lastCompletionDate,
    freezePasses = freezePasses
)

fun HydrationEntry.toEntity(userEmail: String): HydrationRecordEntity = HydrationRecordEntity(
    id = id,
    userEmail = userEmail,
    amount = amount,
    timestamp = timestamp,
    date = date
)

fun HydrationRecordEntity.toModel(): HydrationEntry = HydrationEntry(
    id = id,
    amount = amount,
    timestamp = timestamp,
    date = date
)

fun MoodEntry.toEntity(userEmail: String): MoodEntryEntity = MoodEntryEntity(
    id = id,
    userEmail = userEmail,
    date = date,
    emoji = emoji,
    score = score,
    note = note,
    timeMillis = timeMillis,
    tags = tags,
    period = period.name,
    source = source
)

fun MoodEntryEntity.toModel(): MoodEntry = MoodEntry(
    id = id,
    date = date,
    emoji = emoji,
    score = score,
    note = note,
    timeMillis = timeMillis,
    tags = tags ?: emptyList(),
    period = runCatching { com.example.habbittrackerapp.data.Period.valueOf(period ?: "AUTO") }.getOrDefault(com.example.habbittrackerapp.data.Period.AUTO),
    source = source
)
