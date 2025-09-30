package com.example.habbittrackerapp.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.MainActivity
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
        
        // Set current date
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        val currentDate = dateFormat.format(Date())
        views.setTextViewText(R.id.widget_date, currentDate)
        
        // Sample habits - in a real app, you'd fetch from your database
        val habits = getSampleHabits()
        
        // Update habit progress (showing first 3 habits for widget space)
        updateHabitViews(context, views, habits.take(3))
        
        // Set up click intent to open main app
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_container, pendingIntent)
        
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun updateHabitViews(context: Context, views: RemoteViews, habits: List<Habit>) {
        val habitViews = listOf(
            R.id.habit_1_container,
            R.id.habit_2_container,
            R.id.habit_3_container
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
                
                // Set habit name
                views.setTextViewText(habitNames[i], habit.name)
                
                // Set button appearance based on completion status
                if (habit.isCompletedToday) {
                    views.setTextViewText(habitButtons[i], "✓")
                    views.setInt(habitButtons[i], "setBackgroundResource", R.drawable.widget_button_completed)
                } else {
                    views.setTextViewText(habitButtons[i], "○")
                    views.setInt(habitButtons[i], "setBackgroundResource", R.drawable.widget_button_pending)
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
    
    private fun getSampleHabits(): List<Habit> {
        // Sample habits - replace this with actual database query
        return listOf(
            Habit("1", "Drink Water", false),
            Habit("2", "Exercise", true),
            Habit("3", "Read Book", false),
            Habit("4", "Meditate", false)
        )
    }
}

data class Habit(
    val id: String,
    val name: String,
    val isCompletedToday: Boolean
)