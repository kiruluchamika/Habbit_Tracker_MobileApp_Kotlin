package com.example.habbittrackerapp

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.habbittrackerapp.auth.AuthManager
import com.example.habbittrackerapp.utils.PasswordValidator
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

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
    
    // Password validation components
    private lateinit var passwordInputLayout: TextInputLayout
    private lateinit var confirmPasswordInputLayout: TextInputLayout
    private lateinit var tvPasswordStrength: TextView
    private lateinit var tvPasswordSuggestions: TextView
    private lateinit var passwordValidator: PasswordValidator
    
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
        passwordValidator = PasswordValidator()

        initViews()
        setupAnimations()
        setupClickListeners()
        setupPasswordValidation()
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
        
        // Initialize password validation components
        passwordInputLayout = findViewById(R.id.passwordInputLayout)
        confirmPasswordInputLayout = findViewById(R.id.confirmPasswordInputLayout)
        tvPasswordStrength = findViewById(R.id.tvPasswordStrength)
        tvPasswordSuggestions = findViewById(R.id.tvPasswordSuggestions)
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
    
    private fun setupPasswordValidation() {
        // Real-time password validation
        etPassword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val password = s.toString()
                validatePasswordRealTime(password)
            }
            
            override fun afterTextChanged(s: Editable?) {}
        })
        
        // Confirm password validation
        etConfirmPassword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val confirmPassword = s.toString()
                val password = etPassword.text.toString()
                validateConfirmPassword(password, confirmPassword)
            }
            
            override fun afterTextChanged(s: Editable?) {}
        })
    }
    
    private fun validatePasswordRealTime(password: String) {
        val result = passwordValidator.validate(password)
        
        // Update password strength indicator
        if (password.isNotEmpty()) {
            val strengthText = "Password Strength: ${passwordValidator.getStrengthDescription(result.strength)}"
            tvPasswordStrength.text = strengthText
            tvPasswordStrength.setTextColor(getColor(passwordValidator.getStrengthColor(result.strength)))
            tvPasswordStrength.visibility = View.VISIBLE
            
            // Show suggestions if password is weak
            if (result.strength <= PasswordValidator.MEDIUM && password.length >= 3) {
                val suggestions = result.suggestions.take(3) // Show top 3 suggestions
                if (suggestions.isNotEmpty()) {
                    tvPasswordSuggestions.text = "Suggestions: ${suggestions.joinToString(", ")}"
                    tvPasswordSuggestions.visibility = View.VISIBLE
                } else {
                    tvPasswordSuggestions.visibility = View.GONE
                }
            } else {
                tvPasswordSuggestions.visibility = View.GONE
            }
        } else {
            tvPasswordStrength.visibility = View.GONE
            tvPasswordSuggestions.visibility = View.GONE
        }
        
        // Update input layout error state
        if (password.isNotEmpty() && !result.isValid) {
            passwordInputLayout.error = result.getPrimaryError()
            passwordInputLayout.isErrorEnabled = true
        } else {
            passwordInputLayout.error = null
            passwordInputLayout.isErrorEnabled = false
        }
    }
    
    private fun validateConfirmPassword(password: String, confirmPassword: String) {
        if (confirmPassword.isNotEmpty()) {
            if (password != confirmPassword) {
                confirmPasswordInputLayout.error = "Passwords do not match"
                confirmPasswordInputLayout.isErrorEnabled = true
            } else {
                confirmPasswordInputLayout.error = null
                confirmPasswordInputLayout.isErrorEnabled = false
            }
        } else {
            confirmPasswordInputLayout.error = null
            confirmPasswordInputLayout.isErrorEnabled = false
        }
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

            // Enhanced validation
            if (name.isBlank() || email.isBlank() || pw.isBlank() || confirmPw.isBlank()) {
                showError("Please fill all fields.")
                return@setOnClickListener
            }
            
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                showError("Please enter a valid email address.")
                return@setOnClickListener
            }
            
            // Enhanced password validation
            val passwordResult = passwordValidator.validate(pw)
            if (!passwordResult.isValid) {
                showError("Password validation failed: ${passwordResult.getPrimaryError()}")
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
