# Class Lab: Navigate from Login to Shopping Cart

## Goal

Build this flow with Jetpack Compose and Navigation Compose:

```text
LoginScreen -> valid input -> ShoppingCartScreen
            -> invalid input -> show the existing error
```

The cart screen will use the existing `ShoppingCart` class to add and remove products, show a summary, calculate the discounted total, and clear the cart.

This file is a set of instructions. The application source has not been changed.

## Starting Point

This lab uses the project's existing code:

- [MainActivity.kt](app/src/main/java/com/example/androidtestingch10/MainActivity.kt) currently displays `LoginScreen()` directly.
- [Loginscreen.kt](app/src/main/java/com/example/androidtestingch10/Loginscreen.kt) contains `LoginScreen` and the login button.
- [LoginValidator.kt](app/src/main/java/com/example/androidtestingch10/LoginValidator.kt) returns an error for invalid input and `null` for valid input.
- [ShoppingCart.kt](app/src/main/java/com/example/androidtestingch10/ShoppingCart.kt) owns the cart operations and discount rules.
- [Product.kt](app/src/main/java/com/example/androidtestingch10/Product.kt) defines `Product(name: String, price: Double)`.

Important: this validator only checks email format and password length. It does not authenticate a user against an account or server. Treat successful validation as a simulated login for this lab.

## 1. Add Navigation Compose

In [gradle/libs.versions.toml](gradle/libs.versions.toml), add this entry inside the existing `[versions]` section:

```toml
navigationCompose = "2.9.0"
```

Add this entry inside the existing `[libraries]` section:

```toml
androidx-navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }
```

This lab pins a known Navigation Compose version, not necessarily the newest release. Navigation has its own version; the Compose BOM does not manage it.

In [app/build.gradle.kts](app/build.gradle.kts), add this line inside the existing `dependencies` block:

```kotlin
implementation(libs.androidx.navigation.compose)
```

Sync the project with Gradle in Android Studio before continuing.

## 2. Let LoginScreen Report Success

In [Loginscreen.kt](app/src/main/java/com/example/androidtestingch10/Loginscreen.kt), replace the function declaration with:

```kotlin
@Composable
fun LoginScreen(onLoginSuccess: () -> Unit = {}) {
```

Keep the existing function body. The parameter is a callback: the screen reports success, and its parent decides what happens next. The default empty callback keeps existing `LoginScreen()` previews and tests working.

Replace the login button's existing `onClick` lambda with:

```kotlin
onClick = {
    val validationError = LoginValidator.validate(email, password)
    loginError = validationError
    if (validationError == null) {
        onLoginSuccess()
    }
}
```

Leave the fields, error display, and test tags unchanged. Invalid input must not call `onLoginSuccess()`.

## 3. Create the Shopping Cart Screen

Create `ShoppingCartScreen.kt` in the same package as `ShoppingCart`, under `app/src/main/java/com/example/androidtestingch10/`:

```kotlin
package com.example.androidtestingch10

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
fun ShoppingCartScreen(shoppingCart: ShoppingCart) {
    val mouse = remember { Product("Mouse", 25.0) }
    var itemCount by remember(shoppingCart) {
        mutableStateOf(shoppingCart.getItemCount())
    }
    var summary by remember(shoppingCart) {
        mutableStateOf(shoppingCart.getProducsSummary())
    }
    var total by remember(shoppingCart) {
        mutableStateOf(shoppingCart.getTotalPrice())
    }

    fun refreshCartUi() {
        itemCount = shoppingCart.getItemCount()
        summary = shoppingCart.getProducsSummary()
        total = shoppingCart.getTotalPrice()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Shopping Cart",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.testTag("shopping_cart_title")
        )
        Text(
            text = "Items: $itemCount",
            modifier = Modifier.testTag("cart_item_count")
        )
        Text(if (itemCount == 0) "Your cart is empty" else summary)
        Text(
            text = String.format(Locale.US, "Total: $%.2f", total),
            modifier = Modifier.testTag("cart_total")
        )

        Button(
            onClick = {
                shoppingCart.addItem(mouse)
                refreshCartUi()
            },
            modifier = Modifier.testTag("add_mouse_button")
        ) {
            Text("Add Mouse ($25.00)")
        }

        Button(
            onClick = {
                shoppingCart.removeItem(mouse)
                refreshCartUi()
            },
            enabled = itemCount > 0
        ) {
            Text("Remove one Mouse")
        }

        Button(
            onClick = {
                shoppingCart.clear()
                refreshCartUi()
            },
            enabled = itemCount > 0,
            modifier = Modifier.testTag("clear_cart_button")
        ) {
            Text("Clear cart")
        }
    }
}
```

### Why Refresh the UI?

`ShoppingCart` uses a regular mutable list, which Compose does not observe. Calling `addItem()` changes that list, but does not by itself trigger recomposition.

Here, `refreshCartUi()` copies the class's results into observable Compose state after every mutation. `ShoppingCart` still owns the business rules; the screen only displays its results. All mutations in this lab happen through these buttons. Changes made elsewhere would need an observable shared state design.

The existing summary method really is named `getProducsSummary()`. Use that spelling to match the class; do not rename it for this lab.

The one-product example keeps removal simple: each click removes one matching Mouse. The total already includes discounts from `getTotalPrice()`; do not calculate those discounts again in the composable.

## 4. Create the Navigation Host

Create `AppNavigation.kt` in the same package:

```kotlin
package com.example.androidtestingch10

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val shoppingCart = remember { ShoppingCart() }

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {
        composable("login") {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate("cart") {
                        popUpTo("login") { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable("cart") {
            ShoppingCartScreen(shoppingCart = shoppingCart)
        }
    }
}
```

- `rememberNavController()` creates the controller that manages navigation and the back stack.
- `NavHost` displays the composable for the current destination.
- `startDestination = "login"` makes login the initial screen.
- `navigate("cart")` opens the cart after successful validation.
- `popUpTo("login") { inclusive = true }` removes login from the back stack. System Back will not return to the login form after success.
- `launchSingleTop = true` avoids adding another cart entry when cart is already on top.
- `remember { ShoppingCart() }` keeps the same cart instance during recomposition. Do not pass a new `ShoppingCart()` on every recomposition.

This lab uses string routes for simplicity. The cart is passed as an object from the parent, not encoded into a navigation route.

Lifetime limitation: `remember` does not retain the cart through activity recreation, such as rotation, or process death. A ViewModel can retain it across configuration changes; saved state or persistent storage is needed to restore it after process death. Those are follow-up topics, not implemented here.

## 5. Display the Navigation Host

In [MainActivity.kt](app/src/main/java/com/example/androidtestingch10/MainActivity.kt), replace only the existing `LoginScreen()` call with `AppNavigation()`.

The surrounding content should now look like this:

```kotlin
AndroidTestingCh10Theme {
    Scaffold(modifier = Modifier.fillMaxSize().padding(24.dp)) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            AppNavigation()
        }
    }
}
```

Keep the existing theme, scaffold, and padding. Because both functions are in the same package, no import for `AppNavigation` is needed.

## 6. Run and Check the Flow

Launch the app on an emulator or device. Use `student@example.com` and `password123` as valid demonstration input.

| Action                         | Expected result                                                       |
| ------------------------------ | --------------------------------------------------------------------- |
| Submit an empty email          | Remain on login; show "Email cannot be empty"                         |
| Submit `student@`              | Remain on login; show "Email is invalid"                              |
| Submit a valid email and `123` | Remain on login; show the minimum-length error                        |
| Submit valid input             | Show Shopping Cart with 0 items and total $0.00                       |
| Add one Mouse                  | Show 1 item and total $25.00                                          |
| Add four more                  | Show 5 items and total $112.50: $125 minus 10%                        |
| Add four more                  | Show 9 items and total $180.00: $225 minus 20%                        |
| Remove one Mouse               | Show 8 items and total $180.00: $200 minus 10%                        |
| Clear cart                     | Show 0 items, empty message, and total $0.00                          |
| Press system Back from cart    | Do not return to login; leave this activity in the normal launch flow |

The discount thresholds are strictly greater than $100 and $200. Exactly $100 has no discount; exactly $200 has a 10% discount.

## 7. Add a Navigation Test

The existing [LoginScreenTests.kt](app/src/androidTest/java/com/example/androidtestingch10/LoginScreenTests.kt) tests login in isolation. Keep those tests. To check the full flow, create `AppNavigationTests.kt` in the same `androidTest` package:

```kotlin
package com.example.androidtestingch10

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.androidtestingch10.ui.theme.AndroidTestingCh10Theme
import org.junit.Rule
import org.junit.Test

class AppNavigationTests {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun validLoginOpensCartAndAddingProductUpdatesTotal() {
        composeTestRule.setContent {
            AndroidTestingCh10Theme {
                AppNavigation()
            }
        }

        val loginPage = LoginScreenPage(composeTestRule)
        loginPage.enterEmail("student@example.com")
        loginPage.enterPassword("password123")
        loginPage.clickLoginButton()

        composeTestRule.onNodeWithTag("shopping_cart_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cart_item_count").assertTextEquals("Items: 0")
        composeTestRule.onNodeWithTag("add_mouse_button").performClick()
        composeTestRule.onNodeWithTag("cart_item_count").assertTextEquals("Items: 1")
        composeTestRule.onNodeWithTag("cart_total").assertTextEquals("Total: $25.00")
    }

    @Test
    fun invalidLoginStaysOnLogin() {
        composeTestRule.setContent {
            AndroidTestingCh10Theme {
                AppNavigation()
            }
        }

        composeTestRule.onNodeWithTag("password_text_field")
            .performTextInput("password123")
        composeTestRule.onNodeWithTag("login_button").performClick()

        composeTestRule.onNodeWithTag("login_feedback")
            .assertTextEquals("Email cannot be empty")
        composeTestRule.onNodeWithTag("shopping_cart_title").assertDoesNotExist()
    }
}
```

The success test reuses the project's existing `LoginScreenPage` helper. Unlike isolated login tests, these tests render `AppNavigation()` so navigation can actually occur.

After implementing the lab, run these commands from the project root:

```sh
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

The second command requires a running emulator or connected device. Use a JDK compatible with the project's Gradle/Android Gradle Plugin, such as Android Studio's configured Gradle JDK.

## Discussion Questions

1. Why does `LoginScreen` receive a callback instead of creating its own navigation controller?
2. What would happen if `ShoppingCart()` were constructed again during every recomposition?
3. Why does changing a regular mutable list not automatically update Compose?
4. How would Back behave if the `popUpTo` block were removed?
5. Why is valid input different from successful authentication?