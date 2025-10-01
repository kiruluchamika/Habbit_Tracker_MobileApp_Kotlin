package com.example.habbittrackerapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.habbittrackerapp.auth.AuthManager
import com.google.android.material.textfield.TextInputEditText

class SignUpActivity : AppCompatActivity() {

    private lateinit var etFullName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var etConfirmPassword: TextInputEditText
    private lateinit var cbTerms: CheckBox
    private lateinit var btnSignUp: Button
    private lateinit var btnGoToSignIn: Button
    private lateinit var tvError: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var logoSection: View
    private lateinit var formCard: CardView

    private lateinit var auth: AuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_up_modern)
        
        // Handle system bars
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.formCard)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, systemBars.top, v.paddingRight, systemBars.bottom)
            insets
        }

        auth = AuthManager(this)

        initViews()
        setupAnimations()
        setupClickListeners()
    }
    
    private fun initViews() {
        etFullName = findViewById(R.id.etFullName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        cbTerms = findViewById(R.id.cbTerms)
        btnSignUp = findViewById(R.id.btnSignUp)
        btnGoToSignIn = findViewById(R.id.btnGoToSignIn)
        tvError = findViewById(R.id.tvError)
        progressBar = findViewById(R.id.progressBar)
        logoSection = findViewById(R.id.logoSection)
        formCard = findViewById(R.id.formCard)
    }
    
    private fun setupAnimations() {
        // Logo animation
        val logoAnim = AnimationUtils.loadAnimation(this, R.anim.logo_scale_in)
        logoSection.startAnimation(logoAnim)
        
        // Form card slide up animation
        val formAnim = AnimationUtils.loadAnimation(this, R.anim.form_slide_up)
        formAnim.startOffset = 300 // Start after logo animation begins
        formCard.startAnimation(formAnim)
    }
    
    private fun setupClickListeners() {

        btnSignUp.setOnClickListener { view ->
            // Button press animation
            val pressAnim = AnimationUtils.loadAnimation(this, R.anim.button_press)
            view.startAnimation(pressAnim)
            
            tvError.visibility = TextView.GONE
            
            val name = etFullName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val pw = etPassword.text.toString().trim()
            val confirmPw = etConfirmPassword.text.toString().trim()

            // Validation
            if (name.isBlank() || email.isBlank() || pw.isBlank() || confirmPw.isBlank()) {
                showError("Please fill all fields.")
                return@setOnClickListener
            }
            
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                showError("Please enter a valid email address.")
                return@setOnClickListener
            }
            
            if (pw.length < 6) {
                showError("Password must be at least 6 characters long.")
                return@setOnClickListener
            }
            
            if (pw != confirmPw) {
                showError("Passwords do not match.")
                return@setOnClickListener
            }
            
            if (!cbTerms.isChecked) {
                showError("Please agree to the Terms of Service.")
                return@setOnClickListener
            }

            // Show loading
            progressBar.visibility = View.VISIBLE
            btnSignUp.isEnabled = false
            btnSignUp.text = "Creating Account..."

            // Simulate network delay for better UX
            btnSignUp.postDelayed({
                val success = auth.register(name, email, pw)
                
                progressBar.visibility = View.GONE
                btnSignUp.isEnabled = true
                btnSignUp.text = "Create Account"
                
                if (success) {
                    Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show()
                    val intent = Intent(this, SignInActivity::class.java)
                    intent.putExtra("email", email) // Pre-fill email in sign-in
                    startActivity(intent)
                    overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast)
                    finish()
                } else {
                    showError("Registration failed. Email may already exist or password is too weak.")
                    
                    // Shake animation for error
                    val shakeAnim = AnimationUtils.loadAnimation(this, android.R.anim.slide_in_left)
                    formCard.startAnimation(shakeAnim)
                }
            }, 1000)
        }

        btnGoToSignIn.setOnClickListener { view ->
            val pressAnim = AnimationUtils.loadAnimation(this, R.anim.button_press)
            view.startAnimation(pressAnim)
            
            finish()
            overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast)
        }
    }

    private fun showError(msg: String) {
        tvError.text = msg
        tvError.visibility = TextView.VISIBLE
        
        // Animate error message appearance
        val fadeIn = AnimationUtils.loadAnimation(this, android.R.anim.fade_in)
        tvError.startAnimation(fadeIn)
    }
}
