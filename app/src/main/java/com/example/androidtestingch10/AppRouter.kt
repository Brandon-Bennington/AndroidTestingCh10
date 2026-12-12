package com.example.androidtestingch10

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.composable

@Composable
fun AppRouter() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {
        composable("login") {
            LoginScreen(onSuccessLogin = {
                navController.navigate("shopping_cart") {
                    popUpTo("login") { inclusive = true }
                }
            })
        }

        composable("shopping_cart") {
            ShoppingCartView()
        }
    }
}