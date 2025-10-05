package com.example.habbittrackerapp.hydration

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.example.habbittrackerapp.MainActivity
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.HydrationStore
import com.example.habbittrackerapp.data.HydrationSettings
import com.example.habbittrackerapp.notifications.NotificationHelper
import java.util.*
import java.util.concurrent.TimeUnit

class HydrationReminderWorker(
    context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    companion object {
        const val WORK_NAME = "hydration_reminder"
        const val CHANNEL_ID = "hydration_notifications"
        const val NOTIFICATION_ID = 1001
        
        fun scheduleReminders(context: Context) {
            val store = HydrationStore(context)
            val settings = store.loadSettings()
            
            if (!settings.isEnabled) {
                cancelReminders(context)
                return
            }
            
            // Create notification channel
            createNotificationChannel(context)
            
            // For intervals less than 15 minutes, use OneTimeWork with chaining
            if (settings.reminderInterval < 15) {
                scheduleShortIntervalReminder(context, settings)
            } else {
                schedulePeriodicReminder(context, settings)
            }
        }
        
        private fun scheduleShortIntervalReminder(context: Context, settings: HydrationSettings) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .setRequiresBatteryNotLow(false)
                .build()
                
            val initialDelay = calculateInitialDelay(settings)
            val workRequest = OneTimeWorkRequestBuilder<HydrationReminderWorker>()
                .setConstraints(constraints)
                .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                .addTag("short_interval_reminder")
                .build()
            
            WorkManager.getInstance(context)
                .enqueueUniqueWork(
                    WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    workRequest
                )
        }
        
        private fun schedulePeriodicReminder(context: Context, settings: HydrationSettings) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .setRequiresBatteryNotLow(false)
                .build()
            
            val workRequest = PeriodicWorkRequestBuilder<HydrationReminderWorker>(
                settings.reminderInterval.toLong(), TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setInitialDelay(calculateInitialDelay(settings), TimeUnit.MILLISECONDS)
                .build()
            
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.REPLACE,
                    workRequest
                )
        }
        
        fun cancelReminders(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
        
        private fun calculateInitialDelay(settings: HydrationSettings): Long {
            val calendar = Calendar.getInstance()
            val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
            
            // Check if we're currently in quiet hours
            val isInQuietHours = if (settings.startTime > settings.endTime) {
                // Quiet hours span across midnight (e.g., 22:00 to 8:00)
                currentHour >= settings.startTime || currentHour < settings.endTime
            } else {
                // Quiet hours are within the same day
                currentHour >= settings.startTime && currentHour < settings.endTime
            }
            
            if (isInQuietHours) {
                // If we're in quiet hours, wait until quiet hours end
                calendar.set(Calendar.HOUR_OF_DAY, settings.endTime)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                return calendar.timeInMillis - System.currentTimeMillis()
            }
            
            // Otherwise, start immediately
            return 0L
        }
        
        private fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val name = "Hydration Reminders"
                val descriptionText = "Reminders to drink water throughout the day"
                val importance = NotificationManager.IMPORTANCE_DEFAULT
                val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                    description = descriptionText
                }
                
                val notificationManager: NotificationManager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.createNotificationChannel(channel)
            }
        }
    }

    override fun doWork(): Result {
        return try {
            val store = HydrationStore(applicationContext)
            val settings = store.loadSettings()
            
            // Check if we should send notification based on time
            if (shouldSendNotification(settings)) {
                val currentAmount = store.getTodayTotal()
                val currentGlasses = (currentAmount / settings.cupSize)
                val goalGlasses = (settings.dailyGoal / settings.cupSize)
                val notificationHelper = NotificationHelper(applicationContext)
                notificationHelper.sendHydrationReminder(currentGlasses, goalGlasses)
            }
            
            // If this is a short interval reminder, schedule the next one
            if (settings.reminderInterval < 15 && tags.contains("short_interval_reminder")) {
                scheduleNextShortIntervalReminder(settings)
            }
            
            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }
    
    private fun scheduleNextShortIntervalReminder(settings: HydrationSettings) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .setRequiresBatteryNotLow(false)
            .build()
            
        val nextDelay = if (shouldSendNotification(settings)) {
            // Schedule next reminder after the interval
            settings.reminderInterval.toLong() * 60 * 1000 // Convert minutes to milliseconds
        } else {
            // If in quiet hours, wait until quiet hours end
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.HOUR_OF_DAY, settings.endTime)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.timeInMillis - System.currentTimeMillis()
        }
        
        val workRequest = OneTimeWorkRequestBuilder<HydrationReminderWorker>()
            .setConstraints(constraints)
            .setInitialDelay(nextDelay, TimeUnit.MILLISECONDS)
            .addTag("short_interval_reminder")
            .build()
        
        WorkManager.getInstance(applicationContext)
            .enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                workRequest
            )
    }
    
    private fun shouldSendNotification(settings: HydrationSettings): Boolean {
        val calendar = Calendar.getInstance()
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        
        // Check if we're in quiet hours (when we should NOT send notifications)
        val isInQuietHours = if (settings.startTime > settings.endTime) {
            // Quiet hours span across midnight (e.g., 22:00 to 8:00)
            currentHour >= settings.startTime || currentHour < settings.endTime
        } else {
            // Quiet hours are within the same day
            currentHour >= settings.startTime && currentHour < settings.endTime
        }
        
        // Send notification if we're NOT in quiet hours
        return !isInQuietHours
    }
    
    private fun sendHydrationReminder() {
        val store = HydrationStore(applicationContext)
        val todayTotal = store.getTodayTotal()
        val settings = store.loadSettings()
        val remaining = store.getRemainingAmount()
        
        val title = "💧 Time to Hydrate!"
        val message = when {
            remaining <= 0 -> "Great job! You've reached your daily goal of ${settings.dailyGoal}ml!"
            remaining > settings.dailyGoal * 0.8 -> "Start your hydration journey! ${remaining}ml to go today."
            remaining > settings.dailyGoal * 0.5 -> "Keep it up! ${remaining}ml more to reach your goal."
            remaining > settings.dailyGoal * 0.2 -> "Almost there! Only ${remaining}ml left to go."
            else -> "Final push! Just ${remaining}ml to complete your goal!"
        }
        
        // Create intent to open app
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("open_hydration", true)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            applicationContext, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Create quick action intent for logging water
        val quickLogIntent = Intent(applicationContext, HydrationQuickActionReceiver::class.java).apply {
            action = "QUICK_LOG_WATER"
            putExtra("amount", settings.cupSize)
        }
        
        val quickLogPendingIntent = PendingIntent.getBroadcast(
            applicationContext, 1, quickLogIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .addAction(
                R.drawable.ic_add,
                "Quick Add ${settings.cupSize}ml",
                quickLogPendingIntent
            )
            .setAutoCancel(true)
            .build()
        
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}