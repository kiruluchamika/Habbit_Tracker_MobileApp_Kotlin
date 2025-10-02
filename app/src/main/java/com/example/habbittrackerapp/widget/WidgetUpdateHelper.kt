package com.example.habbittrackerapp.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Helper class to trigger widget updates in real-time when data changes in the app
 */
object WidgetUpdateHelper {
    
    /**
     * Update all habit tracker widgets immediately
     * Call this whenever habits, mood, or hydration data changes
     */
    fun updateAllWidgets(context: Context) {
        try {
            val intent = Intent(context, HabitWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            }
            
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val widgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, HabitWidgetProvider::class.java)
            )
            
            intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, widgetIds)
            context.sendBroadcast(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    /**
     * Update widgets with a slight delay (useful for immediate UI feedback)
     */
    fun updateAllWidgetsDelayed(context: Context, delayMs: Long = 500) {
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            updateAllWidgets(context)
        }, delayMs)
    }
}

