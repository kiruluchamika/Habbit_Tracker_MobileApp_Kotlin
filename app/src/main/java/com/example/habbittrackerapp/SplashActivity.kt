package com.example.habbittrackerapp

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.habbittrackerapp.auth.AuthManager

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        Handler(Looper.getMainLooper()).postDelayed({
            val prefs = getSharedPreferences("digicare_prefs", MODE_PRIVATE)
            val firstRun = prefs.getBoolean("first_run", true)
            val auth = AuthManager(this)

            when {
                firstRun -> {
                    // First time app launch - show onboarding
                    startActivity(Intent(this, OnboardingActivity::class.java))
                }
                auth.isSignedIn() -> {
                    // User is already signed in - go to main app
                    startActivity(Intent(this, MainActivity::class.java))
                }
                else -> {
                    // User needs to sign in - show welcome screen first
                    startActivity(Intent(this, WelcomeActivity::class.java))
                }
            }
            finish()
        }, 2000) // 2 seconds
    }
}
