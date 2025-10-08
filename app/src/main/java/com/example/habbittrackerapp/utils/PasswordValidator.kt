package com.example.habbittrackerapp.utils

import java.util.regex.Pattern

/**
 * Comprehensive password validation utility
 * Provides various password strength checks and validation rules
 */
class PasswordValidator {
    
    companion object {
        // Password strength levels
        const val WEAK = 0
        const val MEDIUM = 1
        const val STRONG = 2
        const val VERY_STRONG = 3
        
        // Minimum requirements
        private const val MIN_LENGTH = 8
        private const val MAX_LENGTH = 128
        
        // Regex patterns for different character types
        private val UPPERCASE_PATTERN = Pattern.compile("[A-Z]")
        private val LOWERCASE_PATTERN = Pattern.compile("[a-z]")
        private val DIGIT_PATTERN = Pattern.compile("[0-9]")
        private val SPECIAL_CHAR_PATTERN = Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?]")
        private val COMMON_PATTERNS = Pattern.compile("(.)\\1{2,}") // Repeated characters
        private val SEQUENTIAL_PATTERN = Pattern.compile("(012|123|234|345|456|567|678|789|890|abc|bcd|cde|def|efg|fgh|ghi|hij|ijk|jkl|klm|lmn|mno|nop|opq|pqr|qrs|rst|stu|tuv|uvw|vwx|wxy|xyz)")
    }
    
    /**
     * Validates password against basic requirements
     * @param password The password to validate
     * @return PasswordValidationResult with validation status and messages
     */
    fun validate(password: String): PasswordValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val suggestions = mutableListOf<String>()
        
        // Check length
        if (password.length < MIN_LENGTH) {
            errors.add("Password must be at least $MIN_LENGTH characters long")
        } else if (password.length > MAX_LENGTH) {
            errors.add("Password must be no more than $MAX_LENGTH characters long")
        }
        
        // Check for empty or whitespace-only password
        if (password.isBlank()) {
            errors.add("Password cannot be empty")
            return PasswordValidationResult(false, errors, warnings, suggestions, WEAK)
        }
        
        // Check for common weak patterns
        if (password.length < 6) {
            errors.add("Password is too short (minimum 6 characters)")
        }
        
        // Check character variety
        val hasUppercase = UPPERCASE_PATTERN.matcher(password).find()
        val hasLowercase = LOWERCASE_PATTERN.matcher(password).find()
        val hasDigit = DIGIT_PATTERN.matcher(password).find()
        val hasSpecialChar = SPECIAL_CHAR_PATTERN.matcher(password).find()
        
        if (!hasUppercase) {
            warnings.add("Consider adding uppercase letters")
            suggestions.add("Add at least one uppercase letter (A-Z)")
        }
        
        if (!hasLowercase) {
            warnings.add("Consider adding lowercase letters")
            suggestions.add("Add at least one lowercase letter (a-z)")
        }
        
        if (!hasDigit) {
            warnings.add("Consider adding numbers")
            suggestions.add("Add at least one number (0-9)")
        }
        
        if (!hasSpecialChar) {
            warnings.add("Consider adding special characters")
            suggestions.add("Add special characters (!@#$%^&*()_+-=[]{}|;':\",./<>?)")
        }
        
        // Check for repeated characters
        if (COMMON_PATTERNS.matcher(password).find()) {
            warnings.add("Avoid repeated characters")
            suggestions.add("Don't use the same character more than twice in a row")
        }
        
        // Check for sequential patterns
        if (SEQUENTIAL_PATTERN.matcher(password.lowercase()).find()) {
            warnings.add("Avoid sequential patterns")
            suggestions.add("Don't use sequential characters like '123' or 'abc'")
        }
        
        // Check for common weak passwords
        val commonPasswords = listOf(
            "password", "123456", "123456789", "qwerty", "abc123", 
            "password123", "admin", "letmein", "welcome", "monkey"
        )
        
        if (commonPasswords.contains(password.lowercase())) {
            errors.add("Password is too common and easily guessable")
            suggestions.add("Choose a unique password that's not commonly used")
        }
        
        // Calculate strength score
        val strength = calculateStrength(password, hasUppercase, hasLowercase, hasDigit, hasSpecialChar)
        
        return PasswordValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings,
            suggestions = suggestions,
            strength = strength
        )
    }
    
    /**
     * Calculates password strength based on various factors
     */
    private fun calculateStrength(
        password: String, 
        hasUppercase: Boolean, 
        hasLowercase: Boolean, 
        hasDigit: Boolean, 
        hasSpecialChar: Boolean
    ): Int {
        var score = 0
        
        // Length scoring
        when {
            password.length >= 12 -> score += 2
            password.length >= 8 -> score += 1
            else -> score += 0
        }
        
        // Character variety scoring
        if (hasUppercase) score += 1
        if (hasLowercase) score += 1
        if (hasDigit) score += 1
        if (hasSpecialChar) score += 1
        
        // Bonus for length
        if (password.length >= 16) score += 1
        
        // Penalty for common patterns
        if (COMMON_PATTERNS.matcher(password).find()) score -= 1
        if (SEQUENTIAL_PATTERN.matcher(password.lowercase()).find()) score -= 1
        
        return when {
            score >= 6 -> VERY_STRONG
            score >= 4 -> STRONG
            score >= 2 -> MEDIUM
            else -> WEAK
        }
    }
    
    /**
     * Gets a user-friendly strength description
     */
    fun getStrengthDescription(strength: Int): String {
        return when (strength) {
            VERY_STRONG -> "Very Strong"
            STRONG -> "Strong"
            MEDIUM -> "Medium"
            WEAK -> "Weak"
            else -> "Very Weak"
        }
    }
    
    /**
     * Gets a color resource for strength indicator
     */
    fun getStrengthColor(strength: Int): Int {
        return when (strength) {
            VERY_STRONG -> android.R.color.holo_green_dark
            STRONG -> android.R.color.holo_blue_dark
            MEDIUM -> android.R.color.holo_orange_dark
            WEAK -> android.R.color.holo_red_dark
            else -> android.R.color.darker_gray
        }
    }
}

/**
 * Data class to hold password validation results
 */
data class PasswordValidationResult(
    val isValid: Boolean,
    val errors: List<String>,
    val warnings: List<String>,
    val suggestions: List<String>,
    val strength: Int
) {
    /**
     * Gets the primary error message (first error if any)
     */
    fun getPrimaryError(): String? = errors.firstOrNull()
    
    /**
     * Gets all error messages as a single string
     */
    fun getAllErrors(): String = errors.joinToString("\n")
    
    /**
     * Gets all warning messages as a single string
     */
    fun getAllWarnings(): String = warnings.joinToString("\n")
    
    /**
     * Gets all suggestions as a single string
     */
    fun getAllSuggestions(): String = suggestions.joinToString("\n")
}

