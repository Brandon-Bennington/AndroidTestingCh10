package com.example.androidtestingch10

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

@Composable
fun ShoppingCartView() {
    Text("Shopping Cart", Modifier.testTag("shopping_cart_text"))
}