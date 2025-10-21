package com.example.habbittrackerapp.auth

import android.content.Context
import com.example.habbittrackerapp.database.repositories.UserRepository
import com.example.habbittrackerapp.utils.PasswordValidator
import kotlinx.coroutines.runBlocking
import java.security.MessageDigest
import java.util.regex.Pattern

class AuthManager(private val ctx: Context) {
    private val sp = ctx.getSharedPreferences("digicare_auth", Context.MODE_PRIVATE)
    private val passwordValidator = PasswordValidator()
    private val userRepo = UserRepository(ctx)

    fun isRemembered(): Boolean = sp.getBoolean("remember_me", false)
    fun setRemembered(remember: Boolean) = sp.edit().putBoolean("remember_me", remember).apply()

    fun isSignedIn(): Boolean = sp.getBoolean("signed_in", false)

    fun signOut() {
        sp.edit().putBoolean("signed_in", false).apply()
    }

    fun email(): String? = sp.getString("user_email", null)
    fun name(): String? = sp.getString("user_name", null)

    fun register(name: String, email: String, password: String): Boolean = runBlocking {
        if (!isValidName(name) || !isValidEmail(email)) return@runBlocking false
        
        val passwordResult = passwordValidator.validate(password)
        if (!passwordResult.isValid) return@runBlocking false
        
        // Insert into Room DB
        val success = userRepo.register(name, email, password)
        if (!success) return@runBlocking false
        
        // Store session in SharedPreferences
        sp.edit()
            .putString("user_name", name.trim())
            .putString("user_email", email.trim().lowercase())
            .putString("user_pwd_hash", sha256(password))
            .apply()
        return@runBlocking true
    }

    fun login(email: String, password: String): Boolean = runBlocking {
        val user = userRepo.login(email, password) ?: return@runBlocking false
        sp.edit()
            .putBoolean("signed_in", true)
            .putString("user_email", user.email)
            .putString("user_name", user.name)
            .putString("user_pwd_hash", user.passwordHash)
            .apply()
        return@runBlocking true
    }

    fun resetPassword(email: String, newPassword: String): Boolean = runBlocking {
        val passwordResult = passwordValidator.validate(newPassword)
        if (!passwordResult.isValid) return@runBlocking false
        
        val success = userRepo.updatePassword(email, newPassword)
        if (success && email.equals(sp.getString("user_email", null), true)) {
            sp.edit().putString("user_pwd_hash", sha256(newPassword)).apply()
        }
        return@runBlocking success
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
