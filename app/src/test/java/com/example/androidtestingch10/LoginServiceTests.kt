package com.example.androidtestingch10

import com.example.androidtestingch10.data.UserRepository
import com.example.androidtestingch10.doubles.FakeUserRepository
import com.example.androidtestingch10.service.LoggingManager
import com.example.androidtestingch10.service.LoginResult
import com.example.androidtestingch10.service.LoginService
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class LoginServiceTests {
    var loginService: LoginService? = null

    @Before
    fun setup() {
        loginService = LoginService(UserRepository(), LoggingManager())
    }

    @Test
    fun loginWithValidCredentialsReturnsSuccess() = runTest {
        val result = loginService?.login("daniel@sdku.edu", "password123")
        assert(result is LoginResult.Success)
    }

    @Test
    fun wrongPassword_returnsWrongCredentials() = runTest {
        assert(
            loginService?.login("daniel@sdgku.edu", "wrong-password") == LoginResult.Error(
                LoginError.INVALID_CREDENTIALS
            )
        )
    }

    @Test
    fun invalidEmail_returnsValidationError() = runTest {
        assert(
            loginService?.login(
                "not-an-email",
                "123456789"
            ) == LoginResult.Error(LoginError.INVALID_EMAIL)
        )
    }
}