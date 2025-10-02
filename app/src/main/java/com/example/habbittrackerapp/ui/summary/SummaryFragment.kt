package com.example.habbittrackerapp.ui.summary

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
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
        
        initViews(view)
        loadUserInfo(view)
        loadHabitsSummary(view)
        loadMoodSummary(view)
        loadHydrationSummary(view)
        setupCardClicks(view)
        
        // Start time updates
        updateHandler.post(updateTimeRunnable)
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
        
        view.findViewById<TextView>(R.id.tvHabitsCompleted)?.text = completedHabits.toString()
        view.findViewById<TextView>(R.id.tvHabitsTotal)?.text = totalHabits.toString()
        view.findViewById<TextView>(R.id.tvHabitsPercentage)?.text = "$percentage%"
        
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
        
        // Set today's mood emoji
        val moodEmoji = todayMood?.emoji ?: "😐"
        view.findViewById<TextView>(R.id.tvTodayMood)?.text = moodEmoji
        
        // Set entries count
        view.findViewById<TextView>(R.id.tvMoodEntries)?.text = thisWeekEntries.toString()
        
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
        
        view.findViewById<TextView>(R.id.tvHydrationCurrent)?.text = currentGlasses.toString()
        view.findViewById<TextView>(R.id.tvHydrationGoal)?.text = goalGlasses.toString()
        view.findViewById<TextView>(R.id.tvHydrationPercentage)?.text = "$percentage%"
        view.findViewById<ProgressBar>(R.id.progressHydration)?.progress = percentage
        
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
    
    private fun setupCardClicks(view: View) {
        // Habits card click
        view.findViewById<MaterialCardView>(R.id.cardHabitsSummary)?.setOnClickListener {
            navigateToHabits()
        }
        
        // Mood card click
        view.findViewById<MaterialCardView>(R.id.cardMoodSummary)?.setOnClickListener {
            navigateToMood()
        }
        
        // Hydration card click
        view.findViewById<MaterialCardView>(R.id.cardHydrationSummary)?.setOnClickListener {
            navigateToHydration()
        }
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
    
    // Interface for navigation
    interface SummaryNavigationListener {
        fun onNavigateToHabits()
        fun onNavigateToMood()
        fun onNavigateToHydration()
    }
}

