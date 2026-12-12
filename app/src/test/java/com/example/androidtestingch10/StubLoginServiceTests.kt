package com.example.androidtestingch10

import com.example.androidtestingch10.data.UserRepositoryInterface
import com.example.androidtestingch10.doubles.DummyLoggingManager
import com.example.androidtestingch10.service.LoginResult
import com.example.androidtestingch10.service.LoginService
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class StubLoginServiceTests {

    @Test
    fun correctPassword_returnsSuccess() = runTest {
        val repo = mock<UserRepositoryInterface>()

        whenever(repo.passwordFor("fakeemail@fakedomain.edu")).thenReturn("password123")

        val loginService = LoginService(repo, DummyLoggingManager())

        assert(loginService.login("fakeemail@fakedomain.edu", "password123") == LoginResult.Success)
    }


    @Test
    fun wrongPassword_returnsWrongCredentials() = runTest {
        val repo = mock<UserRepositoryInterface>()

        whenever(repo.passwordFor("fakeemail@fakedomain.edu")).thenReturn("password123")

        val loginService = LoginService(repo, DummyLoggingManager())

        assert(loginService.login("fakeemail@fakedomain.edu", "wrongpassword") == LoginResult.Error(LoginError.INVALID_CREDENTIALS))
    }
}