package com.example.habbittrackerapp.data

data class UserProfile(
    val name: String = "",
    val email: String = "",
    val gender: String = "-",
    val age: String = "-",
    val bloodType: String = "-",
    val height: String = "-", // in cm
    val weight: String = "-", // in kg
    val phoneNumber: String = "-",
    val emergencyContact: String = "-",
    val medicalConditions: String = "-",
    val allergies: String = "-",
    val medications: String = "-",
    val bio: String = "-",
    val profileImagePath: String = ""
)

