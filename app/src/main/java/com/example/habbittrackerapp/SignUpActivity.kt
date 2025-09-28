package com.example.habbittrackerapp

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.habbittrackerapp.auth.AuthManager

class SignUpActivity : AppCompatActivity() {

    private lateinit var etName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirm: EditText
    private lateinit var btnCreate: Button
    private lateinit var btnBackToSignIn: Button
    private lateinit var tvError: TextView

    private lateinit var auth: AuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_up)

        auth = AuthManager(this)

        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirm = findViewById(R.id.etConfirm)
        btnCreate = findViewById(R.id.btnCreate)
        btnBackToSignIn = findViewById(R.id.btnBackToSignIn)
        tvError = findViewById(R.id.tvError)

        btnCreate.setOnClickListener {
            tvError.visibility = TextView.GONE
            val name = etName.text.toString()
            val email = etEmail.text.toString()
            val pw = etPassword.text.toString()
            val confirm = etConfirm.text.toString()

            if (name.isBlank() || email.isBlank() || pw.isBlank() || confirm.isBlank()) {
                showError("Please fill all fields.")
                return@setOnClickListener
            }
            if (pw != confirm) {
                showError("Passwords do not match.")
                return@setOnClickListener
            }

            val ok = auth.register(name, email, pw)
            if (ok) {
                Toast.makeText(this, "Account created. Please sign in.", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, SignInActivity::class.java))
                finish()
            } else {
                showError("Invalid details. Use a valid email and a 6+ character password.")
            }
        }

        btnBackToSignIn.setOnClickListener {
            finish() // go back
        }
    }

    private fun showError(msg: String) {
        tvError.text = msg
        tvError.visibility = TextView.VISIBLE
    }
}
