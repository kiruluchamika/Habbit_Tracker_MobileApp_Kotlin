package com.example.habbittrackerapp.ui.mood

import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.Dialog
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.data.MoodEntry
import com.example.habbittrackerapp.data.MoodStore
import com.example.habbittrackerapp.auth.AuthManager
import com.example.habbittrackerapp.widget.WidgetUpdateHelper
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random

class ModernMoodFragment : Fragment(R.layout.fragment_mood_modern) {

    private lateinit var store: MoodStore
    private lateinit var adapter: ModernMoodAdapter
    private lateinit var auth: AuthManager

    // Views
    private lateinit var tvWelcome: TextView
    private lateinit var tvUserName: TextView
    private lateinit var tvCurrentDate: TextView
    private lateinit var layoutTodayMood: LinearLayout
    private lateinit var tvTodayMoodEmoji: TextView
    private lateinit var tvTodayMoodName: TextView
    private lateinit var tvTodayMoodTime: TextView
    private lateinit var btnCalendar: MaterialCardView
    private lateinit var tvWeeklyAverage: TextView
    private lateinit var tvMoodInsights: TextView
    private lateinit var weekChart: MoodWeekChart
    private lateinit var weekDaysStrip: LinearLayout
    private lateinit var emptyState: LinearLayout
    private lateinit var rvMoodEntries: RecyclerView
    private lateinit var fabAddNote: FloatingActionButton
    private lateinit var btnFilter: com.google.android.material.button.MaterialButton

    // Mood Selection Cards
    private lateinit var moodAwesome: MaterialCardView
    private lateinit var moodGood: MaterialCardView
    private lateinit var moodOkay: MaterialCardView
    private lateinit var moodBad: MaterialCardView
    private lateinit var moodTerrible: MaterialCardView

    private var entries = mutableListOf<MoodEntry>()
    private var settings = MoodStore.MoodSettings()
    private val dateFormat = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())
    private val calendarDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        initializeViews(view)
        setupStore()
        setupRecyclerView()
        setupClickListeners()
        setupAnimations()
        loadData()
        updateUI()
    }

    override fun onResume() {
        super.onResume()
        // Refresh user greeting when returning to the page
        updateUserGreeting()
    }

    private fun initializeViews(view: View) {
        tvWelcome = view.findViewById(R.id.tvWelcome)
        tvUserName = view.findViewById(R.id.tvUserName)
        tvCurrentDate = view.findViewById(R.id.tvCurrentDate)
        layoutTodayMood = view.findViewById(R.id.layoutTodayMood)
        tvTodayMoodEmoji = view.findViewById(R.id.tvTodayMoodEmoji)
        tvTodayMoodName = view.findViewById(R.id.tvTodayMoodName)
        tvTodayMoodTime = view.findViewById(R.id.tvTodayMoodTime)
        btnCalendar = view.findViewById(R.id.btnCalendar)
        tvWeeklyAverage = view.findViewById(R.id.tvWeeklyAverage)
        tvMoodInsights = view.findViewById(R.id.tvMoodInsights)
        weekChart = view.findViewById(R.id.weekChart)
        weekDaysStrip = view.findViewById(R.id.weekDaysStrip)
        emptyState = view.findViewById(R.id.emptyState)
        rvMoodEntries = view.findViewById(R.id.rvMoodEntries)
        fabAddNote = view.findViewById(R.id.fabAddNote)
        btnFilter = view.findViewById(R.id.btnFilter)

        // Mood selection cards
        moodAwesome = view.findViewById(R.id.moodAwesome)
        moodGood = view.findViewById(R.id.moodGood)
        moodOkay = view.findViewById(R.id.moodOkay)
        moodBad = view.findViewById(R.id.moodBad)
        moodTerrible = view.findViewById(R.id.moodTerrible)
    }

    private fun setupStore() {
        store = MoodStore(requireContext())
        auth = AuthManager(requireContext())
        settings = store.loadSettings()
        
        // Set personalized greeting and name
        val userName = auth.name() ?: "User"
        val firstName = userName.split(" ").firstOrNull() ?: userName
        
        // Update welcome message with personalized greeting
        updateUserGreeting()
    }
    
    private fun updateUserGreeting() {
        val userName = auth.name() ?: "User"
        val firstName = userName.split(" ").firstOrNull() ?: userName
        tvWelcome.text = "Hello, $firstName!"
        tvUserName.text = "How are you feeling today?"
    }

    private fun setupRecyclerView() {
        adapter = ModernMoodAdapter(
            onItemClick = { entry -> editMoodEntry(entry) },
            onItemLongClick = { entry -> showMoodOptions(entry) }
        )
        
        rvMoodEntries.layoutManager = LinearLayoutManager(requireContext())
        rvMoodEntries.adapter = adapter
        rvMoodEntries.isNestedScrollingEnabled = false
    }

    private fun setupClickListeners() {
        // Calendar button
        btnCalendar.setOnClickListener {
            animateClick(btnCalendar) {
                showMoodCalendar()
            }
        }

        // Mood selection cards
        moodAwesome.setOnClickListener { selectMood(5, "😍", "Awesome") }
        moodGood.setOnClickListener { selectMood(4, "😊", "Good") }
        moodOkay.setOnClickListener { selectMood(3, "😐", "Okay") }
        moodBad.setOnClickListener { selectMood(2, "😔", "Bad") }
        moodTerrible.setOnClickListener { selectMood(1, "😢", "Terrible") }

        // FAB for adding note
        fabAddNote.setOnClickListener { 
            showAddNoteDialog()
        }

        // Filter button
        btnFilter.setOnClickListener {
            // TODO: Implement filter functionality
            showFilterDialog()
        }
    }

    private fun setupAnimations() {
        // Enhanced entrance animations with staggered effect
        view?.let { v ->
            v.alpha = 0f
            v.translationY = 100f
            
            // Fade in the main container
            v.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(500)
                .setInterpolator(android.view.animation.DecelerateInterpolator())
                .start()
                
            // Staggered animation for mood cards
            animateMoodCardsEntrance()
            
            // Animate calendar button with delay
            btnCalendar.alpha = 0f
            btnCalendar.translationX = -50f
            btnCalendar.animate()
                .alpha(1f)
                .translationX(0f)
                .setStartDelay(300)
                .setDuration(400)
                .setInterpolator(android.view.animation.DecelerateInterpolator())
                .start()
        }

        // Setup mood card animations
        setupMoodCardAnimations()
    }
    
    private fun animateMoodCardsEntrance() {
        val moodCards = listOf(moodAwesome, moodGood, moodOkay, moodBad, moodTerrible)
        
        moodCards.forEachIndexed { index, card ->
            card.alpha = 0f
            card.translationY = 50f
            card.scaleX = 0.8f
            card.scaleY = 0.8f
            
            card.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay((index * 100).toLong())
                .setDuration(300)
                .setInterpolator(android.view.animation.OvershootInterpolator(0.5f))
                .start()
        }
    }

    private fun setupMoodCardAnimations() {
        val moodCards = listOf(moodAwesome, moodGood, moodOkay, moodBad, moodTerrible)
        
        moodCards.forEach { card ->
            // Enhanced hover effect
            card.setOnTouchListener { v, event ->
                when (event.action) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        animateCardPress(v as MaterialCardView, true)
                        // Add ripple effect simulation
                        animateCardRipple(v)
                    }
                    android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                        animateCardPress(v as MaterialCardView, false)
                    }
                }
                false
            }
            
            // Add subtle breathing animation
            startBreathingAnimation(card)
        }
    }
    
    private fun animateCardRipple(card: MaterialCardView) {
        // Create a subtle glow effect with scale
        card.animate()
            .scaleX(1.05f)
            .scaleY(1.05f)
            .setDuration(150)
            .withEndAction {
                card.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(150)
                    .start()
            }
            .start()
    }
    
    private fun startBreathingAnimation(card: MaterialCardView) {
        val breatheIn = ObjectAnimator.ofFloat(card, "alpha", 0.7f, 1.0f)
        breatheIn.duration = 2000
        breatheIn.repeatMode = ObjectAnimator.REVERSE
        breatheIn.repeatCount = ObjectAnimator.INFINITE
        breatheIn.interpolator = android.view.animation.AccelerateDecelerateInterpolator()
        breatheIn.start()
    }

    private fun animateCardPress(card: MaterialCardView, pressed: Boolean) {
        val scale = if (pressed) 0.95f else 1.0f
        
        val scaleX = ObjectAnimator.ofFloat(card, "scaleX", scale)
        val scaleY = ObjectAnimator.ofFloat(card, "scaleY", scale)
        
        val animatorSet = AnimatorSet()
        animatorSet.playTogether(scaleX, scaleY)
        animatorSet.duration = 100
        animatorSet.start()
    }

    private fun animateClick(view: View, action: () -> Unit) {
        val scaleDown = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(view, "scaleX", 0.9f),
                ObjectAnimator.ofFloat(view, "scaleY", 0.9f)
            )
            duration = 100
        }
        
        val scaleUp = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(view, "scaleX", 1.0f),
                ObjectAnimator.ofFloat(view, "scaleY", 1.0f)
            )
            duration = 100
        }
        
        scaleDown.start()
        view.postDelayed({
            scaleUp.start()
            action()
        }, 100)
    }

    private fun selectMood(score: Int, emoji: String, moodName: String) {
        val moodCard = when (score) {
            5 -> moodAwesome
            4 -> moodGood
            3 -> moodOkay
            2 -> moodBad
            1 -> moodTerrible
            else -> return
        }

        // Enhanced selection animation with success effect
        animateMoodSelection(moodCard)
        
        // Create mood entry
        val entry = MoodEntry(
            id = UUID.randomUUID().toString(),
            date = calendarDateFormat.format(Date()),
            emoji = emoji,
            score = score,
            timeMillis = System.currentTimeMillis()
        )

        // Check if mood already exists for today
        val todayKey = calendarDateFormat.format(Date())
        val existingEntry = entries.find { it.date == todayKey }

        if (existingEntry != null) {
            showUpdateMoodDialog(entry) { shouldUpdate ->
                if (shouldUpdate) {
                    updateMoodEntry(existingEntry, entry)
                }
            }
        } else {
            saveMoodEntry(entry)
            showMoodSavedFeedback(moodName)
        }
    }
    
    private fun animateMoodSelection(moodCard: MaterialCardView) {
        // Multi-stage selection animation
        val pulseScale = 1.1f
        val finalScale = 1.0f
        
        // Stage 1: Press down
        val pressDown = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(moodCard, "scaleX", 0.9f),
                ObjectAnimator.ofFloat(moodCard, "scaleY", 0.9f)
            )
            duration = 100
        }
        
        // Stage 2: Pulse out (success indication)
        val pulseOut = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(moodCard, "scaleX", pulseScale),
                ObjectAnimator.ofFloat(moodCard, "scaleY", pulseScale),
                ObjectAnimator.ofFloat(moodCard, "alpha", 0.8f, 1.0f)
            )
            duration = 200
            interpolator = android.view.animation.OvershootInterpolator()
        }
        
        // Stage 3: Settle back
        val settleBack = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(moodCard, "scaleX", finalScale),
                ObjectAnimator.ofFloat(moodCard, "scaleY", finalScale)
            )
            duration = 150
            interpolator = android.view.animation.DecelerateInterpolator()
        }
        
        // Execute animation sequence
        pressDown.start()
        pressDown.addListener(object : Animator.AnimatorListener {
            override fun onAnimationStart(animation: Animator) {}
            override fun onAnimationCancel(animation: Animator) {}
            override fun onAnimationRepeat(animation: Animator) {}
            override fun onAnimationEnd(animation: Animator) {
                pulseOut.start()
                pulseOut.addListener(object : Animator.AnimatorListener {
                    override fun onAnimationStart(animation: Animator) {}
                    override fun onAnimationCancel(animation: Animator) {}
                    override fun onAnimationRepeat(animation: Animator) {}
                    override fun onAnimationEnd(animation: Animator) {
                        settleBack.start()
                    }
                })
            }
        })
    }

    private fun saveMoodEntry(entry: MoodEntry) {
        entries.add(entry)
        store.save(entries)
        updateUI()
        
        // Update widget in real-time
        WidgetUpdateHelper.updateAllWidgets(requireContext())
        
        // Animate new entry appearance
        rvMoodEntries.scrollToPosition(0)
    }

    private fun updateMoodEntry(existing: MoodEntry, new: MoodEntry) {
        val index = entries.indexOf(existing)
        if (index != -1) {
            entries[index] = new.copy(id = existing.id)
            store.save(entries)
            updateUI()
            
            // Update widget in real-time
            WidgetUpdateHelper.updateAllWidgets(requireContext())
        }
    }

    private fun showMoodSavedFeedback(moodName: String) {
        view?.let { v ->
            // Create a celebration animation
            val celebrationView = TextView(requireContext()).apply {
                text = "🎉 $moodName mood saved! 🎉"
                textSize = 16f
                setTextColor(requireContext().getColor(R.color.colorPrimary))
                gravity = android.view.Gravity.CENTER
                alpha = 0f
                translationY = -50f
            }
            
            // Add to parent temporarily
            (v as? android.view.ViewGroup)?.addView(celebrationView)
            
            // Animate celebration
            celebrationView.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(300)
                .withEndAction {
                    celebrationView.animate()
                        .alpha(0f)
                        .translationY(-50f)
                        .setDuration(300)
                        .setStartDelay(1000)
                        .withEndAction {
                            (v as? android.view.ViewGroup)?.removeView(celebrationView)
                        }
                }
            
            // Also show snackbar
            Snackbar.make(v, "Mood saved: $moodName", Snackbar.LENGTH_SHORT)
                .setBackgroundTint(requireContext().getColor(R.color.colorPrimary))
                .show()
        }
    }

    private fun showUpdateMoodDialog(newEntry: MoodEntry, callback: (Boolean) -> Unit) {
        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Update Today's Mood?")
            .setMessage("You already have a mood entry for today. Do you want to update it?")
            .setPositiveButton("Update") { _, _ -> callback(true) }
            .setNegativeButton("Cancel") { _, _ -> callback(false) }
            .show()
    }

    private fun showMoodCalendar() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_mood_calendar)
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        
        val moodCalendarView = dialog.findViewById<MoodCalendarView>(R.id.moodCalendarView)
        val btnClose = dialog.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnCloseCalendar)
        val btnPrevMonth = dialog.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnPrevMonth)
        val btnNextMonth = dialog.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnNextMonth)
        val cardSelectedDate = dialog.findViewById<MaterialCardView>(R.id.cardSelectedDate)
        val tvSelectedDate = dialog.findViewById<TextView>(R.id.tvSelectedDate)
        val layoutMoodForDate = dialog.findViewById<LinearLayout>(R.id.layoutMoodForDate)
        val tvDateEmoji = dialog.findViewById<TextView>(R.id.tvDateEmoji)
        val tvDateMoodName = dialog.findViewById<TextView>(R.id.tvDateMoodName)
        val tvDateNote = dialog.findViewById<TextView>(R.id.tvDateNote)
        val tvNoMoodForDate = dialog.findViewById<TextView>(R.id.tvNoMoodForDate)

        // Set current mood entries to the calendar
        moodCalendarView.setMoodEntries(entries)
        
        // Current month tracking
        val currentCalendar = Calendar.getInstance()
        
        btnClose.setOnClickListener { dialog.dismiss() }
        
        btnPrevMonth.setOnClickListener {
            currentCalendar.add(Calendar.MONTH, -1)
            moodCalendarView.setCurrentMonth(
                currentCalendar.get(Calendar.YEAR),
                currentCalendar.get(Calendar.MONTH)
            )
        }
        
        btnNextMonth.setOnClickListener {
            currentCalendar.add(Calendar.MONTH, 1)
            moodCalendarView.setCurrentMonth(
                currentCalendar.get(Calendar.YEAR),
                currentCalendar.get(Calendar.MONTH)
            )
        }

        moodCalendarView.onDateSelected = { selectedDateStr, moodEntry ->
            val displayDateStr = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
                .format(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(selectedDateStr))
            
            tvSelectedDate.text = displayDateStr
            cardSelectedDate.visibility = View.VISIBLE

            if (moodEntry != null) {
                layoutMoodForDate.visibility = View.VISIBLE
                tvNoMoodForDate.visibility = View.GONE
                
                tvDateEmoji.text = moodEntry.emoji
                tvDateMoodName.text = getMoodName(moodEntry.score)
                
                if (moodEntry.note.isNullOrBlank()) {
                    tvDateNote.visibility = View.GONE
                } else {
                    tvDateNote.visibility = View.VISIBLE
                    tvDateNote.text = moodEntry.note
                }
            } else {
                layoutMoodForDate.visibility = View.GONE
                tvNoMoodForDate.visibility = View.VISIBLE
            }
        }

        dialog.show()
    }

    private fun showAddNoteDialog() {
        val todayKey = calendarDateFormat.format(Date())
        val todayEntry = entries.find { it.date == todayKey }
        
        if (todayEntry == null) {
            Snackbar.make(requireView(), "Please select a mood first", Snackbar.LENGTH_SHORT).show()
            return
        }

        val dialog = BottomSheetDialog(requireContext())
        val view = layoutInflater.inflate(R.layout.dialog_add_note, null)
        
        val etNote = view.findViewById<EditText>(R.id.etNote)
        val btnSave = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSaveNote)
        val btnCancel = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnCancelNote)
        
        etNote.setText(todayEntry.note ?: "")
        
        btnSave.setOnClickListener {
            val note = etNote.text.toString().trim()
            val updatedEntry = todayEntry.copy(note = note.ifBlank { null })
            updateMoodEntry(todayEntry, updatedEntry)
            dialog.dismiss()
            Snackbar.make(requireView(), "Note updated", Snackbar.LENGTH_SHORT).show()
        }
        
        btnCancel.setOnClickListener { dialog.dismiss() }
        
        dialog.setContentView(view)
        dialog.show()
    }

    private fun showFilterDialog() {
        // TODO: Implement filter dialog
        Snackbar.make(requireView(), "Filter coming soon!", Snackbar.LENGTH_SHORT).show()
    }

    private fun editMoodEntry(entry: MoodEntry) {
        // TODO: Implement edit functionality
        Snackbar.make(requireView(), "Edit: ${entry.emoji}", Snackbar.LENGTH_SHORT).show()
    }

    private fun showMoodOptions(entry: MoodEntry) {
        android.app.AlertDialog.Builder(requireContext())
            .setTitle(entry.emoji + " " + getMoodName(entry.score))
            .setItems(arrayOf("Edit", "Delete")) { _, which ->
                when (which) {
                    0 -> editMoodEntry(entry)
                    1 -> deleteMoodEntry(entry)
                }
            }
            .show()
    }

    private fun deleteMoodEntry(entry: MoodEntry) {
        entries.remove(entry)
        store.save(entries)
        updateUI()
        
        Snackbar.make(requireView(), "Mood deleted", Snackbar.LENGTH_LONG)
            .setAction("UNDO") {
                entries.add(entry)
                store.save(entries)
                updateUI()
            }
            .show()
    }

    private fun loadData() {
        entries = store.load()
    }

    private fun updateUI() {
        // Update date
        tvCurrentDate.text = dateFormat.format(Date())
        
        // Update user name (you can customize this)
        tvUserName.text = getRandomGreeting()
        
        // Update today's mood summary
        updateTodayMoodSummary()
        
        // Update adapter
        adapter.updateItems(entries)
        
        // Show/hide empty state
        emptyState.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
        
        // Update weekly average
        updateWeeklyAverage()
        
        // Update mood insights
        tvMoodInsights.text = calculateMoodInsights()
        
        // Update week chart
        val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        weekChart.setMoodData(entries, dayLabels)
        
        // Update week days strip
        updateWeekDaysStrip()
    }

    private fun updateWeeklyAverage() {
        val calendar = Calendar.getInstance()
        val weekEntries = mutableListOf<MoodEntry>()
        
        // Get last 7 days
        for (i in 0 until 7) {
            val dateStr = calendarDateFormat.format(calendar.time)
            entries.find { it.date == dateStr }?.let { weekEntries.add(it) }
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        
        if (weekEntries.isNotEmpty()) {
            val average = weekEntries.map { it.score }.average()
            val emoji = getEmojiForScore(average.toInt())
            tvWeeklyAverage.text = "Avg: $emoji ${String.format("%.1f", average)}"
        } else {
            tvWeeklyAverage.text = "Avg: -- --"
        }
    }

    private fun updateTodayMoodSummary() {
        val todayKey = calendarDateFormat.format(Date())
        val todayEntry = entries.find { it.date == todayKey }
        
        if (todayEntry != null) {
            layoutTodayMood.visibility = View.VISIBLE
            tvTodayMoodEmoji.text = todayEntry.emoji
            tvTodayMoodName.text = getMoodName(todayEntry.score)
            
            val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
            tvTodayMoodTime.text = timeFormat.format(Date(todayEntry.timeMillis))
        } else {
            layoutTodayMood.visibility = View.GONE
        }
    }

    private fun updateWeekDaysStrip() {
        weekDaysStrip.removeAllViews()
        val calendar = Calendar.getInstance()
        
        for (i in 6 downTo 0) {
            val dayCalendar = Calendar.getInstance()
            dayCalendar.add(Calendar.DAY_OF_YEAR, -i)
            
            val dateStr = calendarDateFormat.format(dayCalendar.time)
            val dayStr = SimpleDateFormat("E", Locale.getDefault()).format(dayCalendar.time)
            val entry = entries.find { it.date == dateStr }
            
            val dayView = layoutInflater.inflate(R.layout.item_week_day, weekDaysStrip, false)
            val tvDay = dayView.findViewById<TextView>(R.id.tvDay)
            val tvEmoji = dayView.findViewById<TextView>(R.id.tvDayEmoji)
            
            tvDay.text = dayStr
            tvEmoji.text = entry?.emoji ?: "⭕"
            
            weekDaysStrip.addView(dayView)
        }
    }

    private fun getRandomGreeting(): String {
        val greetings = listOf("John", "Sarah", "Alex", "Emma", "User")
        return greetings.random()
    }

    private fun getMoodName(score: Int): String {
        return when (score) {
            5 -> "Awesome"
            4 -> "Good"
            3 -> "Okay"
            2 -> "Bad"
            1 -> "Terrible"
            else -> "Unknown"
        }
    }

    private fun getEmojiForScore(score: Int): String {
        return when (score) {
            5 -> "😍"
            4 -> "😊"
            3 -> "😐"
            2 -> "😔"
            1 -> "😢"
            else -> "❓"
        }
    }

    private fun calculateMoodInsights(): String {
        if (entries.isEmpty()) return "Start tracking to see insights!"
        
        val calendar = Calendar.getInstance()
        val weekEntries = mutableListOf<MoodEntry>()
        
        // Get last 7 days
        for (i in 0 until 7) {
            val dateStr = calendarDateFormat.format(calendar.time)
            entries.find { it.date == dateStr }?.let { weekEntries.add(it) }
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        
        if (weekEntries.isEmpty()) return "No mood data this week"
        
        val averageScore = weekEntries.map { it.score }.average()
        val streak = calculateCurrentStreak()
        val mostCommonMood = weekEntries.groupBy { it.score }
            .maxByOrNull { it.value.size }?.key ?: 3
        
        return when {
            averageScore >= 4.5 -> "🌟 Amazing week! You're on fire with $streak days streak!"
            averageScore >= 3.5 -> "😊 Great week overall! Keep up the positive vibes!"
            averageScore >= 2.5 -> "😐 Mixed feelings this week. Tomorrow is a new day!"
            else -> "🤗 Tough week? Remember, you're stronger than you think!"
        }
    }
    
    private fun calculateCurrentStreak(): Int {
        if (entries.isEmpty()) return 0
        
        val sortedEntries = entries.sortedByDescending { it.date }
        var streak = 0
        val calendar = Calendar.getInstance()
        
        for (i in 0 until 30) { // Check last 30 days max
            val dateStr = calendarDateFormat.format(calendar.time)
            val entry = sortedEntries.find { it.date == dateStr }
            
            if (entry != null && entry.score >= 4) { // Good or Awesome mood
                streak++
            } else if (i == 0) {
                // If today doesn't have a good mood, streak is 0
                break
            } else if (entry != null) {
                // Found an entry but it's not good mood
                break
            }
            
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        
        return streak
    }
}