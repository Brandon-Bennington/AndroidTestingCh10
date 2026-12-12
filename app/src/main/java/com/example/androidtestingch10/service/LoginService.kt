package com.example.androidtestingch10.service

import com.example.androidtestingch10.LoginError
import com.example.androidtestingch10.LoginValidator
import com.example.androidtestingch10.data.UserRepositoryInterface

sealed interface LoginResult {
    object Success : LoginResult
    data class Error(val error: LoginError) : LoginResult
}

class LoginService(private val userStore: UserRepositoryInterface, private val loggingManager: LoggingManagerInterface) {
    suspend fun login(email: String, password: String): LoginResult {
        LoginValidator.validate(email, password)?.let { error ->
            loggingManager.log("Login failed: $error")
            return LoginResult.Error(error)
        }
        val storedPassword = userStore.passwordFor(email)
        return if (storedPassword == password) {
            LoginResult.Success
        } else {
            LoginResult.Error(LoginError.INVALID_CREDENTIALS)
        }
    }
}

