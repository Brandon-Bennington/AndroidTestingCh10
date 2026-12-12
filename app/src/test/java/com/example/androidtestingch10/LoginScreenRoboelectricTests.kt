package com.example.androidtestingch10

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.verifyNoMoreInteractions
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.getValue

// Test Cases for LoginValidator
// 1. Empty email and valid password -> EMPTY_EMAIL
// 2. Invalid email and valid password -> INVALID_EMAIL
// 3. Valid email and short password -> SHORT_PASSWORD
// 4. Valid email and valid password -> null

class LoginScreenPage(private val composeTestRule: ComposeTestRule) {
    fun enterEmail(email: String) {
        composeTestRule.onNodeWithTag("username_text_field").performTextInput(email)
    }

    fun enterPassword(password: String) {
        composeTestRule.onNodeWithTag("password_text_field").performTextInput(password)
    }

    fun clickLoginButton() {
        composeTestRule.onNodeWithTag("login_button").performClick()
    }

    fun assertFeedbackMessage(expectedMessage: String) {
        composeTestRule.onNodeWithTag("login_feedback").assertTextEquals(expectedMessage)
    }

    fun assertLoginFeedbackNotDisplayed() {
        composeTestRule.onNodeWithTag("login_feedback").assertDoesNotExist()
    }
}
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LoginScreenRoboelectricTests {
    @get:Rule
    val composeTestRule = createComposeRule()

    val loginScreenPage by lazy { LoginScreenPage(composeTestRule) }
    private lateinit var onSuccessLogin: () -> Unit

    @Before
    fun setUp() {
        onSuccessLogin = mock()
        composeTestRule.setContent {
            LoginScreen(onSuccessLogin = onSuccessLogin)
        }
    }

    @Test
    fun emptyEmailReturnsErrorFeedback() {
        loginScreenPage.enterEmail("")
        loginScreenPage.enterPassword("123456789")
        loginScreenPage.clickLoginButton()
        loginScreenPage.assertFeedbackMessage("Email cannot be empty")
        verifyNoInteractions(onSuccessLogin)
    }

    @Test
    fun invalidEmailReturnsErrorFeedback() {
        loginScreenPage.enterEmail("daniel.moreno@")
        loginScreenPage.enterPassword("123456789")
        loginScreenPage.clickLoginButton()
        loginScreenPage.assertFeedbackMessage("Email is invalid")
        verifyNoInteractions(onSuccessLogin)
    }

    @Test
    fun shortPasswordReturnsErrorFeedback() {
        loginScreenPage.enterEmail("daniel.moreno@example.com")
        loginScreenPage.enterPassword("123")
        loginScreenPage.clickLoginButton()
        loginScreenPage.assertFeedbackMessage("Password must be at least 8 characters")
        verifyNoInteractions(onSuccessLogin)
    }

    @Test
    fun validEmailAndPasswordReturnsNoFeedback() {
        loginScreenPage.enterEmail("daniel.moreno@example.com")
        loginScreenPage.enterPassword("123456789")
        loginScreenPage.clickLoginButton()
        loginScreenPage.assertLoginFeedbackNotDisplayed()
        verify(onSuccessLogin).invoke()
        verifyNoMoreInteractions(onSuccessLogin)
    }
}