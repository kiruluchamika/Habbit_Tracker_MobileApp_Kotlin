package com.example.habbittrackerapp.ui.summary

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import com.example.habbittrackerapp.R
import com.example.habbittrackerapp.auth.AuthManager
import com.example.habbittrackerapp.data.Prefs
import com.example.habbittrackerapp.data.HydrationStore
import com.example.habbittrackerapp.data.MoodStore
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.*

class SummaryFragment : Fragment(R.layout.fragment_summary) {

    private lateinit var authManager: AuthManager
    private lateinit var prefs: Prefs
    private lateinit var moodStore: MoodStore
    private lateinit var hydrationStore: HydrationStore
    private lateinit var reminderStore: com.example.habbittrackerapp.data.ReminderStore
    
    private val dateFormat = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    
    private val updateHandler = Handler(Looper.getMainLooper())
    private val updateTimeRunnable = object : Runnable {
        override fun run() {
            updateDateTime()
            updateHandler.postDelayed(this, 60000) // Update every minute
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Initialize stores
        authManager = AuthManager(requireContext())
        prefs = Prefs(requireContext())
        moodStore = MoodStore(requireContext())
        hydrationStore = HydrationStore(requireContext())
        reminderStore = com.example.habbittrackerapp.data.ReminderStore(requireContext())
        
        initViews(view)
        loadUserInfo(view)
        loadHabitsSummary(view)
        loadMoodSummary(view)
        loadHydrationSummary(view)
        loadRemindersSummary(view)
        setupCardClicks(view)
        
        // Start time updates
        updateHandler.post(updateTimeRunnable)
        
        // Animate cards entrance
        animateCardsEntrance(view)
    }
    
    override fun onResume() {
        super.onResume()
        // Reload profile picture when returning from profile page
        view?.let { loadProfilePicture(it) }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        updateHandler.removeCallbacks(updateTimeRunnable)
    }
    
    private fun initViews(view: View) {
        updateDateTime()
        updateGreeting(view)
    }
    
    private fun updateDateTime() {
        view?.let {
            val currentDate = Date()
            it.findViewById<TextView>(R.id.tvCurrentDate)?.text = dateFormat.format(currentDate)
            it.findViewById<TextView>(R.id.tvCurrentTime)?.text = timeFormat.format(currentDate)
        }
    }
    
    private fun updateGreeting(view: View) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour < 12 -> "Good Morning"
            hour < 17 -> "Good Afternoon"
            hour < 21 -> "Good Evening"
            else -> "Good Night"
        }
        view.findViewById<TextView>(R.id.tvGreeting)?.text = greeting
    }
    
    private fun loadUserInfo(view: View) {
        val userName = authManager.name() ?: "User"
        view.findViewById<TextView>(R.id.tvUserName)?.text = userName
        
        // Load profile picture if exists
        loadProfilePicture(view)
    }
    
    private fun loadProfilePicture(view: View) {
        val profileStore = com.example.habbittrackerapp.data.ProfileStore(requireContext())
        val profile = profileStore.loadProfile()
        
        val profileImageView = view.findViewById<android.widget.ImageView>(R.id.ivProfileIcon)
        
        if (profile.profileImagePath.isNotEmpty()) {
            val file = java.io.File(profile.profileImagePath)
            if (file.exists()) {
                val bitmap = android.graphics.BitmapFactory.decodeFile(file.absolutePath)
                profileImageView?.setImageBitmap(bitmap)
                profileImageView?.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                // Remove tint when showing custom image
                profileImageView?.imageTintList = null
            }
        }
    }
    
    private fun loadHabitsSummary(view: View) {
        val habits = prefs.loadHabits()
        val completedHabits = habits.count { it.doneToday }
        val totalHabits = habits.size
        val percentage = if (totalHabits > 0) {
            (completedHabits * 100) / totalHabits
        } else {
            0
        }
        
        // Animate numbers
        animateNumber(view.findViewById(R.id.tvHabitsCompleted), completedHabits)
        animateNumber(view.findViewById(R.id.tvHabitsTotal), totalHabits)
        animateNumber(view.findViewById(R.id.tvHabitsPercentage), percentage, suffix = "%")
        
        // Update subtitle
        val subtitle = when {
            totalHabits == 0 -> "Start building habits"
            percentage == 100 -> "Perfect! All done today! 🎉"
            percentage >= 75 -> "Almost there! Keep going! 💪"
            percentage >= 50 -> "Halfway there! You got this! 🚀"
            percentage > 0 -> "Good start! Keep pushing! ⭐"
            else -> "Let's get started today!"
        }
        view.findViewById<TextView>(R.id.tvHabitsSubtitle)?.text = subtitle
    }
    
    private fun loadMoodSummary(view: View) {
        val todayMood = moodStore.getTodayMood()
        val thisWeekEntries = moodStore.getThisWeekEntries().size
        
        // Set today's mood emoji with scale animation
        val moodEmoji = todayMood?.emoji ?: "😐"
        view.findViewById<TextView>(R.id.tvTodayMood)?.let { tv ->
            tv.text = moodEmoji
            // Pulse animation for mood emoji
            tv.scaleX = 0f
            tv.scaleY = 0f
            tv.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(500)
                .setInterpolator(OvershootInterpolator())
                .setStartDelay(300)
                .start()
        }
        
        // Animate entries count
        animateNumber(view.findViewById(R.id.tvMoodEntries), thisWeekEntries)
        
        // Update subtitle
        val subtitle = when {
            todayMood == null -> "How are you feeling today?"
            thisWeekEntries >= 7 -> "Great tracking! 7 days logged! 🌟"
            thisWeekEntries >= 5 -> "Excellent! Keep logging daily! 📝"
            thisWeekEntries >= 3 -> "Good progress this week! 👍"
            else -> "Keep tracking your mood! 💭"
        }
        view.findViewById<TextView>(R.id.tvMoodSubtitle)?.text = subtitle
    }
    
    private fun loadHydrationSummary(view: View) {
        val settings = hydrationStore.loadSettings()
        val todayTotal = hydrationStore.getTodayTotal()
        val currentGlasses = (todayTotal / settings.cupSize)
        val goalGlasses = (settings.dailyGoal / settings.cupSize)
        val percentage = if (goalGlasses > 0) {
            ((currentGlasses * 100) / goalGlasses).coerceAtMost(100)
        } else {
            0
        }
        
        // Animate numbers
        animateNumber(view.findViewById(R.id.tvHydrationCurrent), currentGlasses)
        animateNumber(view.findViewById(R.id.tvHydrationGoal), goalGlasses)
        animateNumber(view.findViewById(R.id.tvHydrationPercentage), percentage, suffix = "%")
        
        // Animate progress bar
        view.findViewById<ProgressBar>(R.id.progressHydration)?.let { progressBar ->
            progressBar.progress = 0
            ObjectAnimator.ofInt(progressBar, "progress", 0, percentage).apply {
                duration = 1000
                startDelay = 400
                interpolator = DecelerateInterpolator()
                start()
            }
        }
        
        // Update subtitle
        val subtitle = when {
            percentage >= 100 -> "Goal achieved! Stay hydrated! 🎉"
            percentage >= 75 -> "Almost there! Keep drinking! 💧"
            percentage >= 50 -> "Halfway to your goal! 💪"
            percentage > 0 -> "Good start! Keep going! 🚰"
            else -> "Start hydrating today!"
        }
        view.findViewById<TextView>(R.id.tvHydrationSubtitle)?.text = subtitle
    }
    
    private fun loadRemindersSummary(view: View) {
        val events = reminderStore.getEventReminders()
        val weeklySlots = reminderStore.getWeeklySlots()
        
        val activeEvents = events.count { !it.isCompleted }
        val activeWeeklyPlans = weeklySlots.count { it.isActive }
        
        // Animate numbers
        animateNumber(view.findViewById(R.id.tvEventsCount), activeEvents)
        animateNumber(view.findViewById(R.id.tvWeeklyPlansCount), activeWeeklyPlans)
        
        // Update subtitle
        val subtitle = when {
            activeEvents == 0 && activeWeeklyPlans == 0 -> "Add your first reminder"
            activeEvents + activeWeeklyPlans >= 10 -> "Fully scheduled! 📅"
            activeEvents + activeWeeklyPlans >= 5 -> "Good planning! 👍"
            else -> "Stay on schedule"
        }
        view.findViewById<TextView>(R.id.tvRemindersSubtitle)?.text = subtitle
    }
    
    private fun animateNumber(textView: TextView?, targetValue: Int, suffix: String = "") {
        textView?.let { tv ->
            val animator = android.animation.ValueAnimator.ofInt(0, targetValue)
            animator.duration = 800
            animator.startDelay = 200
            animator.interpolator = DecelerateInterpolator()
            animator.addUpdateListener { animation ->
                tv.text = "${animation.animatedValue}$suffix"
            }
            animator.start()
        }
    }
    
    private fun setupCardClicks(view: View) {
        // Profile button click with animation
        view.findViewById<MaterialCardView>(R.id.btnProfile)?.setOnClickListener { button ->
            animateButtonClick(button) {
                navigateToSettings()
            }
        }
        
        // Habits card click with animation
        view.findViewById<MaterialCardView>(R.id.cardHabitsSummary)?.setOnClickListener { card ->
            animateCardClick(card) {
                navigateToHabits()
            }
        }
        
        // Mood card click with animation
        view.findViewById<MaterialCardView>(R.id.cardMoodSummary)?.setOnClickListener { card ->
            animateCardClick(card) {
                navigateToMood()
            }
        }
        
        // Hydration card click with animation
        view.findViewById<MaterialCardView>(R.id.cardHydrationSummary)?.setOnClickListener { card ->
            animateCardClick(card) {
                navigateToHydration()
            }
        }
        
        // Reminders card click with animation
        view.findViewById<MaterialCardView>(R.id.cardRemindersSummary)?.setOnClickListener { card ->
            animateCardClick(card) {
                navigateToReminders()
            }
        }
    }
    
    private fun animateCardClick(view: View, onComplete: () -> Unit) {
        // Scale down animation
        val scaleDownX = ObjectAnimator.ofFloat(view, "scaleX", 1f, 0.95f)
        val scaleDownY = ObjectAnimator.ofFloat(view, "scaleY", 1f, 0.95f)
        
        // Scale up animation
        val scaleUpX = ObjectAnimator.ofFloat(view, "scaleX", 0.95f, 1f)
        val scaleUpY = ObjectAnimator.ofFloat(view, "scaleY", 0.95f, 1f)
        
        val scaleDown = AnimatorSet().apply {
            playTogether(scaleDownX, scaleDownY)
            duration = 100
            interpolator = DecelerateInterpolator()
        }
        
        val scaleUp = AnimatorSet().apply {
            playTogether(scaleUpX, scaleUpY)
            duration = 100
            interpolator = OvershootInterpolator()
        }
        
        scaleDown.start()
        scaleDown.addListener(object : android.animation.Animator.AnimatorListener {
            override fun onAnimationStart(animation: android.animation.Animator) {}
            override fun onAnimationEnd(animation: android.animation.Animator) {
                scaleUp.start()
                Handler(Looper.getMainLooper()).postDelayed({
                    onComplete()
                }, 100)
            }
            override fun onAnimationCancel(animation: android.animation.Animator) {}
            override fun onAnimationRepeat(animation: android.animation.Animator) {}
        })
    }
    
    private fun animateCardsEntrance(view: View) {
        val container = view.findViewById<LinearLayout>(R.id.summaryContainer)
        
        // Animate each card with staggered delay
        val cards = listOf<View?>(
            container.getChildAt(0), // Header
            view.findViewById(R.id.cardHabitsSummary),
            view.findViewById(R.id.cardMoodSummary),
            view.findViewById(R.id.cardHydrationSummary),
            view.findViewById(R.id.cardRemindersSummary)
        )
        
        cards.forEachIndexed { index, card ->
            card?.let {
                // Set initial state
                it.alpha = 0f
                it.translationY = 50f
                
                // Animate in with delay
                it.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(400)
                    .setStartDelay((index * 100).toLong())
                    .setInterpolator(DecelerateInterpolator())
                    .start()
            }
        }
    }
    
    private fun animateButtonClick(view: View, onComplete: () -> Unit) {
        // Pulse animation for button
        val scaleX = ObjectAnimator.ofFloat(view, "scaleX", 1f, 0.9f, 1.1f, 1f)
        val scaleY = ObjectAnimator.ofFloat(view, "scaleY", 1f, 0.9f, 1.1f, 1f)
        
        val pulseAnimation = AnimatorSet().apply {
            playTogether(scaleX, scaleY)
            duration = 300
            interpolator = OvershootInterpolator()
        }
        
        pulseAnimation.start()
        Handler(Looper.getMainLooper()).postDelayed({
            onComplete()
        }, 200)
    }
    
    private fun navigateToHabits() {
        (activity as? SummaryNavigationListener)?.onNavigateToHabits()
    }
    
    private fun navigateToMood() {
        (activity as? SummaryNavigationListener)?.onNavigateToMood()
    }
    
    private fun navigateToHydration() {
        (activity as? SummaryNavigationListener)?.onNavigateToHydration()
    }
    
    private fun navigateToReminders() {
        (activity as? SummaryNavigationListener)?.onNavigateToReminders()
    }
    
    private fun navigateToSettings() {
        // Navigate to profile page
        val profileFragment = com.example.habbittrackerapp.ui.profile.ProfileFragment()
        parentFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.navHost, profileFragment)
            .addToBackStack(null)
            .commit()
    }
    
    // Interface for navigation
    interface SummaryNavigationListener {
        fun onNavigateToHabits()
        fun onNavigateToMood()
        fun onNavigateToHydration()
        fun onNavigateToReminders()
    }
}

