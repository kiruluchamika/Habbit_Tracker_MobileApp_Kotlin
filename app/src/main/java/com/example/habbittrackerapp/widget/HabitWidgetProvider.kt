package com.example.habbittrackerapp.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.MainActivity
import com.example.habbittrackerapp.data.Prefs
import com.example.habbittrackerapp.data.HydrationStore
import com.example.habbittrackerapp.data.MoodStore
import com.example.habbittrackerapp.auth.AuthManager
import java.text.SimpleDateFormat
import java.util.*

class HabitWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_HABIT_COMPLETED = "com.example.habbittrackerapp.HABIT_COMPLETED"
        const val EXTRA_HABIT_ID = "habit_id"
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // Update all widget instances
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        
        if (intent.action == ACTION_HABIT_COMPLETED) {
            val habitId = intent.getStringExtra(EXTRA_HABIT_ID)
            // Handle habit completion (you can integrate with your existing data layer)
            // For now, we'll just refresh the widget
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(
                android.content.ComponentName(context, HabitWidgetProvider::class.java)
            )
            onUpdate(context, appWidgetManager, appWidgetIds)
        }
    }

    private fun updateAppWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_habit_tracker)
        
        // Initialize data stores
        val prefs = Prefs(context)
        val hydrationStore = HydrationStore(context)
        val moodStore = MoodStore(context)
        val auth = AuthManager(context)
        
        // Set current date
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        val currentDate = dateFormat.format(Date())
        views.setTextViewText(R.id.widget_date, currentDate)
        
        // Set welcome message with user name
        val userName = auth.name() ?: "User"
        val firstName = userName.split(" ").firstOrNull() ?: userName
        views.setTextViewText(R.id.widget_welcome, "Hello, $firstName!")
        
        // Get real habits data
        val habits = prefs.loadHabits()
        
        // Update habit progress (showing first 3 habits for widget space)
        updateHabitViews(context, views, habits.take(3))
        
        // Update summary information
        updateSummaryViews(context, views, habits, hydrationStore, moodStore)
        
        // Set up click intent to open main app
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_container, pendingIntent)
        
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun updateHabitViews(context: Context, views: RemoteViews, habits: List<com.example.habbittrackerapp.data.Habit>) {
        val habitViews = listOf(
            R.id.habit_1_container,
            R.id.habit_2_container,
            R.id.habit_3_container
        )
        
        val habitEmojis = listOf(
            R.id.habit_1_emoji,
            R.id.habit_2_emoji,
            R.id.habit_3_emoji
        )
        
        val habitNames = listOf(
            R.id.habit_1_name,
            R.id.habit_2_name,
            R.id.habit_3_name
        )
        
        val habitButtons = listOf(
            R.id.habit_1_button,
            R.id.habit_2_button,
            R.id.habit_3_button
        )
        
        for (i in habits.indices) {
            if (i < habitViews.size) {
                val habit = habits[i]
                
                // Show habit container
                views.setViewVisibility(habitViews[i], android.view.View.VISIBLE)
                
                // Set habit emoji based on title
                val emoji = getHabitEmoji(habit.title)
                views.setTextViewText(habitEmojis[i], emoji)
                
                // Set habit name
                views.setTextViewText(habitNames[i], habit.title)
                
                // Set button appearance based on completion status
                val isCompleted = if (habit.target != null) {
                    habit.countToday >= habit.target!!
                } else {
                    habit.doneToday
                }
                
                if (isCompleted) {
                    views.setTextViewText(habitButtons[i], "✓")
                    views.setInt(habitButtons[i], "setBackgroundResource", R.drawable.widget_button_modern_completed)
                    views.setTextColor(habitButtons[i], android.graphics.Color.WHITE)
                } else {
                    val displayText = if (habit.target != null) {
                        "${habit.countToday}/${habit.target}"
                    } else {
                        "○"
                    }
                    views.setTextViewText(habitButtons[i], displayText)
                    views.setInt(habitButtons[i], "setBackgroundResource", R.drawable.widget_button_modern_pending)
                    views.setTextColor(habitButtons[i], android.graphics.Color.parseColor("#757575"))
                }
                
                // Set up click listener for habit completion
                val completionIntent = Intent(context, HabitWidgetProvider::class.java).apply {
                    action = ACTION_HABIT_COMPLETED
                    putExtra(EXTRA_HABIT_ID, habit.id)
                }
                val completionPendingIntent = PendingIntent.getBroadcast(
                    context, habit.id.hashCode(), completionIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(habitButtons[i], completionPendingIntent)
            }
        }
        
        // Hide unused habit containers
        for (i in habits.size until habitViews.size) {
            views.setViewVisibility(habitViews[i], android.view.View.GONE)
        }
    }
    
    private fun getHabitEmoji(title: String): String {
        return when {
            title.contains("water", ignoreCase = true) || title.contains("drink", ignoreCase = true) -> "💧"
            title.contains("exercise", ignoreCase = true) || title.contains("workout", ignoreCase = true) -> "💪"
            title.contains("read", ignoreCase = true) || title.contains("book", ignoreCase = true) -> "📚"
            title.contains("sleep", ignoreCase = true) || title.contains("bed", ignoreCase = true) -> "😴"
            title.contains("meditat", ignoreCase = true) -> "🧘"
            title.contains("walk", ignoreCase = true) -> "🚶"
            title.contains("run", ignoreCase = true) -> "🏃"
            title.contains("eat", ignoreCase = true) || title.contains("food", ignoreCase = true) || title.contains("fruit", ignoreCase = true) -> "🍎"
            title.contains("study", ignoreCase = true) -> "📖"
            title.contains("write", ignoreCase = true) -> "✍️"
            title.contains("music", ignoreCase = true) -> "🎵"
            title.contains("clean", ignoreCase = true) -> "🧹"
            else -> "⭐"
        }
    }
    
    private fun updateSummaryViews(
        context: Context, 
        views: RemoteViews, 
        habits: List<com.example.habbittrackerapp.data.Habit>,
        hydrationStore: HydrationStore,
        moodStore: MoodStore
    ) {
        // Habits summary
        val completedHabits = habits.count { habit ->
            if (habit.target != null) {
                habit.countToday >= habit.target!!
            } else {
                habit.doneToday
            }
        }
        val totalHabits = habits.size
        views.setTextViewText(R.id.widget_habit_summary, "Habits: $completedHabits/$totalHabits")
        
        // Hydration summary
        val hydrationSettings = hydrationStore.loadSettings()
        val todayTotal = hydrationStore.getTodayTotal()
        val hydrationPercent = if (hydrationSettings.dailyGoal > 0) {
            ((todayTotal.toDouble() / hydrationSettings.dailyGoal) * 100).toInt().coerceAtMost(100)
        } else 0
        views.setTextViewText(R.id.widget_hydration_summary, "Water: $hydrationPercent%")
        
        // Mood summary
        val allMoods = moodStore.load()
        val todayKey = moodStore.dayKey()
        val todayMoods = allMoods.filter { it.date == todayKey }
        val moodText = if (todayMoods.isNotEmpty()) {
            val latestMood = todayMoods.last()
            "Mood: ${latestMood.emoji}"
        } else {
            "Mood: --"
        }
        views.setTextViewText(R.id.widget_mood_summary, moodText)
    }
}