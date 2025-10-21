package com.example.habbittrackerapp.ui.hydration

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.fragment.app.Fragment
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.HydrationEntry
import com.example.habbittrackerapp.data.HydrationSettings
import com.example.habbittrackerapp.data.HydrationStore
import com.example.habbittrackerapp.hydration.HydrationReminderWorker
import androidx.lifecycle.lifecycleScope
import com.example.habbittrackerapp.database.repositories.HydrationRecordRepository
import kotlinx.coroutines.launch

class HydrationFragment : Fragment(R.layout.fragment_hydration) {

    private lateinit var store: HydrationStore
    private lateinit var repo: HydrationRecordRepository
    private lateinit var tvGoal: TextView
    private lateinit var tvConsumed: TextView
    private lateinit var btnAdd250: Button
    private lateinit var btnAdd500: Button

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
    store = HydrationStore(requireContext())
    repo = HydrationRecordRepository(requireContext())
        
        tvGoal = view.findViewById(R.id.tvGoal)
        tvConsumed = view.findViewById(R.id.tvConsumed)
        btnAdd250 = view.findViewById(R.id.btnAdd250)
        btnAdd500 = view.findViewById(R.id.btnAdd500)

        // Load today's hydration state from storage
        refreshUI()

        btnAdd250.setOnClickListener { addWater(250) }
        btnAdd500.setOnClickListener { addWater(500) }
        
        // Add long-press listener for settings
        tvGoal.setOnLongClickListener {
            showSettingsDialog()
            true
        }
        
        // Initialize reminders
        val settings = store.loadSettings()
        if (settings.isEnabled) {
            HydrationReminderWorker.scheduleReminders(requireContext())
        }
    }

    fun addWater(ml: Int) {
        val entry = HydrationEntry(amount = ml)
        store.saveEntry(entry)
        // Mirror to DB in background
        viewLifecycleOwner.lifecycleScope.launch {
            repo.add(entry)
        }
        refreshUI()
        
        val todayTotal = store.getTodayTotal()
        val progress = store.getProgressPercentage()
        
        Toast.makeText(
            requireContext(), 
            "Added ${ml}ml! 💧 Total: ${todayTotal}ml (${progress}%)", 
            Toast.LENGTH_SHORT
        ).show()
        
        // Check if goal achieved
        val settings = store.loadSettings()
        if (todayTotal >= settings.dailyGoal && todayTotal - ml < settings.dailyGoal) {
            showGoalAchievedDialog()
        }
    }
    
    private fun refreshUI() {
        val settings = store.loadSettings()
        val todayTotal = store.getTodayTotal()
        val progress = store.getProgressPercentage()
        val remaining = store.getRemainingAmount()
        
        tvGoal.text = "Goal: ${settings.dailyGoal} ml"
        tvConsumed.text = "Consumed: ${todayTotal} ml (${progress}%)" + 
            if (remaining > 0) " • ${remaining}ml to go" else " • Goal achieved! 🎉"
    }
    
    private fun showGoalAchievedDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("🎉 Congratulations!")
            .setMessage("You've reached your daily hydration goal! Keep up the great work!")
            .setPositiveButton("Amazing!") { dialog, _ -> dialog.dismiss() }
            .show()
    }
    
    private fun showSettingsDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_hydration_settings, null)
        val settings = store.loadSettings()
        
        val etGoal = dialogView.findViewById<EditText>(R.id.etGoal)
        val etInterval = dialogView.findViewById<EditText>(R.id.etInterval)
        val switchReminders = dialogView.findViewById<Switch>(R.id.switchReminders)
        val etStartTime = dialogView.findViewById<EditText>(R.id.etStartTime)
        val etEndTime = dialogView.findViewById<EditText>(R.id.etEndTime)
        
        etGoal.setText(settings.dailyGoal.toString())
        etInterval.setText(settings.reminderInterval.toString())
        switchReminders.isChecked = settings.isEnabled
        etStartTime.setText(settings.startTime.toString())
        etEndTime.setText(settings.endTime.toString())
        
        AlertDialog.Builder(requireContext())
            .setTitle("Hydration Settings")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val newSettings = HydrationSettings(
                    dailyGoal = etGoal.text.toString().toIntOrNull() ?: 2000,
                    reminderInterval = etInterval.text.toString().toIntOrNull() ?: 60,
                    isEnabled = switchReminders.isChecked,
                    startTime = etStartTime.text.toString().toIntOrNull() ?: 8,
                    endTime = etEndTime.text.toString().toIntOrNull() ?: 22
                )
                store.saveSettings(newSettings)
                
                // Update reminders
                if (newSettings.isEnabled) {
                    HydrationReminderWorker.scheduleReminders(requireContext())
                } else {
                    HydrationReminderWorker.cancelReminders(requireContext())
                }
                
                refreshUI()
                Toast.makeText(requireContext(), "Settings saved!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
