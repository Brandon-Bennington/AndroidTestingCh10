package com.example.androidtestingch10

import com.example.androidtestingch10.data.UserRepositoryInterface
import com.example.androidtestingch10.doubles.DummyLoggingManager
import com.example.androidtestingch10.service.LoginResult
import com.example.androidtestingch10.service.LoginService
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyNoInteractions

class MockLoginServiceTests {

    @Test
    fun invalidInput_neverTouchesRepository() = runTest {
        val repo = mock<UserRepositoryInterface>()
        val loginService = LoginService(repo, DummyLoggingManager())

        assertEquals(LoginResult.Error(LoginError.EMPTY_EMAIL), loginService.login("", "123456789"))
        assertEquals(LoginResult.Error(LoginError.INVALID_EMAIL), loginService.login("not-an-email", "123456789"))
        assertEquals(LoginResult.Error(LoginError.SHORT_PASSWORD), loginService.login("ana@example.com", "123"))

        verifyNoInteractions(repo)
    }
}