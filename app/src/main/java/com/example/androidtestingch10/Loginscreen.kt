package com.example.androidtestingch10

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.androidtestingch10.ui.theme.AndroidTestingCh10Theme
import com.example.androidtestingch10.ui.theme.ErrorColor

@Composable
fun LoginScreen(onSuccessLogin : () -> Unit = {}) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    var loginError by remember { mutableStateOf<LoginError?>(null) }

    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text(
            "Login Screen",
            modifier = Modifier.testTag("login_screen_title"),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
            },
            label = { Text("Username") },
            modifier = Modifier.testTag("username_text_field")
        )

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
            },
            label = { Text("Password") },
            modifier = Modifier.testTag("password_text_field")
        )

        if (loginError != null) {
            feedback = when (loginError) {
                LoginError.EMPTY_EMAIL -> "Email cannot be empty"
                LoginError.INVALID_EMAIL -> "Email is invalid"
                LoginError.SHORT_PASSWORD -> "Password must be at least 8 characters"
                else -> {
                    ""
                }
            }
            Text(
                feedback,
                color = ErrorColor,
                modifier = Modifier.testTag("login_feedback")
            )
        }

        Button(
            modifier = Modifier.testTag("login_button"),
            onClick = {
                loginError = LoginValidator.validate(email, password)
                if (loginError == null) {
                    onSuccessLogin()
                }
            }
        ) {
            Text(
                "Login",
            )
        }


    }
}


@Preview(showBackground = true, showSystemUi = true)
@Composable
fun LoginScreenPreview() {
    AndroidTestingCh10Theme {
        LoginScreen()
    }
}