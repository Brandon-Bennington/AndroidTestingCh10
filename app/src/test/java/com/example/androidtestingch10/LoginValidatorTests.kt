package com.example.androidtestingch10

import org.junit.Test


// Test Cases for LoginValidator
// 1. Empty email and valid password -> EMPTY_EMAIL
// 2. Invalid email and valid password -> INVALID_EMAIL
// 3. Valid email and short password -> SHORT_PASSWORD
// 4. Valid email and valid password -> null

class LoginValidatorTests {
    @Test
    fun emptyEmailReturnsError() {
        val result = LoginValidator.validate("","123456789")
        assert(result == LoginError.EMPTY_EMAIL)
    }

    @Test
    fun invalidEmailReturnsError() {
        val result = LoginValidator.validate("daniel.moreno@","123456789")

        val secondResult = LoginValidator.validate("daniel.moreno","123456789")

        assert(result == LoginError.INVALID_EMAIL)
        assert(secondResult == LoginError.INVALID_EMAIL)
    }

    @Test
    fun shortPasswordReturnsError() {
        val result = LoginValidator.validate("daniel.moreno@sdgku.edu","1234")
        assert(result == LoginError.SHORT_PASSWORD)
    }

    @Test
    fun validEmailAndPasswordReturnsNull() {
        val result = LoginValidator.validate("daniel.moreno@sdgku.edu","123456789")
        assert(result == null)
    }
}
