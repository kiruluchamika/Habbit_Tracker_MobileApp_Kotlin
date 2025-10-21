package com.example.habbittrackerapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.habbittrackerapp.auth.AuthManager
import com.example.habbittrackerapp.database.DataSync
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SignInActivity : AppCompatActivity() {

    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var cbRemember: CheckBox
    private lateinit var tvForgot: TextView
    private lateinit var btnSignIn: Button
    private lateinit var btnGoToSignUp: Button
    private lateinit var tvError: TextView
    private lateinit var logoSection: View
    private lateinit var formCard: CardView

    private lateinit var auth: AuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_in_modern)
        
        // Handle system bars
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.formCard)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, systemBars.top, v.paddingRight, systemBars.bottom)
            insets
        }

        auth = AuthManager(this)

        // Auto-route if remembered & signed in
        if (auth.isRemembered() && auth.isSignedIn()) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        initViews()
        setupAnimations()
        setupClickListeners()
    }
    
    private fun initViews() {
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        cbRemember = findViewById(R.id.cbRemember)
        tvForgot = findViewById(R.id.tvForgot)
        btnSignIn = findViewById(R.id.btnSignIn)
        btnGoToSignUp = findViewById(R.id.btnGoToSignUp)
        tvError = findViewById(R.id.tvError)
        logoSection = findViewById(R.id.logoSection)
        formCard = findViewById(R.id.formCard)

        cbRemember.isChecked = auth.isRemembered()
        
        // Pre-fill email if coming from registration
        intent.getStringExtra("email")?.let { email ->
            etEmail.setText(email)
        }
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

        btnSignIn.setOnClickListener { view ->
            // Button press animation
            val pressAnim = AnimationUtils.loadAnimation(this, R.anim.button_press)
            view.startAnimation(pressAnim)
            
            tvError.visibility = TextView.GONE
            val email = etEmail.text.toString().trim()
            val pw = etPassword.text.toString().trim()

            if (email.isBlank() || pw.isBlank()) {
                showError("Please enter both email and password.")
                return@setOnClickListener
            }
            
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                showError("Please enter a valid email address.")
                return@setOnClickListener
            }

            if (auth.login(email, pw)) {
                auth.setRemembered(cbRemember.isChecked)
                
                // Sync DB to prefs in background before launching MainActivity
                CoroutineScope(Dispatchers.Main).launch {
                    DataSync.onUserSwitched(this@SignInActivity, email)
                    
                    Toast.makeText(this@SignInActivity, "Welcome back, ${auth.name() ?: "User"}!", Toast.LENGTH_SHORT).show()
                    
                    val intent = Intent(this@SignInActivity, MainActivity::class.java)
                    startActivity(intent)
                    overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast)
                    finish()
                }
            } else {
                showError("Invalid credentials. Create an account or try again.")
                
                // Shake animation for error
                val shakeAnim = AnimationUtils.loadAnimation(this, android.R.anim.slide_in_left)
                formCard.startAnimation(shakeAnim)
            }
        }

        btnGoToSignUp.setOnClickListener { view ->
            val pressAnim = AnimationUtils.loadAnimation(this, R.anim.button_press)
            view.startAnimation(pressAnim)
            
            val intent = Intent(this, SignUpActivity::class.java)
            startActivity(intent)
            overridePendingTransition(R.anim.form_slide_up, R.anim.fade_out_fast)
        }
        
        tvForgot.setOnClickListener {
            // Forgot password functionality can be implemented later
            Toast.makeText(this, "Forgot password feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        //tvForgot.setOnClickListener { showForgotDialog() }
    }

    private fun showError(msg: String) {
        tvError.text = msg
        tvError.visibility = TextView.VISIBLE
        
        // Animate error message appearance
        val fadeIn = AnimationUtils.loadAnimation(this, android.R.anim.fade_in)
        tvError.startAnimation(fadeIn)
    }

//    private fun showForgotDialog() {
//        val view = layoutInflater.inflate(R.layout.dialog_reset_password, null)
//        val etEmail = view.findViewById<EditText>(R.id.etEmail)
//        val etNewPw = view.findViewById<EditText>(R.id.etNewPassword)
//
//        AlertDialog.Builder(this)
//            .setTitle("Reset Password")
//            .setView(view)
//            .setPositiveButton("Update") { d, _ ->
//                val ok = auth.resetPassword(etEmail.text.toString(), etNewPw.text.toString())
//                Toast.makeText(this, if (ok) "Password updated." else "Reset failed.", Toast.LENGTH_SHORT).show()
//                d.dismiss()
//            }
//            .setNegativeButton("Cancel", null)
//            .show()
//    }
}
