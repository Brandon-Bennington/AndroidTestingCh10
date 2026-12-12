package com.example.androidtestingch10

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.androidtestingch10.ui.theme.AndroidTestingCh10Theme
import org.junit.Rule
import org.junit.Test

class AppRouterTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testAppRouterNavigation() {
        composeTestRule.setContent {
            AndroidTestingCh10Theme {
                AppRouter()
            }
        }

        val loginScreenPage = LoginScreenPage(composeTestRule)

        loginScreenPage.enterEmail("daniel@sdgku.edu")
        loginScreenPage.enterPassword("123456789")
        loginScreenPage.clickLoginButton()

        composeTestRule.onNodeWithTag("shopping_cart_text",true).assertExists()
    }
}