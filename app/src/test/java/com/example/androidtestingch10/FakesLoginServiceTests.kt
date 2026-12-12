package com.example.androidtestingch10

import com.example.androidtestingch10.data.UserRepository
import com.example.androidtestingch10.doubles.DummyLoggingManager
import com.example.androidtestingch10.doubles.FakeUserRepository
import com.example.androidtestingch10.service.LoggingManager
import com.example.androidtestingch10.service.LoginResult
import com.example.androidtestingch10.service.LoginService
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class FakesLoginServiceTests {
    var loginService: LoginService? = null

    @Before
    fun setup() {
        loginService = LoginService(FakeUserRepository(), DummyLoggingManager())
    }
    @Test
    fun loginWithValidCredentialsReturnsSuccess() = runTest {
        val result = loginService?.login("fakeemail@fakedomain.edu", "password123")
        assert(result is LoginResult.Success)
    }

    @Test
    fun wrongPassword_returnsWrongCredentials() = runTest {
        assert(
            loginService?.login("fakeemail@fakedomain.edu", "wrong-password") == LoginResult.Error(
                LoginError.INVALID_CREDENTIALS
            )
        )
    }

    @Test
    fun loginWithFakeUserRepositoryEmail_returnsSuccess() = runTest {
        assert(
            loginService?.login("fakeemail@fakedomain.edu", "password123") == LoginResult.Success
        )
    }

}