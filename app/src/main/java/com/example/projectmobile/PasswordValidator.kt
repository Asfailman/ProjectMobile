package com.example.projectmobile

object PasswordValidator {

    data class Result(
        val hasMinLength: Boolean,
        val hasUppercase: Boolean,
        val hasLowercase: Boolean,
        val hasDigit: Boolean,
        val hasSpecialChar: Boolean
    ) {
        val isValid: Boolean
            get() = hasMinLength && hasUppercase && hasLowercase && hasDigit && hasSpecialChar
    }

    const val MIN_LENGTH = 8

    fun validate(password: String): Result {
        return Result(
            hasMinLength = password.length >= MIN_LENGTH,
            hasUppercase = password.any { it.isUpperCase() },
            hasLowercase = password.any { it.isLowerCase() },
            hasDigit = password.any { it.isDigit() },
            hasSpecialChar = password.any { !it.isLetterOrDigit() && !it.isWhitespace() }
        )
    }

    fun missingRequirementsMessage(result: Result): String? {
        val missing = mutableListOf<String>()
        if (!result.hasMinLength) missing.add("8+ characters")
        if (!result.hasUppercase) missing.add("1 uppercase")
        if (!result.hasLowercase) missing.add("1 lowercase")
        if (!result.hasDigit) missing.add("1 number")
        if (!result.hasSpecialChar) missing.add("1 special character")
        return if (missing.isEmpty()) null else "Needs: ${missing.joinToString(", ")}"
    }
}
