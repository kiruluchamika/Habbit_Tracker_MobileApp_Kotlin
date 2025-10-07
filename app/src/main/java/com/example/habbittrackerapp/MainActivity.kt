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
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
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
    private lateinit var neonRingInner: View
    private lateinit var neonRingOuter: View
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
        neonRingInner = findViewById(R.id.neonRingInner)
        neonRingOuter = findViewById(R.id.neonRingOuter)
        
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
        
        // Start breathing animation for neon rings
        startNeonBreathingAnimation()
        
        // Adjust FAB position for different devices
        adjustFabPosition()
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
        // Animate FAB rotation
        fabAdd.animate()
            .rotation(135f)
            .setDuration(200)
            .start()
        
        val dialog = BottomSheetDialog(this)
        val v = layoutInflater.inflate(R.layout.sheet_quick_actions, null)
        
        // Set up click listeners with animations
        v.findViewById<View>(R.id.actionAddHabit).setOnClickListener { view ->
            animateActionCard(view) {
                dialog.dismiss()
                load(HabitsFragment())
                bottomNav.selectedItemId = R.id.nav_habits
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    (currentFragment() as? HabitsFragment)?.openAddHabitDialog()
                }, 300)
            }
        }
        
        v.findViewById<View>(R.id.actionHome).setOnClickListener { view ->
            animateActionCard(view) {
                dialog.dismiss()
                load(SummaryFragment())
            }
        }
        
        v.findViewById<View>(R.id.actionAdd250).setOnClickListener { view ->
            animateActionCard(view) {
                dialog.dismiss()
                load(ModernHydrationFragment())
                bottomNav.selectedItemId = R.id.nav_hydration
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    (currentFragment() as? ModernHydrationFragment)?.addWater(250)
                }, 300)
            }
        }
        
        v.findViewById<View>(R.id.actionReminders).setOnClickListener { view ->
            animateActionCard(view) {
                dialog.dismiss()
                navigateToReminders()
            }
        }
        
        v.findViewById<View>(R.id.actionMood).setOnClickListener { view ->
            animateActionCard(view) {
                dialog.dismiss()
                load(ModernMoodFragment())
                bottomNav.selectedItemId = R.id.nav_mood
            }
        }
        
        dialog.setContentView(v)
        dialog.setOnDismissListener {
            // Rotate FAB back when dialog closes
            fabAdd.animate()
                .rotation(0f)
                .setDuration(200)
                .start()
        }
        dialog.show()
        
        // Animate cards entrance
        animateQuickActionCards(v)
    }
    
    private fun animateActionCard(view: View, onComplete: () -> Unit) {
        view.animate()
            .scaleX(0.95f)
            .scaleY(0.95f)
            .setDuration(100)
            .withEndAction {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(100)
                    .start()
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    onComplete()
                }, 100)
            }
            .start()
    }
    
    private fun animateQuickActionCards(view: View) {
        val cards = listOf(
            view.findViewById<View>(R.id.actionHome),
            view.findViewById<View>(R.id.actionAddHabit),
            view.findViewById<View>(R.id.actionAdd250),
            view.findViewById<View>(R.id.actionMood),
            view.findViewById<View>(R.id.actionReminders)
        )
        
        cards.forEachIndexed { index, card ->
            card?.let {
                it.alpha = 0f
                it.translationY = 50f
                it.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(300)
                    .setStartDelay((index * 50).toLong())
                    .setInterpolator(android.view.animation.DecelerateInterpolator())
                    .start()
            }
        }
    }

    private fun adjustFabPosition() {
        // Simple adjustment for different devices
        bottomNav.post {
            val fabContainer = findViewById<android.widget.FrameLayout>(R.id.fabContainer)
            fabContainer?.let { container ->
                val layoutParams = container.layoutParams as? androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams
                layoutParams?.let { params ->
                    val extraPadding = resources.getDimensionPixelSize(R.dimen.fab_margin_extra)
                    
                    // Use different base margins for different screen densities
                    val baseMargin = when (resources.displayMetrics.densityDpi) {
                        android.util.DisplayMetrics.DENSITY_HIGH -> 16.dpToPx() // hdpi devices (Vivo, Redmi) - 2x closer
                        android.util.DisplayMetrics.DENSITY_XHIGH -> 40.dpToPx() // xhdpi devices (Samsung S24 Ultra)
                        else -> 40.dpToPx() // default
                    }
                    
                    params.bottomMargin = baseMargin + extraPadding
                    container.layoutParams = params
                }
            }
        }
    }
    
    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
    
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
                
                // Debug: Log weekly slots count
                val reminderStore = com.example.habbittrackerapp.data.ReminderStore(this)
                val weeklySlots = reminderStore.getWeeklySlots()
                android.util.Log.d("MainActivity", "📋 Found ${weeklySlots.size} weekly slots after rescheduling")
                weeklySlots.forEach { slot ->
                    android.util.Log.d("MainActivity", "  - ${slot.title} (Day: ${slot.dayOfWeek}, Time: ${slot.startTime}, Active: ${slot.isActive})")
                }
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
    
    private fun startNeonBreathingAnimation() {
        // App theme colors for the neon ring
        val colors = intArrayOf(
            android.graphics.Color.parseColor("#00BFA5"), // Habits green
            android.graphics.Color.parseColor("#03A9F4"), // Hydration blue
            android.graphics.Color.parseColor("#E91E63"), // Mood pink
            android.graphics.Color.parseColor("#7B1FA2"), // Summary purple
            android.graphics.Color.parseColor("#667eea")  // Accent purple
        )
        
        // Color transition animation for inner ring
        val innerColorAnimator = android.animation.ValueAnimator.ofObject(
            android.animation.ArgbEvaluator(),
            *colors.toTypedArray()
        ).apply {
            duration = 10000 // 10 seconds to cycle through all colors
            repeatCount = android.animation.ValueAnimator.INFINITE
            repeatMode = android.animation.ValueAnimator.RESTART
            addUpdateListener { animator ->
                val color = animator.animatedValue as Int
                neonRingInner.background.setTint(color)
            }
        }
        
        // Color transition animation for outer ring (offset for depth)
        val outerColorAnimator = android.animation.ValueAnimator.ofObject(
            android.animation.ArgbEvaluator(),
            *colors.toTypedArray()
        ).apply {
            duration = 10000
            repeatCount = android.animation.ValueAnimator.INFINITE
            repeatMode = android.animation.ValueAnimator.RESTART
            startDelay = 500 // Offset by 500ms for depth effect
            addUpdateListener { animator ->
                val color = animator.animatedValue as Int
                neonRingOuter.background.setTint(color)
            }
        }
        
        // Start color transitions only (no scale/breathing effect)
        innerColorAnimator.start()
        outerColorAnimator.start()
    }
}
