package com.example.habbittrackerapp.data

import java.util.*

data class EventReminder(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val emoji: String = "📅",
    val date: Long, // Event date in milliseconds
    val time: String, // Format: "14:30"
    val notificationSettings: List<NotificationTiming> = listOf(NotificationTiming.ONE_DAY),
    val isRepeating: Boolean = false,
    val repeatType: RepeatType = RepeatType.NONE,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class WeeklyPlannerSlot(
    val id: String = UUID.randomUUID().toString(),
    val dayOfWeek: Int, // 1=Sunday, 2=Monday, 3=Tuesday, 4=Wednesday, 5=Thursday, 6=Friday, 7=Saturday (matches Calendar.DAY_OF_WEEK)
    val startTime: String, // Format: "14:00"
    val endTime: String, // Format: "14:30"
    val title: String,
    val description: String = "",
    val emoji: String = "⏰",
    val category: SlotCategory = SlotCategory.PERSONAL,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

enum class NotificationTiming(val displayName: String, val minutesBefore: Long) {
    ONE_DAY("1 day before", 24 * 60),
    TWELVE_HOURS("12 hours before", 12 * 60),
    SIX_HOURS("6 hours before", 6 * 60),
    THREE_HOURS("3 hours before", 3 * 60),
    ONE_HOUR("1 hour before", 60),
    THIRTY_MINUTES("30 minutes before", 30),
    FIFTEEN_MINUTES("15 minutes before", 15),
    FIVE_MINUTES("5 minutes before", 5),
    AT_EVENT_TIME("At event time", 0)
}

enum class RepeatType(val displayName: String) {
    NONE("No repeat"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

enum class SlotCategory(val displayName: String, val color: String) {
    WORK("Work", "#2196F3"),
    STUDY("Study", "#FF9800"),
    HEALTH("Health", "#4CAF50"),
    PERSONAL("Personal", "#9C27B0"),
    SOCIAL("Social", "#E91E63"),
    OTHER("Other", "#607D8B")
}