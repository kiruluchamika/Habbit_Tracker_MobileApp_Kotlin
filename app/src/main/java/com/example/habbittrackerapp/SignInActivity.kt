package com.example.habbittrackerapp

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.habbittrackerapp.auth.AuthManager

class SignInActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnTogglePwd: ImageButton
    private lateinit var cbRemember: CheckBox
    private lateinit var tvForgot: TextView
    private lateinit var btnSignIn: Button
    private lateinit var btnGoToSignUp: Button
    private lateinit var tvError: TextView

    private lateinit var auth: AuthManager
    private var pwdVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_in)

        auth = AuthManager(this)

        // Auto-route if remembered & signed in
        if (auth.isRemembered() && auth.isSignedIn()) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnTogglePwd = findViewById(R.id.btnTogglePwd)
        cbRemember = findViewById(R.id.cbRemember)
        tvForgot = findViewById(R.id.tvForgot)
        btnSignIn = findViewById(R.id.btnSignIn)
        btnGoToSignUp = findViewById(R.id.btnGoToSignUp)
        tvError = findViewById(R.id.tvError)

        cbRemember.isChecked = auth.isRemembered()

        btnTogglePwd.setOnClickListener {
            pwdVisible = !pwdVisible
            etPassword.inputType = if (pwdVisible)
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            else
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            etPassword.setSelection(etPassword.text.length)
        }

        btnSignIn.setOnClickListener {
            tvError.visibility = TextView.GONE
            val email = etEmail.text.toString()
            val pw = etPassword.text.toString()

            if (email.isBlank() || pw.isBlank()) {
                showError("Please enter both email and password.")
                return@setOnClickListener
            }

            if (auth.login(email, pw)) {
                auth.setRemembered(cbRemember.isChecked)
                Toast.makeText(this, "Welcome back, ${auth.name() ?: "User"}!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                showError("Invalid credentials. Create an account or try again.")
            }
        }

        btnGoToSignUp.setOnClickListener {
            startActivity(Intent(this, SignUpActivity::class.java))
        }

        //tvForgot.setOnClickListener { showForgotDialog() }
    }

    private fun showError(msg: String) {
        tvError.text = msg
        tvError.visibility = TextView.VISIBLE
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
