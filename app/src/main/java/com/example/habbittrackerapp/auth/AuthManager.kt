package com.example.habbittrackerapp.auth

import android.content.Context
import com.example.habbittrackerapp.utils.PasswordValidator
import java.security.MessageDigest
import java.util.regex.Pattern

class AuthManager(ctx: Context) {
    private val sp = ctx.getSharedPreferences("digicare_auth", Context.MODE_PRIVATE)
    private val passwordValidator = PasswordValidator()

    fun isRemembered(): Boolean = sp.getBoolean("remember_me", false)
    fun setRemembered(remember: Boolean) = sp.edit().putBoolean("remember_me", remember).apply()

    fun isSignedIn(): Boolean = sp.getBoolean("signed_in", false)

    fun signOut() {
        sp.edit().putBoolean("signed_in", false).apply()
    }

    fun email(): String? = sp.getString("user_email", null)
    fun name(): String? = sp.getString("user_name", null)

    fun register(name: String, email: String, password: String): Boolean {
        if (!isValidName(name) || !isValidEmail(email)) return false
        
        // Use enhanced password validation
        val passwordResult = passwordValidator.validate(password)
        if (!passwordResult.isValid) return false
        
        if (sp.getString("user_email", null) != null) {
            // single-user demo; overwrite is allowed, or return false if you want to block duplicates
        }
        sp.edit()
            .putString("user_name", name.trim())
            .putString("user_email", email.trim().lowercase())
            .putString("user_pwd_hash", sha256(password))
            .apply()
        return true
    }

    fun login(email: String, password: String): Boolean {
        val savedEmail = sp.getString("user_email", null) ?: return false
        val savedHash = sp.getString("user_pwd_hash", null) ?: return false
        val ok = savedEmail.equals(email.trim().lowercase(), ignoreCase = true)
                && savedHash == sha256(password)
        if (ok) sp.edit().putBoolean("signed_in", true).apply()
        return ok
    }

    fun resetPassword(email: String, newPassword: String): Boolean {
        val savedEmail = sp.getString("user_email", null) ?: return false
        if (!savedEmail.equals(email.trim().lowercase(), true)) return false
        
        // Use enhanced password validation
        val passwordResult = passwordValidator.validate(newPassword)
        if (!passwordResult.isValid) return false
        
        sp.edit().putString("user_pwd_hash", sha256(newPassword)).apply()
        return true
    }

    private fun sha256(s: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(s.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun isValidEmail(e: String) =
        Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$").matcher(e.trim()).matches()

    private fun isValidName(n: String) = n.trim().length >= 2
}
