package com.example.habbittrackerapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.button.MaterialButton

class OnboardingActivity : AppCompatActivity() {

    private lateinit var pager: ViewPager2
    private lateinit var dots: LinearLayout
    private lateinit var btnBack: MaterialButton
    private lateinit var btnSkip: MaterialButton
    private lateinit var btnNext: MaterialButton

    private val items by lazy {
        listOf(
            OnboardingItem(
                imageRes = R.drawable.illus_habits, // replace with your vector/PNG
                title = "BUILD HEALTHY HABITS",
                subtitle = "Add, check off, and track your daily routines to stay consistent."
            ),
            OnboardingItem(
                imageRes = R.drawable.illus_mood,
                title = "TRACK YOUR MOOD",
                subtitle = "Log how you feel with emojis and notes. See patterns over time."
            ),
            OnboardingItem(
                imageRes = R.drawable.illus_water,
                title = "STAY HYDRATED",
                subtitle = "Get gentle reminders, log sips, and reach your daily goal."
            )
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        pager = findViewById(R.id.pager)
        dots = findViewById(R.id.dots)
        btnBack = findViewById(R.id.btnBack)
        btnSkip = findViewById(R.id.btnSkip)
        btnNext = findViewById(R.id.btnNext)

        pager.adapter = OnboardingAdapter(items)
        setupDots(items.size)
        selectDot(0)

        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                selectDot(position)
                btnBack.isEnabled = position > 0
                btnNext.text = if (position == items.lastIndex) "START" else "NEXT"
            }
        })

        btnBack.setOnClickListener { pager.currentItem = maxOf(0, pager.currentItem - 1) }
        btnSkip.setOnClickListener { completeOnboarding() }
        btnNext.setOnClickListener {
            if (pager.currentItem == items.lastIndex) completeOnboarding()
            else pager.currentItem += 1
        }
    }

    private fun completeOnboarding() {
        getSharedPreferences("digicare_prefs", MODE_PRIVATE)
            .edit().putBoolean("first_run", false).apply()
        startActivity(Intent(this, SignInActivity::class.java)) // or MainActivity
        finish()
    }

    private fun setupDots(count: Int) {
        dots.removeAllViews()
        repeat(count) {
            val v = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(12, 12).also { lp ->
                    lp.setMargins(6, 0, 6, 0)
                }
                background = ContextCompat.getDrawable(this@OnboardingActivity, R.drawable.dc_dot_inactive)
            }
            dots.addView(v)
        }
    }

    private fun selectDot(index: Int) {
        for (i in 0 until dots.childCount) {
            val v = dots.getChildAt(i)
            v.background = ContextCompat.getDrawable(
                this,
                if (i == index) R.drawable.dc_dot_active else R.drawable.dc_dot_inactive
            )
        }
    }
}
