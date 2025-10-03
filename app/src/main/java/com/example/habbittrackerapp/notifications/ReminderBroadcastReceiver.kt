package com.example.habbittrackerapp.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.habbittrackerapp.data.ReminderStore

class ReminderBroadcastReceiver : BroadcastReceiver() {
    
    companion object {
        private const val TAG = "ReminderReceiver"
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "Received reminder broadcast: ${intent.action}")
        
        val reminderType = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_TYPE)
        val reminderId = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_ID)
        
        if (reminderId == null) {
            Log.e(TAG, "Reminder ID is null")
            return
        }
        
        val reminderStore = ReminderStore(context)
        val notificationHelper = NotificationHelper(context)
        val scheduler = ReminderScheduler(context)
        
        when (reminderType) {
            ReminderScheduler.TYPE_EVENT -> {
                handleEventReminder(context, reminderId, reminderStore, notificationHelper, scheduler)
            }
            ReminderScheduler.TYPE_WEEKLY -> {
                val isBefore = intent.getBooleanExtra("is_before_notification", true)
                handleWeeklyReminder(context, reminderId, reminderStore, notificationHelper, scheduler, isBefore)
            }
        }
    }
    
    private fun handleEventReminder(
        context: Context,
        eventId: String,
        reminderStore: ReminderStore,
        notificationHelper: NotificationHelper,
        scheduler: ReminderScheduler
    ) {
        Log.d(TAG, "📅 Handling event reminder for ID: $eventId")
        val event = reminderStore.getEventReminders().find { it.id == eventId }
        
        if (event != null && !event.isCompleted) {
            // Send notification
            notificationHelper.sendEventReminder(event)
            Log.d(TAG, "✅ Sent event reminder notification for: ${event.title}")
            
            // If this is a repeating event, schedule the next occurrence
            if (event.isRepeating && event.repeatType != com.example.habbittrackerapp.data.RepeatType.NONE) {
                // After the event time has passed, create next occurrence
                val eventTime = java.util.Calendar.getInstance().apply {
                    timeInMillis = event.date
                    val timeParts = event.time.split(":")
                    set(java.util.Calendar.HOUR_OF_DAY, timeParts[0].toInt())
                    set(java.util.Calendar.MINUTE, timeParts[1].toInt())
                }
                
                val now = java.util.Calendar.getInstance()
                if (now.timeInMillis > eventTime.timeInMillis) {
                    // Event has passed, create and schedule next occurrence
                    val nextEvent = createNextOccurrence(event)
                    if (nextEvent != null) {
                        reminderStore.saveEventReminder(nextEvent)
                        scheduler.scheduleEventReminder(nextEvent)
                        Log.d(TAG, "📆 Scheduled next occurrence of: ${event.title}")
                    }
                }
            }
        } else {
            Log.w(TAG, "⚠️ Event not found or completed: $eventId")
        }
    }
    
    private fun handleWeeklyReminder(
        context: Context,
        slotId: String,
        reminderStore: ReminderStore,
        notificationHelper: NotificationHelper,
        scheduler: ReminderScheduler,
        isBefore: Boolean
    ) {
        val slot = reminderStore.getWeeklySlots().find { it.id == slotId }
        
        if (slot != null && slot.isActive) {
            // Send notification
            notificationHelper.sendWeeklyPlannerReminder(slot, isBefore)
            Log.d(TAG, "📋 Sent weekly slot reminder for: ${slot.title} (${if (isBefore) "15 min before" else "at start time"})")
            
            // Only schedule the next week's reminder when the "at start time" notification fires
            // This prevents duplicate scheduling
            if (!isBefore) {
                scheduler.scheduleWeeklySlot(slot)
                Log.d(TAG, "📆 Scheduled next week's reminder for: ${slot.title}")
            }
        } else {
            Log.w(TAG, "⚠️ Weekly slot not found or inactive: $slotId")
        }
    }
    
    private fun createNextOccurrence(event: com.example.habbittrackerapp.data.EventReminder): com.example.habbittrackerapp.data.EventReminder? {
        val currentDate = java.util.Calendar.getInstance().apply {
            timeInMillis = event.date
        }
        
        val nextDate = java.util.Calendar.getInstance().apply {
            timeInMillis = currentDate.timeInMillis
        }
        
        when (event.repeatType) {
            com.example.habbittrackerapp.data.RepeatType.DAILY -> {
                nextDate.add(java.util.Calendar.DAY_OF_YEAR, 1)
            }
            com.example.habbittrackerapp.data.RepeatType.WEEKLY -> {
                nextDate.add(java.util.Calendar.WEEK_OF_YEAR, 1)
            }
            com.example.habbittrackerapp.data.RepeatType.MONTHLY -> {
                nextDate.add(java.util.Calendar.MONTH, 1)
            }
            com.example.habbittrackerapp.data.RepeatType.YEARLY -> {
                nextDate.add(java.util.Calendar.YEAR, 1)
            }
            else -> return null
        }
        
        return event.copy(
            id = java.util.UUID.randomUUID().toString(),
            date = nextDate.timeInMillis,
            isCompleted = false,
            createdAt = System.currentTimeMillis()
        )
    }
}

