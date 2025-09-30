package com.example.habbittrackerapp.hydration

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.example.habbittrackerapp.data.HydrationEntry
import com.example.habbittrackerapp.data.HydrationStore

class HydrationQuickActionReceiver : BroadcastReceiver() {
    
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            "QUICK_LOG_WATER" -> {
                val amount = intent.getIntExtra("amount", 250)
                logWater(context, amount)
            }
        }
    }
    
    private fun logWater(context: Context, amount: Int) {
        val store = HydrationStore(context)
        val entry = HydrationEntry(amount = amount)
        store.saveEntry(entry)
        
        val todayTotal = store.getTodayTotal()
        val settings = store.loadSettings()
        val progress = store.getProgressPercentage()
        
        val message = "Added ${amount}ml! Today: ${todayTotal}ml (${progress}%)"
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        
        // Cancel notification after quick log
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.cancel(HydrationReminderWorker.NOTIFICATION_ID)
    }
}