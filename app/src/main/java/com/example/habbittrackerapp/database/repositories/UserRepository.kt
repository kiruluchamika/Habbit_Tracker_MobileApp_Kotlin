package com.example.habbittrackerapp.database.repositories

import android.content.Context
import com.example.habbittrackerapp.database.AppDatabase
import com.example.habbittrackerapp.database.entities.UserEntity
import java.security.MessageDigest

class UserRepository(private val context: Context) {
    private val db = AppDatabase.get(context)
    private val dao = db.userDao()

    suspend fun register(name: String, email: String, password: String): Boolean {
        val existing = dao.findByEmail(email.trim().lowercase())
        if (existing != null) return false // duplicate
        
        val user = UserEntity(
            email = email.trim().lowercase(),
            name = name.trim(),
            passwordHash = sha256(password)
        )
        return try {
            dao.insert(user)
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun login(email: String, password: String): UserEntity? {
        val user = dao.findByEmail(email.trim().lowercase()) ?: return null
        val hash = sha256(password)
        return if (user.passwordHash == hash) user else null
    }

    suspend fun updatePassword(email: String, newPassword: String): Boolean {
        val user = dao.findByEmail(email.trim().lowercase()) ?: return false
        val updated = user.copy(passwordHash = sha256(newPassword))
        dao.update(updated)
        return true
    }

    private fun sha256(s: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(s.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
