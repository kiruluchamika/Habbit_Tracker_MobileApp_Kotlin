package com.example.habbittrackerapp.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.habbittrackerapp.data.EventReminder
import com.example.habbittrackerapp.data.NotificationTiming
import com.example.habbittrackerapp.data.ReminderStore
import com.example.habbittrackerapp.data.WeeklyPlannerSlot
import java.text.SimpleDateFormat
import java.util.*

class ReminderScheduler(private val context: Context) {
    
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val reminderStore = ReminderStore(context)
    
    companion object {
        private const val TAG = "ReminderScheduler"
        const val EXTRA_REMINDER_TYPE = "reminder_type"
        const val EXTRA_REMINDER_ID = "reminder_id"
        const val EXTRA_TIMING_INDEX = "timing_index"
        const val TYPE_EVENT = "event"
        const val TYPE_WEEKLY = "weekly"
    }
    
    /**
     * Schedule all reminders for an event
     */
    fun scheduleEventReminder(event: EventReminder) {
        if (event.isCompleted) {
            cancelEventReminder(event.id)
            return
        }
        
        val eventCalendar = getEventDateTime(event)
        val now = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("EEE MMM dd, yyyy hh:mm a", java.util.Locale.getDefault())
        
        Log.d(TAG, "📅 Scheduling event: ${event.title}")
        Log.d(TAG, "  Event time: ${dateFormat.format(eventCalendar.time)}")
        Log.d(TAG, "  Notification timings: ${event.notificationSettings.size}")
        
        // Schedule notification for each timing setting
        event.notificationSettings.forEachIndexed { index, timing ->
            val notificationTime = Calendar.getInstance().apply {
                timeInMillis = eventCalendar.timeInMillis
                add(Calendar.MINUTE, -timing.minutesBefore.toInt())
            }
            
            // Only schedule if the notification time is in the future
            if (notificationTime.timeInMillis > now.timeInMillis) {
                scheduleExactAlarm(
                    requestCode = getEventRequestCode(event.id, index),
                    triggerTime = notificationTime.timeInMillis,
                    intent = createEventReminderIntent(event.id, index)
                )
                
                Log.d(TAG, "  ✅ Scheduled: ${timing.displayName} at ${dateFormat.format(notificationTime.time)}")
            } else {
                Log.d(TAG, "  ⏭️ Skipped: ${timing.displayName} (time already passed)")
            }
        }
        
        // If repeating, schedule the next occurrence
        if (event.isRepeating && event.repeatType != com.example.habbittrackerapp.data.RepeatType.NONE) {
            val nextOccurrence = getNextOccurrence(event)
            if (nextOccurrence != null) {
                scheduleEventReminder(nextOccurrence)
            }
        }
    }
    
    /**
     * Schedule all weekly planner slots
     */
    fun scheduleAllWeeklySlots() {
        val slots = reminderStore.getWeeklySlots()
        Log.d(TAG, "📋 Found ${slots.size} weekly slots to schedule")
        
        slots.forEach { slot ->
            if (slot.isActive) {
                Log.d(TAG, "📋 Scheduling active slot: ${slot.title} (Day: ${slot.dayOfWeek}, Time: ${slot.startTime})")
                scheduleWeeklySlot(slot)
            } else {
                Log.d(TAG, "📋 Skipping inactive slot: ${slot.title}")
            }
        }
    }
    
    /**
     * Schedule a single weekly planner slot (15 minutes before + at start time)
     */
    fun scheduleWeeklySlot(slot: WeeklyPlannerSlot) {
        if (!slot.isActive) {
            cancelWeeklySlot(slot.id)
            return
        }
        
        // Calculate next occurrence of this slot
        val nextSlotTime = getNextWeeklySlotTime(slot)
        val now = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("EEE MMM dd, yyyy hh:mm a", java.util.Locale.getDefault())
        
        Log.d(TAG, "📋 Scheduling weekly slot: ${slot.title}")
        Log.d(TAG, "  Slot day: ${slot.dayOfWeek}, Start time: ${slot.startTime}")
        Log.d(TAG, "  Next slot time: ${dateFormat.format(nextSlotTime.time)}")
        Log.d(TAG, "  Current time: ${dateFormat.format(now.time)}")
        
        // 1. Schedule notification 15 minutes before
        val notificationTimeBefore = Calendar.getInstance().apply {
            timeInMillis = nextSlotTime.timeInMillis
            add(Calendar.MINUTE, -15)
        }
        
        if (notificationTimeBefore.timeInMillis > now.timeInMillis) {
            scheduleExactAlarm(
                requestCode = getWeeklyRequestCode(slot.id, 0), // suffix 0 for "before" notification
                triggerTime = notificationTimeBefore.timeInMillis,
                intent = createWeeklyReminderIntent(slot.id, isBefore = true)
            )
            Log.d(TAG, "  ✅ Scheduled 15 min before: ${dateFormat.format(notificationTimeBefore.time)}")
        } else {
            Log.d(TAG, "  ⏭️ Skipped 15 min before (time passed)")
        }
        
        // 2. Schedule notification at exact start time
        if (nextSlotTime.timeInMillis > now.timeInMillis) {
            scheduleExactAlarm(
                requestCode = getWeeklyRequestCode(slot.id, 1), // suffix 1 for "at time" notification
                triggerTime = nextSlotTime.timeInMillis,
                intent = createWeeklyReminderIntent(slot.id, isBefore = false)
            )
            Log.d(TAG, "  ✅ Scheduled at start time: ${dateFormat.format(nextSlotTime.time)}")
        } else {
            Log.d(TAG, "  ⏭️ Skipped start time (time passed)")
        }
    }
    
    /**
     * Schedule an exact alarm with proper handling for Android 12+
     */
    private fun scheduleExactAlarm(requestCode: Int, triggerTime: Long, intent: Intent) {
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Android 12+ requires exact alarm permission
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                    Log.d(TAG, "  ✅ Scheduled exact alarm (Android 12+)")
                } else {
                    // Fallback to inexact alarm
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                    Log.w(TAG, "  ⚠️ Using inexact alarm - exact alarm permission not granted")
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
                Log.d(TAG, "  ✅ Scheduled exact alarm")
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "  ❌ Failed to schedule exact alarm: ${e.message}")
        }
    }
    
    /**
     * Cancel all reminders for an event
     */
    fun cancelEventReminder(eventId: String) {
        // Cancel all possible timing notifications (max 8)
        for (i in 0 until 8) {
            val intent = createEventReminderIntent(eventId, i)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                getEventRequestCode(eventId, i),
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            pendingIntent?.let {
                alarmManager.cancel(it)
                it.cancel()
            }
        }
    }
    
    /**
     * Cancel a weekly slot reminder (both before and at-time notifications)
     */
    fun cancelWeeklySlot(slotId: String) {
        // Cancel "15 minutes before" notification
        val intentBefore = createWeeklyReminderIntent(slotId, isBefore = true)
        val pendingIntentBefore = PendingIntent.getBroadcast(
            context,
            getWeeklyRequestCode(slotId, 0),
            intentBefore,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntentBefore?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
        
        // Cancel "at start time" notification
        val intentAtTime = createWeeklyReminderIntent(slotId, isBefore = false)
        val pendingIntentAtTime = PendingIntent.getBroadcast(
            context,
            getWeeklyRequestCode(slotId, 1),
            intentAtTime,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntentAtTime?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }
    
    /**
     * Reschedule all active reminders
     */
    fun rescheduleAllReminders() {
        Log.d(TAG, "🔄 Rescheduling all reminders...")
        
        // Reschedule event reminders
        val events = reminderStore.getEventReminders()
        Log.d(TAG, "📅 Found ${events.size} event reminders")
        events.forEach { event ->
            if (!event.isCompleted) {
                scheduleEventReminder(event)
            }
        }
        
        // Reschedule weekly slots
        scheduleAllWeeklySlots()
        
        Log.d(TAG, "✅ All reminders rescheduled successfully")
    }
    
    /**
     * Force reschedule weekly reminders (useful for debugging)
     */
    fun forceRescheduleWeeklyReminders() {
        Log.d(TAG, "🔄 Force rescheduling weekly reminders...")
        
        // Cancel all existing weekly reminders first
        val slots = reminderStore.getWeeklySlots()
        slots.forEach { slot ->
            cancelWeeklySlot(slot.id)
        }
        
        // Schedule them again
        scheduleAllWeeklySlots()
        
        Log.d(TAG, "✅ Weekly reminders force rescheduled")
    }
    
    /**
     * Helper functions
     */
    private fun createEventReminderIntent(eventId: String, timingIndex: Int): Intent {
        return Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = "com.example.habbittrackerapp.EVENT_REMINDER"
            putExtra(EXTRA_REMINDER_TYPE, TYPE_EVENT)
            putExtra(EXTRA_REMINDER_ID, eventId)
            putExtra(EXTRA_TIMING_INDEX, timingIndex)
        }
    }
    
    private fun createWeeklyReminderIntent(slotId: String, isBefore: Boolean = true): Intent {
        return Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = "com.example.habbittrackerapp.WEEKLY_REMINDER"
            putExtra(EXTRA_REMINDER_TYPE, TYPE_WEEKLY)
            putExtra(EXTRA_REMINDER_ID, slotId)
            putExtra("is_before_notification", isBefore)
        }
    }
    
    private fun getEventRequestCode(eventId: String, timingIndex: Int): Int {
        return (eventId.hashCode() + timingIndex * 1000).and(0x7FFFFFFF)
    }
    
    private fun getWeeklyRequestCode(slotId: String, suffix: Int = 0): Int {
        return (slotId.hashCode() + suffix * 10000).and(0x7FFFFFFF)
    }
    
    private fun getEventDateTime(event: EventReminder): Calendar {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = event.date
        
        // Parse time (format: "14:30")
        val timeParts = event.time.split(":")
        if (timeParts.size == 2) {
            calendar.set(Calendar.HOUR_OF_DAY, timeParts[0].toInt())
            calendar.set(Calendar.MINUTE, timeParts[1].toInt())
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
        }
        
        return calendar
    }
    
    private fun getNextWeeklySlotTime(slot: WeeklyPlannerSlot): Calendar {
        val calendar = Calendar.getInstance()
        val currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) // 1=Sunday, 2=Monday, ..., 7=Saturday
        
        // Parse start time (format: "14:00")
        val timeParts = slot.startTime.split(":")
        val hour = timeParts[0].toInt()
        val minute = timeParts[1].toInt()
        
        Log.d(TAG, "  Current day of week: $currentDayOfWeek (Calendar format)")
        Log.d(TAG, "  Slot day of week: ${slot.dayOfWeek} (WeeklyPlannerSlot format)")
        
        // Calculate days until next occurrence
        // WeeklyPlannerSlot uses: 1=Sunday, 2=Monday, ..., 7=Saturday (same as Calendar)
        var daysUntil = slot.dayOfWeek - currentDayOfWeek
        if (daysUntil < 0) {
            daysUntil += 7 // Move to next week
        } else if (daysUntil == 0) {
            // Same day - check if time has passed
            val currentTimeInMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
            val slotTimeInMinutes = hour * 60 + minute
            if (currentTimeInMinutes >= slotTimeInMinutes) {
                daysUntil = 7 // Move to next week
            }
        }
        
        Log.d(TAG, "  Days until next occurrence: $daysUntil")
        
        calendar.add(Calendar.DAY_OF_YEAR, daysUntil)
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        
        return calendar
    }
    
    private fun getNextOccurrence(event: EventReminder): EventReminder? {
        val currentDate = getEventDateTime(event)
        val nextDate = Calendar.getInstance().apply {
            timeInMillis = currentDate.timeInMillis
        }
        
        when (event.repeatType) {
            com.example.habbittrackerapp.data.RepeatType.DAILY -> {
                nextDate.add(Calendar.DAY_OF_YEAR, 1)
            }
            com.example.habbittrackerapp.data.RepeatType.WEEKLY -> {
                nextDate.add(Calendar.WEEK_OF_YEAR, 1)
            }
            com.example.habbittrackerapp.data.RepeatType.MONTHLY -> {
                nextDate.add(Calendar.MONTH, 1)
            }
            com.example.habbittrackerapp.data.RepeatType.YEARLY -> {
                nextDate.add(Calendar.YEAR, 1)
            }
            else -> return null
        }
        
        return event.copy(
            id = UUID.randomUUID().toString(),
            date = nextDate.timeInMillis,
            isCompleted = false
        )
    }
}

