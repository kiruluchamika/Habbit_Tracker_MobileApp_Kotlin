package com.example.habbittrackerapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.habbittrackerapp.auth.AuthManager
import com.example.habbittrackerapp.notifications.NotificationHelper
import com.example.habbittrackerapp.notifications.NotificationPermissionManager
import com.example.habbittrackerapp.notifications.ReminderScheduler
import com.example.habbittrackerapp.ui.habits.HabitsFragment
import com.example.habbittrackerapp.ui.hydration.ModernHydrationFragment
import com.example.habbittrackerapp.ui.mood.ModernMoodFragment
import com.example.habbittrackerapp.ui.reminders.RemindersFragment
import com.example.habbittrackerapp.ui.settings.ModernSettingsFragment
import com.example.habbittrackerapp.ui.summary.SummaryFragment
import com.google.android.material.bottomappbar.BottomAppBar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity(), SummaryFragment.SummaryNavigationListener {

    private lateinit var bottomNav: BottomNavigationView
    private lateinit var fabAdd: FloatingActionButton
    private lateinit var auth: AuthManager
    private lateinit var notificationPermissionManager: NotificationPermissionManager
    private lateinit var notificationHelper: NotificationHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Check authentication first
        auth = AuthManager(this)
        if (!auth.isSignedIn()) {
            // Redirect to sign in if not authenticated
            startActivity(Intent(this, SignInActivity::class.java))
            finish()
            return
        }
        
        setContentView(R.layout.activity_main)

        bottomNav = findViewById(R.id.bottomNav)
        fabAdd = findViewById(R.id.fabAdd)
        
        // Initialize notification components
        notificationPermissionManager = NotificationPermissionManager(this)
        notificationHelper = NotificationHelper(this)

        // Check for notification permissions on first launch
        checkNotificationPermissions()
        
        // Reschedule all reminders to ensure they're active
        rescheduleAllReminders()

        // Default tab - Show Summary first
        if (savedInstanceState == null) load(SummaryFragment())

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_habits    -> load(HabitsFragment())
                R.id.nav_mood      -> load(ModernMoodFragment())
                R.id.nav_hydration -> load(ModernHydrationFragment())
                R.id.nav_settings  -> load(ModernSettingsFragment())
            }
            true
        }

        fabAdd.setOnClickListener { showQuickActions() }
        
        // Request notification permission for Android 13+
        requestNotificationPermission()
    }
    
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }

    private fun load(f: Fragment) {
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.navHost, f)
            .commit()
        
        // If loading SummaryFragment, deselect all nav items
        if (f is SummaryFragment) {
            clearBottomNavSelection()
        }
    }
    
    private fun clearBottomNavSelection() {
        // Deselect all items in bottom navigation
        bottomNav.menu.setGroupCheckable(0, true, false)
        for (i in 0 until bottomNav.menu.size()) {
            bottomNav.menu.getItem(i).isChecked = false
        }
        bottomNav.menu.setGroupCheckable(0, true, true)
    }

    private fun navigateToReminders() {
        load(RemindersFragment())
    }

    private fun showQuickActions() {
        val dialog = BottomSheetDialog(this)
        val v = layoutInflater.inflate(R.layout.sheet_quick_actions, null)
        
        v.findViewById<View>(R.id.actionAddHabit).setOnClickListener {
            dialog.dismiss()
            load(HabitsFragment())
            bottomNav.selectedItemId = R.id.nav_habits
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                (currentFragment() as? HabitsFragment)?.openAddHabitDialog()
            }, 300)
        }
        
        v.findViewById<View>(R.id.actionSummary).setOnClickListener {
            dialog.dismiss()
            load(SummaryFragment())
        }
        
        v.findViewById<View>(R.id.actionAdd250).setOnClickListener {
            dialog.dismiss()
            load(ModernHydrationFragment())
            bottomNav.selectedItemId = R.id.nav_hydration
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                (currentFragment() as? ModernHydrationFragment)?.addWater(250)
            }, 300)
        }
        
        v.findViewById<View>(R.id.actionReminders).setOnClickListener {
            dialog.dismiss()
            navigateToReminders()
        }
        
        dialog.setContentView(v)
        dialog.show()
    }

    private fun currentFragment(): Fragment? =
        supportFragmentManager.findFragmentById(R.id.navHost)
    
    private fun checkNotificationPermissions() {
        // Check if this is the first launch and permissions are needed
        if (notificationPermissionManager.isFirstLaunch() && 
            !notificationPermissionManager.hasNotificationPermission()) {
            
            // Show permission explanation dialog
            notificationPermissionManager.showPermissionExplanationDialog(
                this,
                onAllow = {
                    notificationPermissionManager.requestNotificationPermission(this)
                },
                onDecline = {
                    notificationPermissionManager.setFirstLaunchComplete()
                    // Still show a brief message about missing notifications
                    showNotificationDeclinedMessage()
                }
            )
        } else if (notificationPermissionManager.isFirstLaunch()) {
            // Mark first launch as complete even if permissions already granted
            notificationPermissionManager.setFirstLaunchComplete()
            
            // Send a welcome test notification if permissions are available
            if (notificationPermissionManager.hasNotificationPermission()) {
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    notificationHelper.sendTestNotification()
                }, 2000) // 2 second delay for better UX
            }
        }
    }
    
    private fun showNotificationDeclinedMessage() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("📱 Notifications Disabled")
            .setMessage("You can enable notifications anytime in Settings to get reminders for hydration, habits, and events.")
            .setPositiveButton("Got it") { _, _ -> }
            .show()
    }
    
    private fun rescheduleAllReminders() {
        // Reschedule all event and weekly planner reminders in background
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            try {
                val scheduler = ReminderScheduler(this)
                scheduler.rescheduleAllReminders()
                android.util.Log.d("MainActivity", "All reminders rescheduled successfully")
            } catch (e: Exception) {
                android.util.Log.e("MainActivity", "Error rescheduling reminders: ${e.message}")
            }
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        when (requestCode) {
            NotificationPermissionManager.PERMISSION_REQUEST_CODE -> {
                notificationPermissionManager.setFirstLaunchComplete()
                
                if (grantResults.isNotEmpty() && 
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    
                    // Permission granted - send welcome notification
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        notificationHelper.sendTestNotification()
                    }, 1000)
                    
                } else {
                    // Permission denied
                    showNotificationDeclinedMessage()
                }
            }
        }
    }
    
    // SummaryFragment.SummaryNavigationListener implementation
    override fun onNavigateToHabits() {
        load(HabitsFragment())
        bottomNav.selectedItemId = R.id.nav_habits
    }
    
    override fun onNavigateToMood() {
        load(ModernMoodFragment())
        bottomNav.selectedItemId = R.id.nav_mood
    }
    
    override fun onNavigateToHydration() {
        load(ModernHydrationFragment())
        bottomNav.selectedItemId = R.id.nav_hydration
    }
    
    override fun onNavigateToReminders() {
        navigateToReminders()
    }
}
