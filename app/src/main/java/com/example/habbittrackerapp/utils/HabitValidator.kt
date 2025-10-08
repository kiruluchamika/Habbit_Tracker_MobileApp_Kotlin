package com.example.habbittrackerapp.utils

/**
 * Comprehensive habit validation utility
 * Provides validation rules for different types of habits and their targets
 */
class HabitValidator {
    
    companion object {
        // Common validation limits
        private const val MIN_TITLE_LENGTH = 1
        private const val MAX_TITLE_LENGTH = 100
        private const val MIN_TARGET = 1
        private const val MAX_GENERAL_TARGET = 100
        
        // Specific limits for different habit types
        private const val MAX_WATER_GLASSES = 20
        private const val MAX_EXERCISE_SESSIONS = 10
        private const val MAX_READING_SESSIONS = 10
        private const val MAX_MEDITATION_SESSIONS = 10
        private const val MAX_STEPS = 50000
        private const val MAX_SLEEP_HOURS = 24
        private const val MAX_FRUIT_SERVINGS = 20
        private const val MAX_JOURNAL_ENTRIES = 10
        private const val MAX_INSTRUMENT_PRACTICE = 10
        private const val MAX_CLEANING_SESSIONS = 10
        private const val MAX_MEDICATION_DOSES = 10
    }
    
    /**
     * Validates habit title
     */
    fun validateTitle(title: String): ValidationResult {
        val trimmedTitle = title.trim()
        
        return when {
            trimmedTitle.isEmpty() -> ValidationResult(
                isValid = false,
                error = "Habit title is required"
            )
            trimmedTitle.length < MIN_TITLE_LENGTH -> ValidationResult(
                isValid = false,
                error = "Habit title is too short"
            )
            trimmedTitle.length > MAX_TITLE_LENGTH -> ValidationResult(
                isValid = false,
                error = "Habit title is too long (max $MAX_TITLE_LENGTH characters)"
            )
            trimmedTitle.matches(Regex("^\\s*$")) -> ValidationResult(
                isValid = false,
                error = "Habit title cannot be only spaces"
            )
            else -> ValidationResult(isValid = true)
        }
    }
    
    /**
     * Validates habit target based on habit type
     */
    fun validateTarget(habitTitle: String, target: Int?): ValidationResult {
        if (target == null) {
            return ValidationResult(isValid = true) // Optional target
        }
        
        if (target < MIN_TARGET) {
            return ValidationResult(
                isValid = false,
                error = "Target must be at least $MIN_TARGET"
            )
        }
        
        val title = habitTitle.lowercase()
        val maxTarget = getMaxTargetForHabit(title)
        
        if (target > maxTarget) {
            return ValidationResult(
                isValid = false,
                error = getTargetErrorMessage(title, maxTarget)
            )
        }
        
        return ValidationResult(isValid = true)
    }
    
    /**
     * Gets the maximum target value for a specific habit type
     */
    private fun getMaxTargetForHabit(habitTitle: String): Int {
        return when {
            habitTitle.contains("water") || habitTitle.contains("💧") -> MAX_WATER_GLASSES
            habitTitle.contains("exercise") || habitTitle.contains("💪") -> MAX_EXERCISE_SESSIONS
            habitTitle.contains("read") || habitTitle.contains("📚") -> MAX_READING_SESSIONS
            habitTitle.contains("meditat") || habitTitle.contains("🧘") -> MAX_MEDITATION_SESSIONS
            habitTitle.contains("step") || habitTitle.contains("🚶") -> MAX_STEPS
            habitTitle.contains("sleep") || habitTitle.contains("😴") -> MAX_SLEEP_HOURS
            habitTitle.contains("fruit") || habitTitle.contains("🍎") -> MAX_FRUIT_SERVINGS
            habitTitle.contains("journal") || habitTitle.contains("✍️") -> MAX_JOURNAL_ENTRIES
            habitTitle.contains("instrument") || habitTitle.contains("🎵") -> MAX_INSTRUMENT_PRACTICE
            habitTitle.contains("clean") || habitTitle.contains("🧹") -> MAX_CLEANING_SESSIONS
            habitTitle.contains("medicat") || habitTitle.contains("💊") -> MAX_MEDICATION_DOSES
            else -> MAX_GENERAL_TARGET
        }
    }
    
    /**
     * Gets appropriate error message for target validation
     */
    private fun getTargetErrorMessage(habitTitle: String, maxTarget: Int): String {
        return when {
            habitTitle.contains("water") || habitTitle.contains("💧") -> 
                "Too many glasses! Maximum $maxTarget glasses per day"
            habitTitle.contains("exercise") || habitTitle.contains("💪") -> 
                "Too many sessions! Maximum $maxTarget exercise sessions per day"
            habitTitle.contains("read") || habitTitle.contains("📚") -> 
                "Too many sessions! Maximum $maxTarget reading sessions per day"
            habitTitle.contains("meditat") || habitTitle.contains("🧘") -> 
                "Too many sessions! Maximum $maxTarget meditation sessions per day"
            habitTitle.contains("step") || habitTitle.contains("🚶") -> 
                "Too many steps! Maximum $maxTarget steps per day"
            habitTitle.contains("sleep") || habitTitle.contains("😴") -> 
                "Too many hours! Maximum $maxTarget hours per day"
            habitTitle.contains("fruit") || habitTitle.contains("🍎") -> 
                "Too many servings! Maximum $maxTarget fruit servings per day"
            habitTitle.contains("journal") || habitTitle.contains("✍️") -> 
                "Too many entries! Maximum $maxTarget journal entries per day"
            habitTitle.contains("instrument") || habitTitle.contains("🎵") -> 
                "Too many sessions! Maximum $maxTarget practice sessions per day"
            habitTitle.contains("clean") || habitTitle.contains("🧹") -> 
                "Too many sessions! Maximum $maxTarget cleaning sessions per day"
            habitTitle.contains("medicat") || habitTitle.contains("💊") -> 
                "Too many doses! Maximum $maxTarget medication doses per day"
            else -> "Target too high! Maximum $maxTarget per day"
        }
    }
    
    /**
     * Gets helpful suggestions for habit targets
     */
    fun getTargetSuggestions(habitTitle: String): List<String> {
        val title = habitTitle.lowercase()
        return when {
            habitTitle.contains("water") || habitTitle.contains("💧") -> 
                listOf("6-8 glasses", "2-3 liters", "8-10 glasses")
            habitTitle.contains("exercise") || habitTitle.contains("💪") -> 
                listOf("1-2 sessions", "30-60 minutes", "3-5 times per week")
            habitTitle.contains("read") || habitTitle.contains("📚") -> 
                listOf("1-2 chapters", "30-60 minutes", "1-2 books per week")
            habitTitle.contains("meditat") || habitTitle.contains("🧘") -> 
                listOf("10-20 minutes", "1-2 sessions", "5-10 minutes")
            habitTitle.contains("step") || habitTitle.contains("🚶") -> 
                listOf("8000-10000 steps", "5000-8000 steps", "10000-15000 steps")
            habitTitle.contains("sleep") || habitTitle.contains("😴") -> 
                listOf("7-8 hours", "6-9 hours", "8-10 hours")
            habitTitle.contains("fruit") || habitTitle.contains("🍎") -> 
                listOf("2-3 servings", "1-2 pieces", "3-5 servings")
            habitTitle.contains("journal") || habitTitle.contains("✍️") -> 
                listOf("1 entry", "1-2 pages", "5-10 minutes")
            habitTitle.contains("instrument") || habitTitle.contains("🎵") -> 
                listOf("30-60 minutes", "1-2 sessions", "15-30 minutes")
            habitTitle.contains("clean") || habitTitle.contains("🧹") -> 
                listOf("1-2 sessions", "15-30 minutes", "2-3 times per week")
            habitTitle.contains("medicat") || habitTitle.contains("💊") -> 
                listOf("1-2 doses", "As prescribed", "2-3 times daily")
            else -> listOf("1-5 times", "2-3 sessions", "1-10 per day")
        }
    }
    
    /**
     * Validates the complete habit (title + target)
     */
    fun validateHabit(title: String, target: Int?): HabitValidationResult {
        val titleResult = validateTitle(title)
        val targetResult = validateTarget(title, target)
        
        return HabitValidationResult(
            isValid = titleResult.isValid && targetResult.isValid,
            titleError = titleResult.error,
            targetError = targetResult.error,
            suggestions = if (!targetResult.isValid) getTargetSuggestions(title) else emptyList()
        )
    }
}

/**
 * Simple validation result for individual fields
 */
data class ValidationResult(
    val isValid: Boolean,
    val error: String? = null
)

/**
 * Comprehensive validation result for habits
 */
data class HabitValidationResult(
    val isValid: Boolean,
    val titleError: String? = null,
    val targetError: String? = null,
    val suggestions: List<String> = emptyList()
) {
    /**
     * Gets the primary error message
     */
    fun getPrimaryError(): String? = titleError ?: targetError
    
    /**
     * Gets all error messages
     */
    fun getAllErrors(): List<String> = listOfNotNull(titleError, targetError)
}
