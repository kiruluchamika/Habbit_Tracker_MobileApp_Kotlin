package com.example.habbittrackerapp

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton

class WelcomeActivity : AppCompatActivity() {
    
    private lateinit var logoContainer: LinearLayout
    private lateinit var welcomeText: TextView
    private lateinit var subtitleText: TextView
    private lateinit var featuresContainer: LinearLayout
    private lateinit var getStartedButton: MaterialButton
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContentView(R.layout.activity_welcome)
        
        // Initialize views
        logoContainer = findViewById(R.id.logoContainer)
        welcomeText = findViewById(R.id.welcomeText)
        subtitleText = findViewById(R.id.subtitleText)
        featuresContainer = findViewById(R.id.featuresContainer)
        getStartedButton = findViewById(R.id.getStartedButton)
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        
        setupAnimations()
        setupClickListeners()
        
        // Auto-proceed after 4 seconds
        Handler(Looper.getMainLooper()).postDelayed({
            proceedToSignIn()
        }, 4000)
    }
    
    private fun setupAnimations() {
        // Initial state - hide all elements
        logoContainer.alpha = 0f
        logoContainer.scaleX = 0.8f
        logoContainer.scaleY = 0.8f
        
        welcomeText.alpha = 0f
        welcomeText.translationY = 50f
        
        subtitleText.alpha = 0f
        subtitleText.translationY = 30f
        
        featuresContainer.alpha = 0f
        featuresContainer.translationY = 40f
        
        getStartedButton.alpha = 0f
        getStartedButton.translationY = 30f
        getStartedButton.scaleX = 0.9f
        getStartedButton.scaleY = 0.9f
        
        // Start animations
        startEntranceAnimations()
    }
    
    private fun startEntranceAnimations() {
        val animatorSet = AnimatorSet()
        
        // Logo animation
        val logoScaleX = ObjectAnimator.ofFloat(logoContainer, "scaleX", 0.8f, 1.0f)
        val logoScaleY = ObjectAnimator.ofFloat(logoContainer, "scaleY", 0.8f, 1.0f)
        val logoAlpha = ObjectAnimator.ofFloat(logoContainer, "alpha", 0f, 1f)
        val logoAnimator = AnimatorSet().apply {
            playTogether(logoScaleX, logoScaleY, logoAlpha)
            duration = 800
            interpolator = OvershootInterpolator(1.2f)
        }
        
        // Welcome text animation
        val welcomeAlpha = ObjectAnimator.ofFloat(welcomeText, "alpha", 0f, 1f)
        val welcomeTranslateY = ObjectAnimator.ofFloat(welcomeText, "translationY", 50f, 0f)
        val welcomeAnimator = AnimatorSet().apply {
            playTogether(welcomeAlpha, welcomeTranslateY)
            duration = 600
            interpolator = AccelerateDecelerateInterpolator()
        }
        
        // Subtitle animation
        val subtitleAlpha = ObjectAnimator.ofFloat(subtitleText, "alpha", 0f, 1f)
        val subtitleTranslateY = ObjectAnimator.ofFloat(subtitleText, "translationY", 30f, 0f)
        val subtitleAnimator = AnimatorSet().apply {
            playTogether(subtitleAlpha, subtitleTranslateY)
            duration = 600
            interpolator = AccelerateDecelerateInterpolator()
        }
        
        // Features animation
        val featuresAlpha = ObjectAnimator.ofFloat(featuresContainer, "alpha", 0f, 1f)
        val featuresTranslateY = ObjectAnimator.ofFloat(featuresContainer, "translationY", 40f, 0f)
        val featuresAnimator = AnimatorSet().apply {
            playTogether(featuresAlpha, featuresTranslateY)
            duration = 600
            interpolator = AccelerateDecelerateInterpolator()
        }
        
        // Button animation
        val buttonAlpha = ObjectAnimator.ofFloat(getStartedButton, "alpha", 0f, 1f)
        val buttonTranslateY = ObjectAnimator.ofFloat(getStartedButton, "translationY", 30f, 0f)
        val buttonScaleX = ObjectAnimator.ofFloat(getStartedButton, "scaleX", 0.9f, 1.0f)
        val buttonScaleY = ObjectAnimator.ofFloat(getStartedButton, "scaleY", 0.9f, 1.0f)
        val buttonAnimator = AnimatorSet().apply {
            playTogether(buttonAlpha, buttonTranslateY, buttonScaleX, buttonScaleY)
            duration = 600
            interpolator = OvershootInterpolator(1.1f)
        }
        
        // Play animations in sequence
        animatorSet.playSequentially(
            logoAnimator,
            welcomeAnimator,
            subtitleAnimator,
            featuresAnimator,
            buttonAnimator
        )
        
        animatorSet.start()
        
        // Start floating animation for logo
        startFloatingAnimation()
    }
    
    private fun startFloatingAnimation() {
        val floatUp = ObjectAnimator.ofFloat(logoContainer, "translationY", 0f, -20f)
        val floatDown = ObjectAnimator.ofFloat(logoContainer, "translationY", -20f, 0f)
        
        val floatAnimator = AnimatorSet().apply {
            playSequentially(floatUp, floatDown)
            duration = 3000
            interpolator = AccelerateDecelerateInterpolator()
        }
        
        // Set repeat properties on individual animators
        floatUp.repeatCount = ObjectAnimator.INFINITE
        floatUp.repeatMode = ObjectAnimator.REVERSE
        floatDown.repeatCount = ObjectAnimator.INFINITE
        floatDown.repeatMode = ObjectAnimator.REVERSE
        
        // Start floating animation after logo entrance
        Handler(Looper.getMainLooper()).postDelayed({
            floatAnimator.start()
        }, 1000)
    }
    
    private fun setupClickListeners() {
        // Add ripple effect to button
        getStartedButton.setOnClickListener {
            // Add button press animation
            val scaleDownX = ObjectAnimator.ofFloat(getStartedButton, "scaleX", 1.0f, 0.95f)
            val scaleDownY = ObjectAnimator.ofFloat(getStartedButton, "scaleY", 1.0f, 0.95f)
            val scaleUpX = ObjectAnimator.ofFloat(getStartedButton, "scaleX", 0.95f, 1.0f)
            val scaleUpY = ObjectAnimator.ofFloat(getStartedButton, "scaleY", 0.95f, 1.0f)
            
            val pressAnimator = AnimatorSet().apply {
                playSequentially(
                    AnimatorSet().apply { playTogether(scaleDownX, scaleDownY) },
                    AnimatorSet().apply { playTogether(scaleUpX, scaleUpY) }
                )
                duration = 150
            }
            
            pressAnimator.start()
            
            // Proceed after animation
            Handler(Looper.getMainLooper()).postDelayed({
                proceedToSignIn()
            }, 150)
        }
    }
    
    private fun proceedToSignIn() {
        val intent = Intent(this, SignInActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
    
    override fun onBackPressed() {
        // Disable back button on welcome screen
        // User should complete the flow
    }
}