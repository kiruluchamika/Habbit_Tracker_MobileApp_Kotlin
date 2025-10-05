package com.example.habbittrackerapp.ui.settings

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.AppSettings
import com.example.habbittrackerapp.data.HydrationSettings
import com.example.habbittrackerapp.data.HydrationStore
import com.example.habbittrackerapp.data.SettingsStore
import com.example.habbittrackerapp.auth.AuthManager
import com.example.habbittrackerapp.SignInActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ModernSettingsFragment : Fragment(R.layout.fragment_settings_modern) {

    private lateinit var settingsStore: SettingsStore
    private lateinit var hydrationStore: HydrationStore
    private lateinit var auth: AuthManager
    private lateinit var currentSettings: AppSettings
    private var isInitialLoad = true

    // Profile Views
    private lateinit var layoutViewProfile: LinearLayout

    // Reminders & Notifications Views
    private lateinit var switchHydrationReminders: SwitchCompat
    private lateinit var chipGroupInterval: ChipGroup
    private lateinit var layoutCustomInterval: LinearLayout
    private lateinit var etCustomInterval: TextInputEditText
    private lateinit var tvQuietStartTime: TextView
    private lateinit var tvQuietEndTime: TextView
    private lateinit var switchSound: SwitchCompat
    private lateinit var switchVibrate: SwitchCompat
    private lateinit var chipGroupSnooze: ChipGroup

    // Hydration Settings Views
    private lateinit var etDailyGoal: TextInputEditText
    private lateinit var etPreset1: TextInputEditText
    private lateinit var etPreset2: TextInputEditText
    private lateinit var chipGroupUnits: ChipGroup

    // Habits Settings Views
    private lateinit var etHabitTarget: TextInputEditText
    private lateinit var chipGroupWeekStart: ChipGroup
    private lateinit var switchStreakProtection: SwitchCompat

    // Mood Journal Views
    private lateinit var switchMoodPrompt: SwitchCompat
    private lateinit var tvMoodPromptTime: TextView
    private lateinit var chipGroupEmojiSet: ChipGroup
    private lateinit var switchPrivacyMode: SwitchCompat

    // Widgets & Quick Actions Views
    private lateinit var switchWidget: SwitchCompat
    private lateinit var switchQuickTile: SwitchCompat

    // Data & Privacy Views
    private lateinit var layoutExportData: LinearLayout
    private lateinit var layoutImportData: LinearLayout
    private lateinit var layoutClearData: LinearLayout

    // About Views
    private lateinit var layoutAboutDeveloper: LinearLayout

    // Sign Out
    private lateinit var btnSignOut: MaterialButton

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        settingsStore = SettingsStore(requireContext())
        hydrationStore = HydrationStore(requireContext())
        auth = AuthManager(requireContext())
        currentSettings = settingsStore.loadSettings()

        initViews(view)
        setupListeners()
        loadCurrentSettings()
    }

    private fun initViews(view: View) {
        // Profile
        layoutViewProfile = view.findViewById(R.id.layoutViewProfile)

        // Reminders & Notifications
        switchHydrationReminders = view.findViewById(R.id.switchHydrationReminders)
        chipGroupInterval = view.findViewById(R.id.chipGroupInterval)
        layoutCustomInterval = view.findViewById(R.id.layoutCustomInterval)
        etCustomInterval = view.findViewById(R.id.etCustomInterval)
        tvQuietStartTime = view.findViewById(R.id.tvQuietStartTime)
        tvQuietEndTime = view.findViewById(R.id.tvQuietEndTime)
        switchSound = view.findViewById(R.id.switchSound)
        switchVibrate = view.findViewById(R.id.switchVibrate)
        chipGroupSnooze = view.findViewById(R.id.chipGroupSnooze)

        // Hydration Settings
        etDailyGoal = view.findViewById(R.id.etDailyGoal)
        etPreset1 = view.findViewById(R.id.etPreset1)
        etPreset2 = view.findViewById(R.id.etPreset2)
        chipGroupUnits = view.findViewById(R.id.chipGroupUnits)

        // Habits Settings
        etHabitTarget = view.findViewById(R.id.etHabitTarget)
        chipGroupWeekStart = view.findViewById(R.id.chipGroupWeekStart)
        switchStreakProtection = view.findViewById(R.id.switchStreakProtection)

        // Mood Journal
        switchMoodPrompt = view.findViewById(R.id.switchMoodPrompt)
        tvMoodPromptTime = view.findViewById(R.id.tvMoodPromptTime)
        chipGroupEmojiSet = view.findViewById(R.id.chipGroupEmojiSet)
        switchPrivacyMode = view.findViewById(R.id.switchPrivacyMode)

        // Widgets & Quick Actions
        switchWidget = view.findViewById(R.id.switchWidget)
        switchQuickTile = view.findViewById(R.id.switchQuickTile)

        // Data & Privacy
        layoutExportData = view.findViewById(R.id.layoutExportData)
        layoutImportData = view.findViewById(R.id.layoutImportData)
        layoutClearData = view.findViewById(R.id.layoutClearData)

        // About
        layoutAboutDeveloper = view.findViewById(R.id.layoutAboutDeveloper)

        // Sign Out
        btnSignOut = view.findViewById(R.id.btnSignOut)
    }

    private fun setupListeners() {
        // Profile
        layoutViewProfile.setOnClickListener {
            navigateToProfile()
        }

        // Quiet Hours Time Pickers
        tvQuietStartTime.setOnClickListener {
            showTimePicker("Start Time") { time ->
                tvQuietStartTime.text = time
                saveSettings()
            }
        }

        tvQuietEndTime.setOnClickListener {
            showTimePicker("End Time") { time ->
                tvQuietEndTime.text = time
                saveSettings()
            }
        }

        // Mood Prompt Time
        switchMoodPrompt.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                showTimePicker("Mood Prompt Time") { time ->
                    tvMoodPromptTime.text = "Remind me at $time"
                    saveSettings()
                }
            } else {
                tvMoodPromptTime.text = "Disabled"
                saveSettings()
            }
        }
        
        // Allow clicking on mood prompt time to change it
        tvMoodPromptTime.setOnClickListener {
            if (switchMoodPrompt.isChecked) {
                showTimePicker("Mood Prompt Time") { time ->
                    tvMoodPromptTime.text = "Remind me at $time"
                    saveSettings()
                }
            }
        }

        // Save settings on any change
        setupAutoSaveListeners()

        // Data & Privacy Actions
        layoutExportData.setOnClickListener { exportData() }
        layoutImportData.setOnClickListener { importData() }
        layoutClearData.setOnClickListener { showClearDataDialog() }

        // About
        layoutAboutDeveloper.setOnClickListener { showDeveloperInfo() }

        // Sign Out
        btnSignOut.setOnClickListener { showSignOutDialog() }
    }

    private fun setupAutoSaveListeners() {
        // All switches
        switchHydrationReminders.setOnCheckedChangeListener { _, _ -> 
            if (!isInitialLoad) saveSettings() 
        }
        switchSound.setOnCheckedChangeListener { _, _ -> 
            if (!isInitialLoad) saveSettings() 
        }
        switchVibrate.setOnCheckedChangeListener { _, _ -> 
            if (!isInitialLoad) saveSettings() 
        }
        switchStreakProtection.setOnCheckedChangeListener { _, _ -> 
            if (!isInitialLoad) saveSettings() 
        }
        switchPrivacyMode.setOnCheckedChangeListener { _, _ -> 
            if (!isInitialLoad) saveSettings() 
        }
        switchWidget.setOnCheckedChangeListener { _, _ -> 
            if (!isInitialLoad) saveSettings() 
        }
        switchQuickTile.setOnCheckedChangeListener { _, _ -> 
            if (!isInitialLoad) saveSettings() 
        }

        // All chip groups
        chipGroupInterval.setOnCheckedStateChangeListener { _, _ -> 
            handleIntervalSelection()
            if (!isInitialLoad) saveSettings()
        }
        chipGroupSnooze.setOnCheckedStateChangeListener { _, _ -> 
            if (!isInitialLoad) saveSettings() 
        }
        chipGroupUnits.setOnCheckedStateChangeListener { _, _ -> 
            if (!isInitialLoad) saveSettings() 
        }
        chipGroupWeekStart.setOnCheckedStateChangeListener { _, _ -> 
            if (!isInitialLoad) saveSettings() 
        }
        chipGroupEmojiSet.setOnCheckedStateChangeListener { _, _ -> 
            if (!isInitialLoad) saveSettings() 
        }

        // Text fields - save when focus is lost
        etDailyGoal.setOnFocusChangeListener { _, hasFocus -> 
            if (!hasFocus && !isInitialLoad) saveSettings() 
        }
        etPreset1.setOnFocusChangeListener { _, hasFocus -> 
            if (!hasFocus && !isInitialLoad) saveSettings() 
        }
        etPreset2.setOnFocusChangeListener { _, hasFocus -> 
            if (!hasFocus && !isInitialLoad) saveSettings() 
        }
        etHabitTarget.setOnFocusChangeListener { _, hasFocus -> 
            if (!hasFocus && !isInitialLoad) saveSettings() 
        }
        etCustomInterval.setOnFocusChangeListener { _, hasFocus -> 
            if (!hasFocus && !isInitialLoad) saveSettings() 
        }
    }

    private fun loadCurrentSettings() {
        // Sync profile data from AuthManager
        val userName = auth.name() ?: currentSettings.userName
        val userEmail = auth.email() ?: currentSettings.userEmail
        
        currentSettings = currentSettings.copy(
            userName = userName,
            userEmail = userEmail
        )

        // Reminders & Notifications
        switchHydrationReminders.isChecked = currentSettings.hydrationRemindersEnabled
        selectChipByInterval(chipGroupInterval, currentSettings.reminderInterval)
        tvQuietStartTime.text = currentSettings.quietStartTime
        tvQuietEndTime.text = currentSettings.quietEndTime
        switchSound.isChecked = currentSettings.notificationSound
        switchVibrate.isChecked = currentSettings.notificationVibrate
        selectChipBySnooze(chipGroupSnooze, currentSettings.snoozeDefault)

        // Hydration Settings
        etDailyGoal.setText(currentSettings.dailyGoal.toString())
        etPreset1.setText(currentSettings.quickPreset1.toString())
        etPreset2.setText(currentSettings.quickPreset2.toString())
        selectChipByText(chipGroupUnits, currentSettings.units)

        // Habits Settings
        etHabitTarget.setText(currentSettings.habitTarget.toString())
        selectChipByText(chipGroupWeekStart, currentSettings.weekStartsOn)
        switchStreakProtection.isChecked = currentSettings.streakProtection

        // Mood Journal
        switchMoodPrompt.isChecked = currentSettings.moodPromptEnabled
        tvMoodPromptTime.text = if (currentSettings.moodPromptEnabled) 
            "Remind me at ${currentSettings.moodPromptTime}" else "Disabled"
        selectChipByText(chipGroupEmojiSet, currentSettings.emojiSet)
        switchPrivacyMode.isChecked = currentSettings.privacyMode

        // Widgets & Quick Actions
        switchWidget.isChecked = currentSettings.homeScreenWidget
        switchQuickTile.isChecked = currentSettings.quickSettingsTile
        
        // Mark initial load as complete
        isInitialLoad = false
    }

    private fun saveSettings() {
        // Validate hydration settings before saving
        val dailyGoal = validateDailyGoal()
        val quickPreset1 = validateQuickPreset(etPreset1.text.toString(), "Small preset", 250)
        val quickPreset2 = validateQuickPreset(etPreset2.text.toString(), "Large preset", 500)
        val habitTarget = validateHabitTarget()
        
        currentSettings = AppSettings(
            userName = currentSettings.userName,
            userEmail = currentSettings.userEmail,
            
            hydrationRemindersEnabled = switchHydrationReminders.isChecked,
            reminderInterval = getSelectedInterval(),
            quietStartTime = tvQuietStartTime.text.toString(),
            quietEndTime = tvQuietEndTime.text.toString(),
            notificationSound = switchSound.isChecked,
            notificationVibrate = switchVibrate.isChecked,
            snoozeDefault = getSelectedSnooze(),
            
            dailyGoal = dailyGoal,
            quickPreset1 = quickPreset1,
            quickPreset2 = quickPreset2,
            units = getSelectedChipText(chipGroupUnits) ?: "ml",
            
            habitTarget = habitTarget,
            weekStartsOn = getSelectedChipText(chipGroupWeekStart) ?: "Monday",
            streakProtection = switchStreakProtection.isChecked,
            
            moodPromptEnabled = switchMoodPrompt.isChecked,
            moodPromptTime = extractTimeFromMoodPromptText(),
            emojiSet = getSelectedChipText(chipGroupEmojiSet) ?: "Classic",
            privacyMode = switchPrivacyMode.isChecked,
            
            homeScreenWidget = switchWidget.isChecked,
            quickSettingsTile = switchQuickTile.isChecked
        )
        
        settingsStore.saveSettings(currentSettings)
        syncHydrationSettings()
    }
    
    private fun validateDailyGoal(): Int {
        val input = etDailyGoal.text.toString()
        val value = input.toIntOrNull()
        
        return when {
            input.isBlank() -> {
                etDailyGoal.setText("2000")
                2000
            }
            value == null -> {
                etDailyGoal.error = "Please enter a valid number"
                etDailyGoal.setText("2000")
                2000
            }
            value < 500 -> {
                etDailyGoal.error = "Daily goal should be at least 500ml"
                etDailyGoal.setText("500")
                500
            }
            value > 10000 -> {
                etDailyGoal.error = "Daily goal should not exceed 10000ml"
                etDailyGoal.setText("10000")
                10000
            }
            else -> {
                etDailyGoal.error = null
                value
            }
        }
    }
    
    private fun validateQuickPreset(input: String, fieldName: String, defaultValue: Int): Int {
        val value = input.toIntOrNull()
        
        return when {
            input.isBlank() -> defaultValue
            value == null -> {
                Toast.makeText(requireContext(), "$fieldName: Please enter a valid number", Toast.LENGTH_SHORT).show()
                defaultValue
            }
            value < 10 -> {
                Toast.makeText(requireContext(), "$fieldName: Should be at least 10ml", Toast.LENGTH_SHORT).show()
                10
            }
            value > 2000 -> {
                Toast.makeText(requireContext(), "$fieldName: Should not exceed 2000ml", Toast.LENGTH_SHORT).show()
                2000
            }
            else -> value
        }
    }
    
    private fun validateHabitTarget(): Int {
        val input = etHabitTarget.text.toString()
        val value = input.toIntOrNull()
        
        return when {
            input.isBlank() -> {
                etHabitTarget.setText("5")
                5
            }
            value == null -> {
                etHabitTarget.error = "Please enter a valid number"
                etHabitTarget.setText("5")
                5
            }
            value < 1 -> {
                etHabitTarget.error = "Habit target should be at least 1"
                etHabitTarget.setText("1")
                1
            }
            value > 50 -> {
                etHabitTarget.error = "Habit target should not exceed 50"
                etHabitTarget.setText("50")
                50
            }
            else -> {
                etHabitTarget.error = null
                value
            }
        }
    }

    private fun syncHydrationSettings() {
        // Update HydrationStore with settings from the main settings
        val hydrationSettings = HydrationSettings(
            dailyGoal = currentSettings.dailyGoal,
            reminderInterval = currentSettings.reminderInterval,
            startTime = parseTimeToHour(currentSettings.quietStartTime),
            endTime = parseTimeToHour(currentSettings.quietEndTime),
            isEnabled = currentSettings.hydrationRemindersEnabled,
            cupSize = currentSettings.quickPreset1 // Use first preset as default cup size
        )
        
        hydrationStore.saveSettings(hydrationSettings)
        
        // Reschedule notifications with new settings
        if (currentSettings.hydrationRemindersEnabled) {
            com.example.habbittrackerapp.hydration.HydrationReminderWorker.scheduleReminders(requireContext())
        } else {
            com.example.habbittrackerapp.hydration.HydrationReminderWorker.cancelReminders(requireContext())
        }
        
        // Show feedback to user
        Toast.makeText(requireContext(), "Settings saved!", Toast.LENGTH_SHORT).show()
        
        // Add visual feedback for better UX
        showSaveIndicator()
    }
    
    companion object {
        fun convertMlToFlOz(ml: Int): Double {
            return ml * 0.033814
        }
        
        fun convertFlOzToMl(flOz: Double): Int {
            return (flOz / 0.033814).toInt()
        }
        
        fun formatAmount(amount: Int, units: String): String {
            return when (units) {
                "fl oz" -> String.format("%.1f fl oz", convertMlToFlOz(amount))
                else -> "$amount ml"
            }
        }
    }
    
    private fun sendTestNotification() {
        val notificationManager = requireContext().getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        
        // Create notification channel for testing
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                "test_notifications",
                "Test Notifications",
                android.app.NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }
        
        val notification = androidx.core.app.NotificationCompat.Builder(requireContext(), "test_notifications")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("💧 Hydration Reminder Test")
            .setContentText("Your notifications are working! Next reminder in ${currentSettings.reminderInterval} minutes.")
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        
        notificationManager.notify(9999, notification)
    }
    
    private fun parseTimeToHour(timeString: String): Int {
        return try {
            val parts = timeString.split(":")
            parts[0].toInt()
        } catch (e: Exception) {
            8 // Default to 8 AM if parsing fails
        }
    }

    private fun showTimePicker(title: String, onTimeSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()
        TimePickerDialog(requireContext(), { _, hour, minute ->
            val time = String.format("%02d:%02d", hour, minute)
            onTimeSelected(time)
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show()
    }

    private fun showProfileEditDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_profile_edit, null)
        val etName = view.findViewById<TextInputEditText>(R.id.etProfileName)
        val etEmail = view.findViewById<TextInputEditText>(R.id.etProfileEmail)
        
        // Load current user data from AuthManager
        etName.setText(auth.name() ?: currentSettings.userName)
        etEmail.setText(auth.email() ?: currentSettings.userEmail)
        
        AlertDialog.Builder(requireContext())
            .setTitle("Edit Profile")
            .setView(view)
            .setPositiveButton("Save") { _, _ ->
                val newName = etName.text.toString().trim()
                val newEmail = etEmail.text.toString().trim()
                
                // Update settings store
                currentSettings = currentSettings.copy(
                    userName = newName,
                    userEmail = newEmail
                )
                settingsStore.saveSettings(currentSettings)
                
                // Note: In the current AuthManager, we can't easily update user details
                // This would require enhancing AuthManager to support profile updates
                Toast.makeText(requireContext(), "Profile updated in app settings", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun exportData() {
        try {
            val data = settingsStore.exportAllData()
            val fileName = "habit_tracker_backup_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.json"
            
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/json"
                putExtra(Intent.EXTRA_TITLE, fileName)
            }
            
            // In a real app, you would handle the result in onActivityResult
            Toast.makeText(requireContext(), "Export feature prepared. File: $fileName", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun importData() {
        AlertDialog.Builder(requireContext())
            .setTitle("Import Data")
            .setMessage("This feature allows you to restore your data from a backup file. This will replace all current data.")
            .setPositiveButton("Select File") { _, _ ->
                // In a real app, you would open file picker here
                Toast.makeText(requireContext(), "File picker would open here", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showClearDataDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("⚠️ Clear All Data")
            .setMessage("This will permanently delete all your data including:\n\n• Hydration logs\n• Habit progress\n• Mood entries\n• Settings\n\nThis action cannot be undone!")
            .setPositiveButton("Clear All") { _, _ ->
                settingsStore.clearAllData()
                Toast.makeText(requireContext(), "All data cleared successfully", Toast.LENGTH_SHORT).show()
                // Reload UI with default settings
                currentSettings = AppSettings()
                loadCurrentSettings()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDeveloperInfo() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_about_developer, null)
        
        // Set up click listeners for contact methods
        dialogView.findViewById<LinearLayout>(R.id.layoutFacebookContact).setOnClickListener {
            openFacebookProfile()
        }
        
        dialogView.findViewById<LinearLayout>(R.id.layoutEmailContact).setOnClickListener {
            openEmailContact()
        }
        
        dialogView.findViewById<LinearLayout>(R.id.layoutInstagramContact).setOnClickListener {
            openInstagramProfile()
        }
        
        MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .show()
    }
    
    private fun openFacebookProfile() {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://web.facebook.com/kirulu.chamika"))
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Unable to open Facebook profile", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun openEmailContact() {
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:kiruluchamika2002@gmail.com")
                putExtra(Intent.EXTRA_SUBJECT, "DiGi-Care App Inquiry")
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Unable to open email client", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun openInstagramProfile() {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/chami_x_mmii/"))
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Unable to open Instagram profile", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showSignOutDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Sign Out")
            .setMessage("Are you sure you want to sign out?\n\nYou'll need to sign in again to access your data.")
            .setPositiveButton("Sign Out") { _, _ ->
                // Sign out from AuthManager
                auth.signOut()
                
                Toast.makeText(requireContext(), "Signed out successfully", Toast.LENGTH_SHORT).show()
                
                // Redirect to SignInActivity
                val intent = Intent(requireContext(), SignInActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                requireActivity().finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // Helper methods for chip selection
    private fun selectChipByInterval(chipGroup: ChipGroup, interval: Int) {
        val chipId = when (interval) {
            15 -> R.id.chip15min
            30 -> R.id.chip30min
            45 -> R.id.chip45min
            60 -> R.id.chip60min
            90 -> R.id.chip90min
            else -> {
                // For custom intervals, select custom chip and set the value
                etCustomInterval.setText(interval.toString())
                layoutCustomInterval.visibility = View.VISIBLE
                R.id.chipCustomInterval
            }
        }
        chipGroup.check(chipId)
    }

    private fun selectChipBySnooze(chipGroup: ChipGroup, snooze: Int) {
        val chipId = when (snooze) {
            5 -> R.id.chipSnooze5
            10 -> R.id.chipSnooze10
            15 -> R.id.chipSnooze15
            else -> R.id.chipSnooze10
        }
        chipGroup.check(chipId)
    }

    private fun selectChipByText(chipGroup: ChipGroup, text: String) {
        for (i in 0 until chipGroup.childCount) {
            val chip = chipGroup.getChildAt(i) as? Chip
            if (chip?.text.toString() == text) {
                chip?.let { chipGroup.check(it.id) }
                break
            }
        }
    }

    private fun handleIntervalSelection() {
        val isCustomSelected = chipGroupInterval.checkedChipId == R.id.chipCustomInterval
        layoutCustomInterval.visibility = if (isCustomSelected) View.VISIBLE else View.GONE
    }
    
    private fun getSelectedInterval(): Int {
        return when (chipGroupInterval.checkedChipId) {
            R.id.chip15min -> 15
            R.id.chip30min -> 30
            R.id.chip45min -> 45
            R.id.chip60min -> 60
            R.id.chip90min -> 90
            R.id.chipCustomInterval -> {
                val customValue = etCustomInterval.text.toString().toIntOrNull()
                when {
                    customValue == null || customValue <= 0 -> {
                        etCustomInterval.setText("60")
                        60
                    }
                    customValue > 999 -> {
                        etCustomInterval.setText("999")
                        999
                    }
                    else -> customValue
                }
            }
            else -> 60
        }
    }

    private fun getSelectedSnooze(): Int {
        return when (chipGroupSnooze.checkedChipId) {
            R.id.chipSnooze5 -> 5
            R.id.chipSnooze10 -> 10
            R.id.chipSnooze15 -> 15
            else -> 10
        }
    }

    private fun getSelectedChipText(chipGroup: ChipGroup): String? {
        val selectedChip = chipGroup.findViewById<Chip>(chipGroup.checkedChipId)
        return selectedChip?.text?.toString()
    }
    
    private fun extractTimeFromMoodPromptText(): String {
        val text = tvMoodPromptTime.text.toString()
        return if (text.startsWith("Remind me at ")) {
            text.substring("Remind me at ".length)
        } else {
            currentSettings.moodPromptTime
        }
    }
    
    private fun showSaveIndicator() {
        // Simple visual feedback - the Toast message is sufficient
        // This method can be expanded later for more sophisticated UI feedback
    }
    
    private fun navigateToProfile() {
        val profileFragment = com.example.habbittrackerapp.ui.profile.ProfileFragment()
        parentFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out, android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.navHost, profileFragment)
            .addToBackStack(null)
            .commit()
    }
}