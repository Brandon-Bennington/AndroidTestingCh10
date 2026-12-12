package com.example.androidtestingch10


enum class LoginError {
    EMPTY_EMAIL,
    INVALID_EMAIL,
    SHORT_PASSWORD,
    INVALID_CREDENTIALS,
}

object LoginValidator {

    // Regular expressions
    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    private const val MINIMUM_CHARACTERS = 8

    fun validate(email: String, password: String): LoginError? = when {
        email.isEmpty() -> LoginError.EMPTY_EMAIL
        !EMAIL.matches(email) -> LoginError.INVALID_EMAIL
        password.length < MINIMUM_CHARACTERS -> LoginError.SHORT_PASSWORD
        else -> null
    }
}