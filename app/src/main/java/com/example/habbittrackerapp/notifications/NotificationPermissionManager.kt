package com.example.habbittrackerapp.notifications

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

class NotificationPermissionManager(private val context: Context) {
    
    private val sharedPrefs: SharedPreferences = 
        context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
    
    companion object {
        const val PERMISSION_REQUEST_CODE = 1001
        private const val KEY_PERMISSION_REQUESTED = "notification_permission_requested"
        private const val KEY_FIRST_LAUNCH = "is_first_launch"
    }
    
    fun isFirstLaunch(): Boolean {
        return sharedPrefs.getBoolean(KEY_FIRST_LAUNCH, true)
    }
    
    fun setFirstLaunchComplete() {
        sharedPrefs.edit().putBoolean(KEY_FIRST_LAUNCH, false).apply()
    }
    
    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true // Permissions not required for older versions
        }
    }
    
    fun shouldShowPermissionRationale(activity: Activity): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            false
        }
    }
    
    fun requestNotificationPermission(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                PERMISSION_REQUEST_CODE
            )
            sharedPrefs.edit().putBoolean(KEY_PERMISSION_REQUESTED, true).apply()
        }
    }
    
    fun showPermissionExplanationDialog(activity: Activity, onAllow: () -> Unit, onDecline: () -> Unit) {
        AlertDialog.Builder(activity)
            .setTitle("🔔 Enable Notifications")
            .setMessage("Stay on track with your habits! Allow notifications to receive:\n\n" +
                    "💧 Hydration reminders\n" +
                    "📅 Weekly planner alerts\n" +
                    "🎯 Habit tracking reminders\n" +
                    "📊 Progress updates\n\n" +
                    "You can disable these anytime in settings.")
            .setPositiveButton("Allow Notifications") { _, _ ->
                onAllow()
            }
            .setNegativeButton("Not Now") { _, _ ->
                onDecline()
            }
            .setCancelable(false)
            .show()
    }
    
    fun showCompactPermissionDialog(activity: Activity, onAllow: () -> Unit, onDecline: () -> Unit) {
        AlertDialog.Builder(activity)
            .setTitle("🔔 Allow Notifications?")
            .setMessage("Get reminders for hydration, habits, and weekly plans to stay on track!")
            .setPositiveButton("Allow") { _, _ ->
                onAllow()
            }
            .setNegativeButton("Decline") { _, _ ->
                onDecline()
            }
            .setCancelable(false)
            .show()
    }
}