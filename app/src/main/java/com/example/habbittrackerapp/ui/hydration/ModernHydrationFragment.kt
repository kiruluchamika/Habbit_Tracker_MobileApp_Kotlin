package com.example.habbittrackerapp.ui.hydration

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.HydrationEntry
import com.example.habbittrackerapp.data.HydrationSettings
import com.example.habbittrackerapp.data.HydrationStore
import com.example.habbittrackerapp.data.SettingsStore
import com.example.habbittrackerapp.data.AppSettings
import com.example.habbittrackerapp.auth.AuthManager
import com.example.habbittrackerapp.hydration.HydrationReminderWorker
import com.example.habbittrackerapp.widget.WidgetUpdateHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import androidx.appcompat.widget.SwitchCompat
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

class ModernHydrationFragment : Fragment(R.layout.fragment_hydration_modern) {

    private lateinit var store: HydrationStore
    private lateinit var settingsStore: SettingsStore
    private lateinit var auth: AuthManager
    
    // Header Views
    private lateinit var tvGreeting: TextView
    private lateinit var tvDate: TextView
    private lateinit var btnSettings: ImageButton
    
    // Progress Views
    private lateinit var tvProgress: TextView
    private lateinit var tvPercentage: TextView
    private lateinit var tvDropEmoji: TextView
    private lateinit var progressWater: ProgressBar
    private lateinit var layoutAchievement: LinearLayout
    
    // Quick Add Views
    private lateinit var btnAdd100: MaterialButton
    private lateinit var btnAdd250: MaterialButton
    private lateinit var btnAdd500: MaterialButton
    private lateinit var btnCustom: MaterialButton
    
    // Activity Views
    private lateinit var tvIntakeCount: TextView
    private lateinit var rvTodayActivity: RecyclerView
    private lateinit var layoutNoActivity: LinearLayout
    
    // Stats Views
    private lateinit var tvWeeklyAverage: TextView
    private lateinit var tvStreak: TextView
    private lateinit var tvBestDay: TextView
    
    // Reminder Views
    private lateinit var tvReminderStatus: TextView
    private lateinit var switchReminders: SwitchCompat
    
    // FAB
    private lateinit var fabQuickAdd: com.google.android.material.floatingactionbutton.FloatingActionButton
    
    private lateinit var activityAdapter: HydrationActivityAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        store = HydrationStore(requireContext())
        settingsStore = SettingsStore(requireContext())
        auth = AuthManager(requireContext())
        initViews(view)
        setupListeners()
        setupRecyclerView()
        setupAnimations()
        refreshUI()
        updateDate()
        updateQuickAddButtons()
        updateGreeting()
        
        // Initialize reminders
        val settings = store.loadSettings()
        if (settings.isEnabled) {
            HydrationReminderWorker.scheduleReminders(requireContext())
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh UI when returning from settings or other fragments
        refreshUI()
        updateQuickAddButtons()
    }
    
    private fun initViews(view: View) {
        // Header
        tvGreeting = view.findViewById(R.id.tvGreeting)
        tvDate = view.findViewById(R.id.tvDate)
        btnSettings = view.findViewById(R.id.btnSettings)
        
        // Progress
        tvProgress = view.findViewById(R.id.tvProgress)
        tvPercentage = view.findViewById(R.id.tvPercentage)
        tvDropEmoji = view.findViewById(R.id.tvDropEmoji)
        progressWater = view.findViewById(R.id.progressWater)
        layoutAchievement = view.findViewById(R.id.layoutAchievement)
        
        // Quick Add
        btnAdd100 = view.findViewById(R.id.btnAdd100)
        btnAdd250 = view.findViewById(R.id.btnAdd250)
        btnAdd500 = view.findViewById(R.id.btnAdd500)
        btnCustom = view.findViewById(R.id.btnCustom)
        
        // Activity
        tvIntakeCount = view.findViewById(R.id.tvIntakeCount)
        rvTodayActivity = view.findViewById(R.id.rvTodayActivity)
        layoutNoActivity = view.findViewById(R.id.layoutNoActivity)
        
        // Stats
        tvWeeklyAverage = view.findViewById(R.id.tvWeeklyAverage)
        tvStreak = view.findViewById(R.id.tvStreak)
        tvBestDay = view.findViewById(R.id.tvBestDay)
        
        // Reminders
        tvReminderStatus = view.findViewById(R.id.tvReminderStatus)
        switchReminders = view.findViewById(R.id.switchReminders)
        
        // FAB
        fabQuickAdd = view.findViewById(R.id.fabQuickAdd)
    }
    
    private fun setupListeners() {
        btnAdd100.setOnClickListener { 
            val appSettings = settingsStore.loadSettings()
            addWater(100) // Keep 100ml as fixed small amount
        }
        btnAdd250.setOnClickListener { 
            val appSettings = settingsStore.loadSettings()
            addWater(appSettings.quickPreset1) 
        }
        btnAdd500.setOnClickListener { 
            val appSettings = settingsStore.loadSettings()
            addWater(appSettings.quickPreset2) 
        }
        btnCustom.setOnClickListener { showCustomAmountDialog() }
        
        fabQuickAdd.setOnClickListener { addWater(store.loadSettings().cupSize) }
        
        btnSettings.setOnClickListener { showSettingsDialog() }
        
        switchReminders.setOnCheckedChangeListener { _, isChecked ->
            val settings = store.loadSettings().copy(isEnabled = isChecked)
            store.saveSettings(settings)
            if (isChecked) {
                HydrationReminderWorker.scheduleReminders(requireContext())
            } else {
                HydrationReminderWorker.cancelReminders(requireContext())
            }
            updateReminderStatus()
        }
        
        // Add water drop animation on progress tap
        tvDropEmoji.setOnClickListener {
            animateWaterDrop()
        }
    }
    
    private fun setupRecyclerView() {
        activityAdapter = HydrationActivityAdapter { entry ->
            showDeleteConfirmation(entry)
        }
        rvTodayActivity.layoutManager = LinearLayoutManager(context)
        rvTodayActivity.adapter = activityAdapter
    }
    
    fun addWater(amount: Int) {
        val entry = HydrationEntry(amount = amount)
        store.saveEntry(entry)
        refreshUI()
        
        // Update widget in real-time
        WidgetUpdateHelper.updateAllWidgets(requireContext())
        
        // Show achievement if goal reached
        val settings = store.loadSettings()
        val todayTotal = store.getTodayTotal()
        if (todayTotal >= settings.dailyGoal && (todayTotal - amount) < settings.dailyGoal) {
            showAchievement()
        }
        
        // Enhanced water addition animation
        animateWaterAddition(amount)
        
        // Show undo option
        showUndoOption(entry)
    }
    
    private fun refreshUI() {
        val settings = store.loadSettings()
        val todayTotal = store.getTodayTotal()
        val todayEntries = store.getTodayEntries()
        
        // Update progress
        val progressPercent = ((todayTotal.toFloat() / settings.dailyGoal) * 100).roundToInt()
        val totalLiters = todayTotal / 1000.0
        val goalLiters = settings.dailyGoal / 1000.0
        
        tvProgress.text = String.format("%.1fL / %.1fL", totalLiters, goalLiters)
        tvPercentage.text = "$progressPercent% of daily goal"
        progressWater.progress = progressPercent.coerceAtMost(100)
        
        // Update activity count
        tvIntakeCount.text = "${todayEntries.size} intakes"
        
        // Show/hide activity list
        if (todayEntries.isEmpty()) {
            rvTodayActivity.visibility = View.GONE
            layoutNoActivity.visibility = View.VISIBLE
        } else {
            rvTodayActivity.visibility = View.VISIBLE
            layoutNoActivity.visibility = View.GONE
            activityAdapter.updateEntries(todayEntries)
        }
        
        // Update achievement banner
        if (todayTotal >= settings.dailyGoal) {
            layoutAchievement.visibility = View.VISIBLE
        } else {
            layoutAchievement.visibility = View.GONE
        }
        
        // Update stats
        updateStats()
        
        // Update reminder status
        updateReminderStatus()
        switchReminders.isChecked = settings.isEnabled
    }
    
    private fun updateStats() {
        val entries = store.loadEntries()
        val cal = Calendar.getInstance()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
        
        // Calculate weekly average
        val last7Days = mutableListOf<String>()
        for (i in 0..6) {
            last7Days.add(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time))
            cal.add(Calendar.DAY_OF_MONTH, -1)
        }
        
        val weeklyTotals = last7Days.map { date ->
            entries.filter { it.date == date }.sumOf { it.amount }
        }
        val weeklyAvg = weeklyTotals.average() / 1000.0
        tvWeeklyAverage.text = String.format("%.1fL", weeklyAvg)
        
        // Calculate streak
        val streak = calculateStreak()
        tvStreak.text = streak.toString()
        
        // Find best day
        val bestDay = entries.groupBy { it.date }
            .mapValues { it.value.sumOf { entry -> entry.amount } }
            .maxByOrNull { it.value }?.value ?: 0
        tvBestDay.text = String.format("%.1fL", bestDay / 1000.0)
    }
    
    private fun calculateStreak(): Int {
        val settings = store.loadSettings()
        val entries = store.loadEntries()
        val cal = Calendar.getInstance()
        var streak = 0
        
        for (i in 0..30) { // Check last 30 days
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
            val dayTotal = entries.filter { it.date == date }.sumOf { it.amount }
            
            if (dayTotal >= settings.dailyGoal) {
                streak++
            } else {
                break
            }
            
            cal.add(Calendar.DAY_OF_MONTH, -1)
        }
        
        return streak
    }
    
    private fun updateReminderStatus() {
        val settings = store.loadSettings()
        if (settings.isEnabled) {
            val intervalText = when {
                settings.reminderInterval >= 60 -> "${settings.reminderInterval / 60} hour${if (settings.reminderInterval > 60) "s" else ""}"
                else -> "${settings.reminderInterval} minutes"
            }
            tvReminderStatus.text = "Every $intervalText • ${settings.startTime}AM - ${settings.endTime}PM"
        } else {
            tvReminderStatus.text = "Reminders disabled"
        }
    }
    
    private fun updateDate() {
        val today = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
        tvDate.text = "Today, $today"
    }
    
    private fun updateQuickAddButtons() {
        val appSettings = settingsStore.loadSettings()
        val units = appSettings.units
        
        // Update button texts with current settings
        btnAdd100.text = "100 $units"
        btnAdd250.text = "${appSettings.quickPreset1} $units"
        btnAdd500.text = "${appSettings.quickPreset2} $units"
    }
    
    private fun updateGreeting() {
        val userName = auth.name() ?: "User"
        val firstName = userName.split(" ").firstOrNull() ?: userName
        tvGreeting.text = "Hello, $firstName! 💧"
    }

    private fun showCustomAmountDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_custom_water, null)
        val etAmount = view.findViewById<TextInputEditText>(R.id.etCustomAmount)
        
        AlertDialog.Builder(requireContext())
            .setTitle("Add Custom Amount")
            .setView(view)
            .setPositiveButton("Add") { _, _ ->
                val amountStr = etAmount.text.toString()
                if (amountStr.isNotEmpty()) {
                    val amount = amountStr.toIntOrNull() ?: 0
                    if (amount > 0) {
                        addWater(amount)
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showDeleteConfirmation(entry: HydrationEntry) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Entry")
            .setMessage("Are you sure you want to delete this ${entry.amount}ml water entry?")
            .setPositiveButton("Delete") { _, _ ->
                deleteEntry(entry)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun deleteEntry(entry: HydrationEntry) {
        store.deleteEntry(entry.id)
        refreshUI()
        
        // Update widget in real-time
        WidgetUpdateHelper.updateAllWidgets(requireContext())
        
        // Show confirmation
        Toast.makeText(requireContext(), "Entry deleted successfully", Toast.LENGTH_SHORT).show()
    }
    
    private fun showUndoOption(entry: HydrationEntry) {
        val snackbar = com.google.android.material.snackbar.Snackbar.make(
            requireView(),
            "Added ${entry.amount}ml water",
            com.google.android.material.snackbar.Snackbar.LENGTH_LONG
        )
        snackbar.setAction("UNDO") {
            deleteEntry(entry)
        }
        snackbar.setActionTextColor(requireContext().getColor(R.color.colorPrimary))
        snackbar.show()
    }
    
    private fun showSettingsDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_hydration_settings_modern, null)
        val etGoal = view.findViewById<TextInputEditText>(R.id.etDailyGoal)
        val etInterval = view.findViewById<TextInputEditText>(R.id.etReminderInterval)
        val etStartTime = view.findViewById<TextView>(R.id.tvStartTime)
        val etEndTime = view.findViewById<TextView>(R.id.tvEndTime)
        val etCupSize = view.findViewById<TextInputEditText>(R.id.etCupSize)
        val switchEnabled = view.findViewById<SwitchCompat>(R.id.switchReminderEnabled)
        
        val settings = store.loadSettings()
        etGoal.setText(settings.dailyGoal.toString())
        etInterval.setText(settings.reminderInterval.toString())
        etStartTime.text = "${settings.startTime}:00"
        etEndTime.text = "${settings.endTime}:00"
        etCupSize.setText(settings.cupSize.toString())
        switchEnabled.isChecked = settings.isEnabled
        
        etStartTime.setOnClickListener {
            TimePickerDialog(requireContext(), { _, hour, _ ->
                etStartTime.text = "$hour:00"
            }, settings.startTime, 0, true).show()
        }
        
        etEndTime.setOnClickListener {
            TimePickerDialog(requireContext(), { _, hour, _ ->
                etEndTime.text = "$hour:00"
            }, settings.endTime, 0, true).show()
        }
        
        AlertDialog.Builder(requireContext())
            .setTitle("Hydration Settings")
            .setView(view)
            .setPositiveButton("Save") { _, _ ->
                val newSettings = HydrationSettings(
                    dailyGoal = etGoal.text.toString().toIntOrNull() ?: 2000,
                    reminderInterval = etInterval.text.toString().toIntOrNull() ?: 60,
                    startTime = etStartTime.text.toString().split(":")[0].toIntOrNull() ?: 8,
                    endTime = etEndTime.text.toString().split(":")[0].toIntOrNull() ?: 22,
                    isEnabled = switchEnabled.isChecked,
                    cupSize = etCupSize.text.toString().toIntOrNull() ?: 250
                )
                store.saveSettings(newSettings)
                refreshUI()
                
                if (newSettings.isEnabled) {
                    HydrationReminderWorker.scheduleReminders(requireContext())
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showAchievement() {
        layoutAchievement.visibility = View.VISIBLE
        layoutAchievement.animate()
            .alpha(1f)
            .scaleX(1.1f)
            .scaleY(1.1f)
            .setDuration(300)
            .withEndAction {
                layoutAchievement.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(200)
                    .start()
            }
            .start()
    }
    
    private fun animateWaterDrop() {
        tvDropEmoji.animate()
            .scaleX(1.3f)
            .scaleY(1.3f)
            .setDuration(150)
            .withEndAction {
                tvDropEmoji.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(150)
                    .start()
            }
            .start()
    }
    
    private fun setupAnimations() {
        // Enhanced entrance animations with staggered effect
        view?.let { v ->
            v.alpha = 0f
            v.translationY = 80f
            
            // Main container fade in
            v.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(500)
                .setInterpolator(android.view.animation.DecelerateInterpolator())
                .start()
            
            // Animate progress section
            animateProgressSectionEntrance()
            
            // Animate quick add buttons with stagger
            animateQuickAddButtonsEntrance()
            
            // Start continuous water drop animation
            startWaterDropBreathing()
        }
        
        // Setup button interaction animations
        setupButtonAnimations()
    }
    
    private fun animateProgressSectionEntrance() {
        // Progress bar animation
        progressWater.alpha = 0f
        progressWater.scaleX = 0.8f
        progressWater.animate()
            .alpha(1f)
            .scaleX(1f)
            .setStartDelay(200)
            .setDuration(400)
            .setInterpolator(android.view.animation.OvershootInterpolator(0.5f))
            .start()
            
        // Progress text animation
        tvProgress.alpha = 0f
        tvProgress.translationX = -30f
        tvProgress.animate()
            .alpha(1f)
            .translationX(0f)
            .setStartDelay(300)
            .setDuration(300)
            .start()
            
        // Percentage text animation
        tvPercentage.alpha = 0f
        tvPercentage.translationX = 30f
        tvPercentage.animate()
            .alpha(1f)
            .translationX(0f)
            .setStartDelay(350)
            .setDuration(300)
            .start()
    }
    
    private fun animateQuickAddButtonsEntrance() {
        val buttons = listOf(btnAdd100, btnAdd250, btnAdd500, btnCustom)
        
        buttons.forEachIndexed { index, button ->
            button.alpha = 0f
            button.translationY = 40f
            button.scaleX = 0.8f
            button.scaleY = 0.8f
            
            button.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay((400 + index * 100).toLong())
                .setDuration(300)
                .setInterpolator(android.view.animation.OvershootInterpolator(0.3f))
                .start()
        }
    }
    
    private fun startWaterDropBreathing() {
        val breatheAnimation = ObjectAnimator.ofFloat(tvDropEmoji, "alpha", 0.6f, 1.0f)
        breatheAnimation.duration = 1500
        breatheAnimation.repeatMode = ObjectAnimator.REVERSE
        breatheAnimation.repeatCount = ObjectAnimator.INFINITE
        breatheAnimation.interpolator = android.view.animation.AccelerateDecelerateInterpolator()
        breatheAnimation.start()
    }
    
    private fun setupButtonAnimations() {
        val buttons = listOf(btnAdd100, btnAdd250, btnAdd500, btnCustom)
        
        buttons.forEach { button ->
            button.setOnTouchListener { v, event ->
                when (event.action) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        animateButtonPress(v as MaterialButton, true)
                    }
                    android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                        animateButtonPress(v as MaterialButton, false)
                    }
                }
                false
            }
        }
    }
    
    private fun animateButtonPress(button: MaterialButton, pressed: Boolean) {
        val scale = if (pressed) 0.95f else 1.0f
        val elevation = if (pressed) 6f else 2f
        
        val scaleX = ObjectAnimator.ofFloat(button, "scaleX", scale)
        val scaleY = ObjectAnimator.ofFloat(button, "scaleY", scale)
        val elevationAnim = ObjectAnimator.ofFloat(button, "elevation", elevation)
        
        val animatorSet = AnimatorSet()
        animatorSet.playTogether(scaleX, scaleY, elevationAnim)
        animatorSet.duration = 100
        animatorSet.start()
    }
    
    private fun animateWaterAddition(amount: Int) {
        // Create ripple effect for water addition
        val waterRipple = ObjectAnimator.ofFloat(progressWater, "scaleY", 1f, 1.1f, 1f)
        waterRipple.duration = 400
        waterRipple.interpolator = android.view.animation.BounceInterpolator()
        
        // Animate water drop with celebration
        val dropCelebration = AnimatorSet().apply {
            playSequentially(
                ObjectAnimator.ofFloat(tvDropEmoji, "scaleX", 1f, 1.5f).setDuration(200),
                ObjectAnimator.ofFloat(tvDropEmoji, "scaleX", 1.5f, 1f).setDuration(200)
            )
        }
        
        // Play animations together
        val celebrationSet = AnimatorSet()
        celebrationSet.playTogether(waterRipple, dropCelebration)
        celebrationSet.start()
    }
}