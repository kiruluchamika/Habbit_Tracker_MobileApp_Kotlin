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
import com.example.habbittrackerapp.ui.habits.HabitsFragment
import com.example.habbittrackerapp.ui.hydration.ModernHydrationFragment
import com.example.habbittrackerapp.ui.mood.ModernMoodFragment
import com.example.habbittrackerapp.ui.reminders.RemindersFragment
import com.example.habbittrackerapp.ui.settings.ModernSettingsFragment
import com.google.android.material.bottomappbar.BottomAppBar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView
    private lateinit var fabAdd: FloatingActionButton
    private lateinit var auth: AuthManager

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

        // Default tab
        if (savedInstanceState == null) load(HabitsFragment())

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
            
        // Hide main FAB for RemindersFragment since it has its own FAB
        if (f is RemindersFragment) {
            fabAdd.hide()
        } else {
            fabAdd.show()
        }
    }

    private fun navigateToReminders() {
        load(RemindersFragment())
    }

    private fun showQuickActions() {
        val dialog = BottomSheetDialog(this)
        val v = layoutInflater.inflate(R.layout.sheet_quick_actions, null)
        v.findViewById<View>(R.id.actionAddHabit).setOnClickListener {
            dialog.dismiss(); (currentFragment() as? HabitsFragment)?.openAddHabitDialog()
        }
        v.findViewById<View>(R.id.actionLogMood).setOnClickListener {
            dialog.dismiss()
            // Modern mood fragment handles mood selection differently
        }
        v.findViewById<View>(R.id.actionAdd250).setOnClickListener {
            dialog.dismiss(); (currentFragment() as? ModernHydrationFragment)?.addWater(250)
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
}
