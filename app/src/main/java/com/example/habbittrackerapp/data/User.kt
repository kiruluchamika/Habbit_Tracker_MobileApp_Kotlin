package com.example.habbittrackerapp.data

import java.util.*

data class User(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val email: String,
    val password: String, // In a real app, this should be hashed
    val dateJoined: Long = System.currentTimeMillis(),
    val profilePicture: String? = null,
    val isLoggedIn: Boolean = false
)

data class LoginSession(
    val userId: String,
    val loginTime: Long = System.currentTimeMillis(),
    val isActive: Boolean = true
)