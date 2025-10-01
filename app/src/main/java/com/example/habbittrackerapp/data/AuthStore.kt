package com.example.habbittrackerapp.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class AuthStore(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("auth_store", Context.MODE_PRIVATE)
    private val gson = Gson()
    
    companion object {
        private const val KEY_USERS = "users"
        private const val KEY_CURRENT_SESSION = "current_session"
        private const val KEY_IS_FIRST_LAUNCH = "is_first_launch"
    }
    
    // User management
    fun saveUser(user: User) {
        val users = getAllUsers().toMutableList()
        val existingIndex = users.indexOfFirst { it.email == user.email }
        
        if (existingIndex != -1) {
            users[existingIndex] = user
        } else {
            users.add(user)
        }
        
        val json = gson.toJson(users)
        prefs.edit().putString(KEY_USERS, json).apply()
    }
    
    fun getAllUsers(): List<User> {
        val json = prefs.getString(KEY_USERS, null) ?: return emptyList()
        val type = object : TypeToken<List<User>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }
    
    fun getUserByEmail(email: String): User? {
        return getAllUsers().find { it.email == email }
    }
    
    fun validateLogin(email: String, password: String): User? {
        val user = getUserByEmail(email)
        return if (user?.password == password) user else null
    }
    
    // Session management
    fun createSession(user: User): LoginSession {
        val session = LoginSession(userId = user.id)
        val json = gson.toJson(session)
        prefs.edit().putString(KEY_CURRENT_SESSION, json).apply()
        
        // Update user login status
        val updatedUser = user.copy(isLoggedIn = true)
        saveUser(updatedUser)
        
        return session
    }
    
    fun getCurrentSession(): LoginSession? {
        val json = prefs.getString(KEY_CURRENT_SESSION, null) ?: return null
        return gson.fromJson(json, LoginSession::class.java)
    }
    
    fun getCurrentUser(): User? {
        val session = getCurrentSession() ?: return null
        return getAllUsers().find { it.id == session.userId && it.isLoggedIn }
    }
    
    fun signOut() {
        val currentUser = getCurrentUser()
        if (currentUser != null) {
            val updatedUser = currentUser.copy(isLoggedIn = false)
            saveUser(updatedUser)
        }
        
        prefs.edit().remove(KEY_CURRENT_SESSION).apply()
    }
    
    fun isLoggedIn(): Boolean {
        val session = getCurrentSession()
        val user = getCurrentUser()
        return session != null && user != null && user.isLoggedIn
    }
    
    // First launch check
    fun isFirstLaunch(): Boolean {
        return prefs.getBoolean(KEY_IS_FIRST_LAUNCH, true)
    }
    
    fun setFirstLaunchComplete() {
        prefs.edit().putBoolean(KEY_IS_FIRST_LAUNCH, false).apply()
    }
    
    // Validation helpers
    fun isEmailExists(email: String): Boolean {
        return getUserByEmail(email) != null
    }
    
    fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }
    
    fun isValidPassword(password: String): Boolean {
        return password.length >= 6
    }
}