package com.example.habbittrackerapp

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.habbittrackerapp.ui.habits.HabitsFragment
import com.example.habbittrackerapp.ui.hydration.ModernHydrationFragment
import com.example.habbittrackerapp.ui.mood.ModernMoodFragment
import com.example.habbittrackerapp.ui.settings.ModernSettingsFragment
import com.google.android.material.bottomappbar.BottomAppBar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView
    private lateinit var fabAdd: FloatingActionButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    }

    private fun load(f: Fragment) {
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.navHost, f)
            .commit()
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
        dialog.setContentView(v)
        dialog.show()
    }

    private fun currentFragment(): Fragment? =
        supportFragmentManager.findFragmentById(R.id.navHost)
}
