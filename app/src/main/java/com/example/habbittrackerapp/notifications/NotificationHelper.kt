package com.example.habbittrackerapp.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.habbittrackerapp.MainActivity
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.EventReminder
import com.example.habbittrackerapp.data.WeeklyPlannerSlot
import java.text.SimpleDateFormat
import java.util.*

class NotificationHelper(private val context: Context) {
    
    companion object {
        // Notification Channels
        const val CHANNEL_HYDRATION = "hydration_reminders"
        const val CHANNEL_HABITS = "habit_reminders"
        const val CHANNEL_EVENTS = "event_reminders"
        const val CHANNEL_WEEKLY = "weekly_planner"
        const val CHANNEL_GENERAL = "general_notifications"
        
        // Notification IDs
        const val NOTIFICATION_HYDRATION = 1001
        const val NOTIFICATION_HABIT_BASE = 2000
        const val NOTIFICATION_EVENT_BASE = 3000
        const val NOTIFICATION_WEEKLY_BASE = 4000
        const val NOTIFICATION_GENERAL = 5000
    }
    
    private val notificationManager = NotificationManagerCompat.from(context)
    private val settingsStore = com.example.habbittrackerapp.data.SettingsStore(context)
    
    init {
        createNotificationChannels()
    }
    
    private fun getNotificationSettings(): com.example.habbittrackerapp.data.AppSettings {
        return settingsStore.loadSettings()
    }
    
    private fun createNotificationBuilder(channelId: String): NotificationCompat.Builder {
        val settings = getNotificationSettings()
        val builder = NotificationCompat.Builder(context, channelId)
        
        // Apply sound and vibrate settings
        if (settings.notificationSound) {
            builder.setDefaults(NotificationCompat.DEFAULT_SOUND)
        }
        
        if (settings.notificationVibrate) {
            builder.setVibrate(longArrayOf(0, 500, 200, 500))
        }
        
        return builder
    }
    
    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_HYDRATION,
                    "💧 Hydration Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Reminders to stay hydrated throughout the day"
                    enableVibration(true)
                    setShowBadge(true)
                },
                
                NotificationChannel(
                    CHANNEL_HABITS,
                    "🎯 Habit Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Daily habit tracking reminders"
                    enableVibration(true)
                    setShowBadge(true)
                },
                
                NotificationChannel(
                    CHANNEL_EVENTS,
                    "📅 Event Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Important event and appointment reminders"
                    enableVibration(true)
                    setShowBadge(true)
                },
                
                NotificationChannel(
                    CHANNEL_WEEKLY,
                    "📋 Weekly Planner",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Weekly schedule and planning notifications"
                    enableVibration(true)
                    setShowBadge(true)
                },
                
                NotificationChannel(
                    CHANNEL_GENERAL,
                    "🔔 General",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "General app notifications"
                    enableVibration(true)
                    setShowBadge(true)
                }
            )
            
            channels.forEach { channel ->
                notificationManager.createNotificationChannel(channel)
            }
        }
    }
    
    fun sendHydrationReminder(glassesConsumed: Int, dailyGoal: Int) {
        val remaining = maxOf(0, dailyGoal - glassesConsumed)
        val progress = ((glassesConsumed.toFloat() / dailyGoal) * 100).toInt()
        
        val title = when {
            remaining == 0 -> "🎉 Daily Goal Achieved!"
            remaining <= 2 -> "💧 Almost There!"
            else -> "💧 Time to Hydrate!"
        }
        
        val message = when {
            remaining == 0 -> "Congratulations! You've reached your daily hydration goal of $dailyGoal glasses!"
            remaining == 1 -> "Just 1 more glass to reach your daily goal!"
            else -> "$remaining glasses remaining to reach your daily goal of $dailyGoal"
        }
        
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "hydration")
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = createNotificationBuilder(CHANNEL_HYDRATION)
            .setSmallIcon(R.drawable.ic_hydration)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setProgress(dailyGoal, glassesConsumed, false)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        
        notificationManager.notify(NOTIFICATION_HYDRATION, notification)
    }
    
    fun sendEventReminder(event: EventReminder) {
        // Calculate the actual event date and time
        val eventCalendar = java.util.Calendar.getInstance().apply {
            timeInMillis = event.date
            val timeParts = event.time.split(":")
            set(java.util.Calendar.HOUR_OF_DAY, timeParts[0].toInt())
            set(java.util.Calendar.MINUTE, timeParts[1].toInt())
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        
        val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
        val formattedDate = dateFormat.format(eventCalendar.time)
        
        val title = "${event.emoji} ${event.title}"
        
        // Calculate time until event
        val now = System.currentTimeMillis()
        val minutesUntil = ((eventCalendar.timeInMillis - now) / (1000 * 60)).toInt()
        
        val timeUntilText = when {
            minutesUntil < 0 -> "Event has started!"
            minutesUntil < 60 -> "In $minutesUntil minutes"
            minutesUntil < 1440 -> "In ${minutesUntil / 60} hours"
            else -> "In ${minutesUntil / 1440} days"
        }
        
        val repeatText = if (event.isRepeating) " • Repeats ${event.repeatType.displayName}" else ""
        
        val message = buildString {
            append("⏰ $timeUntilText$repeatText\n")
            append("📅 $formattedDate")
            if (event.description.isNotBlank()) {
                append("\n${event.description}")
            }
        }
        
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "reminders")
            putExtra("event_id", event.id)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context, event.id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = createNotificationBuilder(CHANNEL_EVENTS)
            .setSmallIcon(R.drawable.ic_calendar)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .build()
        
        notificationManager.notify(NOTIFICATION_EVENT_BASE + event.id.hashCode(), notification)
    }
    
    fun sendWeeklyPlannerReminder(slot: WeeklyPlannerSlot, isBefore: Boolean = true) {
        val dayNames = arrayOf("", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
        val dayName = dayNames[slot.dayOfWeek]
        
        val title = if (isBefore) {
            "${slot.emoji} Starting in 15 minutes!"
        } else {
            "${slot.emoji} It's time to start!"
        }
        val subtitle = slot.title
        
        // Calculate the actual start time for this week
        val calendar = java.util.Calendar.getInstance()
        val currentDayOfWeek = calendar.get(java.util.Calendar.DAY_OF_WEEK)
        var daysUntil = slot.dayOfWeek - currentDayOfWeek
        if (daysUntil < 0) daysUntil += 7
        
        val startTimeCalendar = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_YEAR, daysUntil)
            val timeParts = slot.startTime.split(":")
            set(java.util.Calendar.HOUR_OF_DAY, timeParts[0].toInt())
            set(java.util.Calendar.MINUTE, timeParts[1].toInt())
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        
        val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
        val formattedStartTime = dateFormat.format(startTimeCalendar.time)
        
        val message = buildString {
            append("📅 $dayName ${slot.startTime}-${slot.endTime}\n")
            append("⏰ $formattedStartTime\n")
            append("🏷️ ${slot.category.displayName}")
            if (slot.description.isNotBlank()) {
                append("\n${slot.description}")
            }
        }
        
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "weekly_planner")
            putExtra("slot_id", slot.id)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context, slot.id.hashCode() + if (isBefore) 0 else 1, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = createNotificationBuilder(CHANNEL_WEEKLY)
            .setSmallIcon(R.drawable.ic_calendar)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSubText(slot.category.displayName)
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText(message)
                .setBigContentTitle(title)
                .setSummaryText(subtitle))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        
        notificationManager.notify(NOTIFICATION_WEEKLY_BASE + slot.id.hashCode() + if (isBefore) 0 else 1, notification)
    }
    
    fun sendHabitReminder(habitName: String, habitEmoji: String = "🎯") {
        val title = "$habitEmoji Time for $habitName!"
        val message = "Don't forget to track your progress today. Keep building great habits!"
        
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "habits")
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context, habitName.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = createNotificationBuilder(CHANNEL_HABITS)
            .setSmallIcon(R.drawable.ic_habits)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        
        notificationManager.notify(NOTIFICATION_HABIT_BASE + habitName.hashCode(), notification)
    }
    
    fun sendTestNotification() {
        val title = "🎉 Notifications Working!"
        val message = "Great! Your notifications are set up correctly. You'll receive reminders for hydration, habits, and events."
        
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = createNotificationBuilder(CHANNEL_GENERAL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        
        notificationManager.notify(NOTIFICATION_GENERAL, notification)
    }
    
    fun cancelNotification(notificationId: Int) {
        notificationManager.cancel(notificationId)
    }
    
    fun cancelAllNotifications() {
        notificationManager.cancelAll()
    }
    
    fun hasNotificationPermission(): Boolean {
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}