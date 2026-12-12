# Course Script — Stubs, Mocks & Dependency Injection (Class 3, 3 hours)

**Project:** `AndroidTestingCh10`  
**Package:** `com.example.androidtestingch10`  
**Builds on:** `LoginValidator`, `LoginScreen`, `ShoppingCart`, and `AppRouter` from classes 1–2.

This is a teaching script. Apply the code changes below during class; the current project
does not yet contain an auth repository, login service, catalog, or shop view model.

## Project Starting Point

| Existing code                    | Current behavior                                                 | Class 3 change                   |
| -------------------------------- | ---------------------------------------------------------------- | -------------------------------- |
| `LoginValidator.kt`              | Returns top-level `LoginError?`; rejects whitespace in emails    | Keep unchanged                   |
| `Loginscreen.kt` (`LoginScreen`) | Validates directly, then calls `onSuccessLogin`                  | Inject a login service           |
| `Product.kt`                     | `Product(name: String, price: Double)`; no ID                    | Keep unchanged                   |
| `ShoppingCart.kt`                | Add/remove/count/summary/discounted total/clear                  | Reuse through a plain view model |
| `ShoppingCartView.kt`            | Only displays the `shopping_cart_text` title                     | Add products and cart controls   |
| `AppRouter.kt`                   | Routes `login` → `shopping_cart`, removing login from back stack | Pass screen dependencies         |
| `MainActivity.kt`                | Hosts theme, scaffold, and `AppRouter()`                         | Wire production dependencies     |

New production files go in `app/src/main/java/com/example/androidtestingch10/`.
New JVM tests go in `app/src/test/java/com/example/androidtestingch10/`.
Use the same package throughout: there is no `shop` subpackage, `ShopScreen`, `Catalog`,
or `ShopActivity` in this project.

**Cart API:** `addItem`, `removeItem`, `getItemCount`, `getProducsSummary`, `getTotalPrice`,
and `clear`. Keep the existing summary-method spelling for this lesson.

**Discounts:** above 100 gets 10% off; above 200 gets 20% off. Thresholds are strict:
100 → 100, 200 → 180, 300 → 240. `getTotalPrice()` returns the discounted total,
not the pre-discount subtotal.

## Timeline

| Time      | Block      | Activity                                                       |
| --------- | ---------- | -------------------------------------------------------------- |
| 0:00–0:10 | Welcome    | Recap, check baseline build/tests                              |
| 0:10–0:50 | Theory     | Slides 1–21: doubles and DI                                    |
| 0:50–1:05 | Live demo  | Build service, add baseline tests, extract interface, use fake |
| 1:05–1:15 | Break      |                                                                |
| 1:15–2:00 | Exercise 1 | Auth stubs/mocks and login UI integration                      |
| 2:00–2:45 | Exercise 2 | Product repository, view model, cart UI, manual DI             |
| 2:45–3:00 | Wrap-up    | Pitfalls, comparison, homework                                 |

Prepare the setup fix before class. The UI wiring can be instructor-led using the snippets
below, leaving exercise time for students to write and compare tests.

## Theory in One Page

A **test double** stands in for a collaborator of the **SUT** (system under test).
Use one when a real collaborator is slow, non-deterministic, has side effects, or is hard
to push into an error state.

| Double | What it is                                                     | Typical verification      |
| ------ | -------------------------------------------------------------- | ------------------------- |
| Dummy  | Fills an unused parameter                                      | Nothing                   |
| Stub   | Returns canned answers                                         | SUT state/return value    |
| Fake   | Lightweight working implementation, such as an in-memory store | SUT state                 |
| Spy    | Records calls while allowing configured or real behavior       | State and/or interactions |
| Mock   | Used to check expected interactions                            | Calls, arguments, counts  |

**Stub vs mock:** a stub feeds data in; a mock helps verify calls out. Mockito-Kotlin's `mock()`
can serve either role. The role depends on the assertions, not the factory name.
Hand-written recording doubles can verify interactions too.

**Dependency Injection (DI):** receive collaborators from outside instead of constructing
them inside business logic. Constructor injection plus an interface enables substitution.
DI is a wiring technique; the **Dependency Inversion Principle** is the related design
principle of depending on abstractions rather than concrete implementations.

## Setup — Mockito and JVM UI Tests

The app has JUnit 4, Robolectric, Mockito-Kotlin, and Compose JVM testing dependencies.
`LoginScreenRoboelectricTests.kt` uses a Mockito callback to verify that valid input
triggers login success exactly once and invalid input never triggers it. A focused JVM
test command still compiles **all** JVM test sources, so keep Compose test APIs available
to `src/test` as well as `androidTest`.

The existing `dependencies` block in `app/build.gradle.kts` includes:

```kotlin
testImplementation(platform(libs.androidx.compose.bom))
testImplementation(libs.androidx.compose.ui.test.junit4)
```

Keep the existing `testImplementation(libs.robolectric)` and
`debugImplementation(libs.androidx.compose.ui.test.manifest)`. Sync and run the baseline:

```bash
./gradlew :app:testDebugUnitTest
```

Resolve any baseline failures before the demo; do not mistake them for a failure of the
new service. The version catalog already declares `mockitoKotlin = "5.4.0"` under
`[versions]` and the following under `[libraries]` in `gradle/libs.versions.toml`:

```toml
mockito-kotlin = { group = "org.mockito.kotlin", name = "mockito-kotlin", version.ref = "mockitoKotlin" }
```

The app's `dependencies` block also includes:

```kotlin
testImplementation(libs.mockito.kotlin)
```

The required exercises are synchronous; coroutine test dependencies are only for the bonus.
For device tests, use a compatible `mockito-android` dependency; the JVM mock maker is
not intended for Android devices. The examples below run in `src/test`.

Build prerequisites: the checked-in Gradle daemon configuration requests JDK 17; the app
uses Android SDK 37.1 (`compileSdk` release 37, minor API 1). Use the wrapper and the SDK
configured in `local.properties`; no Android/Kotlin upgrade is part of this lesson.

# Live Demo — Build a Collaborator, Then Inject It (15 Minutes)

`LoginScreen`, not `MainActivity`, currently calls `LoginValidator.validate()`.
Pure validation has no collaborator worth mocking. Add a credential lookup first.

## 0. Build the Service and Baseline Tests

Create `LoginResult.kt`:

```kotlin
package com.example.androidtestingch10

sealed interface LoginResult {
    data object Success : LoginResult
    data object WrongCredentials : LoginResult
    data class Invalid(val error: LoginError) : LoginResult
}
```

`LoginError` is a top-level enum here, not `LoginValidator.LoginError`.

Create `UserStore.kt` (classroom credentials only, never a production password store):

```kotlin
package com.example.androidtestingch10

class UserStore {
    private val users = mapOf("daniel@sdgku.edu" to "123456789")

    fun passwordFor(email: String): String? = users[email]
}
```

Create `LoginService.kt`:

```kotlin
package com.example.androidtestingch10

class LoginService(private val users: UserStore = UserStore()) {
    fun login(email: String, password: String): LoginResult {
        LoginValidator.validate(email, password)?.let { return LoginResult.Invalid(it) }
        return if (users.passwordFor(email) == password) LoginResult.Success
        else LoginResult.WrongCredentials
    }
}
```

Preserve the validator contract: padded emails remain invalid. Accepting padded emails
would be a separate requirement, with normalization **before** validation and lookup.

There is no existing `LoginServiceTest`. Create `LoginServiceTest.kt` before refactoring:

```kotlin
package com.example.androidtestingch10

import org.junit.Assert.assertEquals
import org.junit.Test

class LoginServiceTest {
    @Test
    fun knownCredentials_succeed() {
        assertEquals(LoginResult.Success, LoginService().login("daniel@sdgku.edu", "123456789"))
    }

    @Test
    fun wrongPassword_returnsWrongCredentials() {
        assertEquals(
            LoginResult.WrongCredentials,
            LoginService().login("daniel@sdgku.edu", "wrong-password")
        )
    }

    @Test
    fun invalidEmail_returnsValidationError() {
        assertEquals(
            LoginResult.Invalid(LoginError.INVALID_EMAIL),
            LoginService().login("not-an-email", "123456789")
        )
    }
}
```

Run `./gradlew :app:testDebugUnitTest --tests '*LoginServiceTest'` before the refactor.

## 1. Extract the Interface

Create `UserRepository.kt`:

```kotlin
package com.example.androidtestingch10

interface UserRepository {
    fun passwordFor(email: String): String?
}
```

Replace `UserStore` with:

```kotlin
package com.example.androidtestingch10

class UserStore : UserRepository {
    private val users = mapOf("daniel@sdgku.edu" to "123456789")

    override fun passwordFor(email: String): String? = users[email]
}
```

## 2. Inject the Abstraction

Change only the service constructor to:

```kotlin
class LoginService(private val users: UserRepository) {
```

Keep the `login` body unchanged. Replace `LoginService()` with
`LoginService(UserStore())` in the baseline tests and rerun them.

> Say: "The caller now chooses the store. Tests can pass a fake without changing the
> service's login logic."

The final service has no default concrete dependency; its caller supplies one.

## 3. Add a Hand-Written Fake

Create `FakeUserRepository.kt` in **test sources**:

```kotlin
package com.example.androidtestingch10

class FakeUserRepository : UserRepository {
    private val users = mutableMapOf<String, String>()

    fun withUser(email: String, password: String) = apply { users[email] = password }

    override fun passwordFor(email: String): String? = users[email]
}
```

Add to `LoginServiceTest`:

```kotlin
@Test
fun login_withFakeRepository_succeeds() {
    val repo = FakeUserRepository().withUser("ana@example.com", "password123")
    assertEquals(LoginResult.Success, LoginService(repo).login("ana@example.com", "password123"))
}
```

No Mockito needed: a fake is just a working class.

# Exercise 1 — Auth Fakes, Stubs, and Mocks (45 Minutes)

## Task 1.1 — Stub: State Verification

Create `LoginServiceStubTest.kt`:

```kotlin
package com.example.androidtestingch10

import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.junit.Assert.assertEquals
import org.junit.Test

class LoginServiceStubTest {
    @Test
    fun wrongPassword_returnsWrongCredentials() {
        val repo = mock<UserRepository>()
        whenever(repo.passwordFor("ana@example.com")).thenReturn("password123")

        assertEquals(
            LoginResult.WrongCredentials,
            LoginService(repo).login("ana@example.com", "not-the-password")
        )
    }

    @Test
    fun unknownUser_returnsWrongCredentials() {
        val repo = mock<UserRepository>()
        whenever(repo.passwordFor(any())).thenReturn(null)

        assertEquals(LoginResult.WrongCredentials, LoginService(repo).login("ghost@x.com", "whatever"))
    }
}
```

These assert returned state. The Mockito object is being used as a **stub**.

## Task 1.2 — Mock: Interaction Verification

Create `LoginServiceMockTest.kt`:

```kotlin
package com.example.androidtestingch10

import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever
import org.junit.Assert.assertEquals
import org.junit.Test

class LoginServiceMockTest {
    @Test
    fun invalidInput_neverTouchesRepository() {
        val repo = mock<UserRepository>()
        val service = LoginService(repo)

        assertEquals(LoginResult.Invalid(LoginError.EMPTY_EMAIL), service.login("", "123456789"))
        assertEquals(LoginResult.Invalid(LoginError.INVALID_EMAIL), service.login("not-an-email", "123456789"))
        assertEquals(LoginResult.Invalid(LoginError.SHORT_PASSWORD), service.login("ana@example.com", "123"))
        assertEquals(LoginResult.Invalid(LoginError.INVALID_EMAIL), service.login(" ana@example.com ", "123456789"))

        verifyNoInteractions(repo)
    }

    @Test
    fun validAttempt_looksUpOnce_withExactEmail() {
        val repo = mock<UserRepository>()
        whenever(repo.passwordFor("ana@example.com")).thenReturn("password123")

        assertEquals(LoginResult.Success, LoginService(repo).login("ana@example.com", "password123"))

        verify(repo).passwordFor("ana@example.com")
        verifyNoMoreInteractions(repo)
    }
}
```

The interaction contract is no lookup for invalid input and one lookup with the validated
email for a valid attempt. `verifyNoMoreInteractions` checks for recorded calls not yet verified;
it does not assert the return value.

## Task 1.3 — Wire `LoginScreen`

In `Loginscreen.kt`, keep the layout, preview, field tags, and callback. Add the service
parameter before the callback and remember the fallback for standalone previews/tests:

```kotlin
@Composable
fun LoginScreen(
    loginService: LoginService? = null,
    onSuccessLogin: () -> Unit = {}
) {
    val service = remember(loginService) { loginService ?: LoginService(UserStore()) }
```

Keep `email` and `password` state. Replace `feedback` and `loginError` state with:

```kotlin
var loginResult by remember { mutableStateOf<LoginResult?>(null) }
val feedback = when (val result = loginResult) {
    is LoginResult.Invalid -> when (result.error) {
        LoginError.EMPTY_EMAIL -> "Email cannot be empty"
        LoginError.INVALID_EMAIL -> "Email is invalid"
        LoginError.SHORT_PASSWORD -> "Password must be at least 8 characters"
    }
    LoginResult.WrongCredentials -> "Email or password is incorrect"
    else -> ""
}
```

Replace the old `if (loginError != null)` block with:

```kotlin
if (feedback.isNotEmpty()) {
    Text(feedback, color = ErrorColor, modifier = Modifier.testTag("login_feedback"))
}
```

Replace the button's `onClick` body with:

```kotlin
val result = service.login(email, password)
loginResult = result
if (result == LoginResult.Success) {
    onSuccessLogin()
}
```

This removes the existing feedback-state assignment during composition. Existing validation
messages stay identical, but valid formatting alone is **no longer sufficient to log in**.

Update UI expectations intentionally:

- In both `LoginScreenTests.validEmailAndPasswordReturnsNoFeedback` and
    `LoginScreenRoboelectricTests.validEmailAndPasswordReturnsNoFeedback`, use
    `daniel@sdgku.edu` and `123456789`. Keep the invalid-input cases unchanged.
- `AppRouterTests.testAppRouterNavigation` already uses those credentials; retain them.
- Add a wrong-password UI case with `daniel@sdgku.edu` and `wrong-password`; assert
  `Email or password is incorrect` through `LoginScreenPage.assertFeedbackMessage`.
- Add a router failure case: `login_screen_title` still exists and `shopping_cart_text`
  does not exist after the wrong-password attempt.
- Keep the Robolectric invalid-input tests as regression checks.

For isolated UI tests, inject a service backed by an anonymous `UserRepository` or a fake
defined in `androidTest`. Fakes in `src/test` are not automatically visible in `src/androidTest`.

## Task 1.4 — Compare (5 Minutes)

Fake: reusable working data source. Stub: canned answers for state checks. Mock: verifies
an interaction requirement. Prefer fakes/stubs unless the interaction itself matters.

# Exercise 2 — Repository-Backed Shopping Cart (45 Minutes)

The current cart screen is just a title. Build the product list without adding another Activity.

## Task 2.1 — Repository and Real Implementation

Create `ProductRepository.kt`:

```kotlin
package com.example.androidtestingch10

interface ProductRepository {
    fun products(): List<Product>
}

class InMemoryProductRepository : ProductRepository {
    override fun products(): List<Product> = listOf(
        Product("Keyboard", 80.0),
        Product("Mouse", 45.0),
        Product("Monitor", 180.0),
        Product("Headset", 120.0)
    )
}
```

There is no existing `Catalog.items`. Use this catalog with the two-field `Product` constructor.
Names are unique in this demo; a real catalog should use stable IDs for keys and tags.

## Task 2.2 — Plain, Framework-Free View Model

Create `ShopViewModel.kt`:

```kotlin
package com.example.androidtestingch10

class ShopViewModel(
    repository: ProductRepository,
    private val cart: ShoppingCart = ShoppingCart()
) {
    val products: List<Product> = repository.products()

    fun add(product: Product) = cart.addItem(product)
    fun remove(product: Product) = cart.removeItem(product)
    fun itemCount(): Int = cart.getItemCount()
    fun summary(): String = cart.getProducsSummary()
    fun total(): Double = cart.getTotalPrice()
    fun clear() = cart.clear()
}
```

This is a plain class, not an AndroidX `ViewModel`. Load products once during construction,
not on every property read. The optional cart argument also allows injecting a real cart
with prepared state. No Android dependency is needed to test this class.

## Task 2.3 — Fake: Products and Discounted Totals

Create `ShopViewModelFakeTest.kt` in test sources:

```kotlin
package com.example.androidtestingch10

import org.junit.Assert.assertEquals
import org.junit.Test

class FakeProductRepository(private val items: List<Product>) : ProductRepository {
    override fun products(): List<Product> = items
}

class ShopViewModelFakeTest {
    private val delta = 0.001

    @Test
    fun exposesProductsFromRepository() {
        val vm = ShopViewModel(FakeProductRepository(listOf(Product("Keyboard", 80.0))))
        assertEquals(listOf(Product("Keyboard", 80.0)), vm.products)
    }

    @Test
    fun totalAppliesTenPercentDiscountAbove100() {
        val items = listOf(Product("Keyboard", 80.0), Product("Mouse", 45.0))
        val vm = ShopViewModel(FakeProductRepository(items))
        vm.products.forEach { vm.add(it) }
        assertEquals(112.5, vm.total(), delta)
    }

    @Test
    fun totalAppliesTwentyPercentDiscountAbove200() {
        val items = listOf(Product("Monitor", 180.0), Product("Headset", 120.0))
        val vm = ShopViewModel(FakeProductRepository(items))
        vm.products.forEach { vm.add(it) }
        assertEquals(240.0, vm.total(), delta)
    }

    @Test
    fun removeAndClearUpdateCart() {
        val keyboard = Product("Keyboard", 80.0)
        val vm = ShopViewModel(FakeProductRepository(listOf(keyboard)))
        vm.add(keyboard)
        vm.remove(keyboard)
        assertEquals(0, vm.itemCount())
        vm.add(keyboard)
        vm.clear()
        assertEquals(0, vm.itemCount())
        assertEquals("", vm.summary())
        assertEquals(0.0, vm.total(), delta)
    }
}
```

Use JUnit assertions in new tests. Keep `ShoppingCartTests` as the regression suite for
the underlying cart; do not change the discount rules to fit an example.

## Task 2.4 — Mock: One Repository Read

Create `ShopViewModelMockTest.kt`:

```kotlin
package com.example.androidtestingch10

import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever
import org.junit.Assert.assertEquals
import org.junit.Test

class ShopViewModelMockTest {
    @Test
    fun loadsProductsOnce_evenWhenReadTwice() {
        val repo = mock<ProductRepository>()
        whenever(repo.products()).thenReturn(listOf(Product("Mouse", 45.0)))

        val vm = ShopViewModel(repo)
        assertEquals(listOf(Product("Mouse", 45.0)), vm.products)
        assertEquals(listOf(Product("Mouse", 45.0)), vm.products)

        verify(repo).products()
        verifyNoMoreInteractions(repo)
    }
}
```

Reading twice distinguishes a cached list from a getter querying on every read.
"Load once" is the explicit interaction requirement for this exercise.

## Task 2.5 — Expand `ShoppingCartView`

Replace `ShoppingCartView.kt` with this implementation. The plain cart is not
Compose-observable; publish a fresh UI snapshot after each action. Calling `add()` alone
would not cause the displayed total to recompose.

```kotlin
package com.example.androidtestingch10

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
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

private data class CartSnapshot(val count: Int, val summary: String, val total: Double)

private fun ShopViewModel.snapshot() = CartSnapshot(itemCount(), summary(), total())

@Composable
fun ShoppingCartView(viewModel: ShopViewModel) {
    var cart by remember(viewModel) { mutableStateOf(viewModel.snapshot()) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Shopping Cart", Modifier.testTag("shopping_cart_text"))
        Text("Items: ${cart.count}", Modifier.testTag("cart_item_count"))
        Text(cart.summary, Modifier.testTag("cart_summary"))
        Text(
            String.format(Locale.US, "Total: $%.2f", cart.total),
            Modifier.testTag("cart_total")
        )
        Button(
            onClick = {
                viewModel.clear()
                cart = viewModel.snapshot()
            },
            enabled = cart.count > 0,
            modifier = Modifier.testTag("clear_cart_button")
        ) { Text("Clear cart") }

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(viewModel.products, key = { it.name }) { product ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(String.format(Locale.US, "%s: $%.2f", product.name, product.price))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.add(product)
                                cart = viewModel.snapshot()
                            },
                            modifier = Modifier.testTag("add_${product.name}")
                        ) { Text("Add") }
                        Button(
                            onClick = {
                                viewModel.remove(product)
                                cart = viewModel.snapshot()
                            },
                            modifier = Modifier.testTag("remove_${product.name}")
                        ) { Text("Remove") }
                    }
                }
            }
        }
    }
}
```

This snapshot approach covers synchronous button-driven changes. For future asynchronous
cart updates, expose observable state such as `StateFlow` instead.

## Task 2.6 — Wire the Existing Router and Activity

In `AppRouter.kt`, add `import androidx.compose.runtime.remember`. Replace the function
header and initialize stable dependencies before the existing `NavHost`:

```kotlin
@Composable
fun AppRouter(
    loginService: LoginService? = null,
    shopViewModel: ShopViewModel? = null
) {
    val service = remember(loginService) { loginService ?: LoginService(UserStore()) }
    val shop = remember(shopViewModel) { shopViewModel ?: ShopViewModel(InMemoryProductRepository()) }
    val navController = rememberNavController()
```

Keep both route names and the existing `popUpTo("login") { inclusive = true }`.
Add `loginService = service` to the existing `LoginScreen` call; change the cart destination
to `ShoppingCartView(viewModel = shop)`.

In `MainActivity.onCreate`, before `setContent`, create:

```kotlin
val loginService = LoginService(UserStore())
val shopViewModel = ShopViewModel(InMemoryProductRepository())
```

Inside the existing theme/scaffold/column, replace `AppRouter()` with:

```kotlin
AppRouter(loginService = loginService, shopViewModel = shopViewModel)
```

The Activity is the production **composition root**. The UI defaults keep existing
standalone tests/previews convenient, but they are also fallback composition points;
do not claim the Activity is literally the only file referencing concrete types.
Business logic depends on repository interfaces. Activity recreation resets this plain
view model; lifecycle restoration is outside this lesson's scope.

## Task 2.7 — UI Regression Check

Keep `shopping_cart_text` so the existing router success test continues to work.
There is no existing cart Compose test. Add `ShoppingCartViewTests.kt` in
`app/src/androidTest/java/com/example/androidtestingch10/`:

```kotlin
package com.example.androidtestingch10

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.androidtestingch10.ui.theme.AndroidTestingCh10Theme
import org.junit.Rule
import org.junit.Test

class ShoppingCartViewTests {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun addAndClear_refreshDisplayedCart() {
        val repo = object : ProductRepository {
            override fun products() = listOf(Product("Keyboard", 80.0), Product("Mouse", 45.0))
        }
        val vm = ShopViewModel(repo)
        composeTestRule.setContent {
            AndroidTestingCh10Theme { ShoppingCartView(vm) }
        }

        composeTestRule.onNodeWithTag("add_Keyboard").performClick()
        composeTestRule.onNodeWithTag("add_Mouse").performClick()
        composeTestRule.onNodeWithTag("cart_item_count").assertTextEquals("Items: 2")
        composeTestRule.onNodeWithTag("cart_total").assertTextEquals("Total: $112.50")
        composeTestRule.onNodeWithTag("clear_cart_button").performClick()
        composeTestRule.onNodeWithTag("cart_item_count").assertTextEquals("Items: 0")
        composeTestRule.onNodeWithTag("cart_total").assertTextEquals("Total: $0.00")
    }
}
```

Add a remove-button case as a follow-up. This test checks rendering after cart mutations,
not just the plain view model's return values.

## Bonus — A Suspending Auth Repository

Only for the bonus, add under `[libraries]` in the version catalog:

```toml
kotlinx-coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version = "1.9.0" }
```

Add `testImplementation(libs.kotlinx.coroutines.test)` to the app dependencies.
Align its version with the coroutine runtime resolved by Gradle if a newer version is
selected; use the `dependencyInsight` command below before preparing this bonus.

Create `AuthApi.kt` and `SuspendLoginService.kt` alongside the synchronous service:

```kotlin
package com.example.androidtestingch10

interface AuthApi {
    suspend fun passwordFor(email: String): String?
}

class SuspendLoginService(private val api: AuthApi) {
    suspend fun login(email: String, password: String): LoginResult {
        LoginValidator.validate(email, password)?.let { return LoginResult.Invalid(it) }
        return if (api.passwordFor(email) == password) LoginResult.Success
        else LoginResult.WrongCredentials
    }
}
```

Create `SuspendLoginServiceTest.kt`:

```kotlin
package com.example.androidtestingch10

import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SuspendLoginServiceTest {
    @Test
    fun suspendingLookup_returnsSuccess() = runTest {
        val api = mock<AuthApi>()
        whenever(api.passwordFor("daniel@sdgku.edu")).thenReturn("123456789")

        val result = SuspendLoginService(api).login("daniel@sdgku.edu", "123456789")

        assertEquals(LoginResult.Success, result)
        verify(api).passwordFor("daniel@sdgku.edu")
    }
}
```

This bonus leaves the synchronous UI unchanged. Migrating the actual screen requires
a coroutine scope, loading/error state, and repeated-submission handling; do not call
a suspend function directly from a non-suspend button callback.

Mockito uses the same stubbing and verification APIs for suspend functions inside
`runTest`; no `coEvery` or `coVerify` APIs are needed.

For a spy, add a JVM test with `org.mockito.kotlin.spy` and `org.mockito.kotlin.verify`:

```kotlin
val realRepo = FakeUserRepository().withUser("ana@example.com", "password123")
val spied = spy(realRepo)
assertEquals(LoginResult.Success, LoginService(spied).login("ana@example.com", "password123"))
verify(spied).passwordFor("ana@example.com")
```

## Wrap-Up

**Pitfalls:**

1. Over-mocking makes tests mirror implementation details; verify meaningful boundaries.
2. Wrap third-party SDKs behind interfaces you own instead of mocking their internals.
3. Construct value objects (`Product`, `LoginResult`); do not mock them.
4. An object providing only canned answers plays the stub role even if created with `mock()`.
5. Plain mutable state is not automatically observable by Compose.
6. Test-source helpers belong to their source set; do not import JVM test fakes into the app.

**Takeaways:** doubles isolate collaborators; stubs support state checks; mocks support
interaction checks; constructor DI enables substitution; composition roots choose real
implementations.

## Homework

1. Extend the suspending service tests for unknown users and invalid input. Use
    `verifyNoInteractions(api)` for the invalid-input short circuit.
2. Add a `FailingProductRepository`. The current view model propagates exceptions from its
   constructor. Test that contract first, then TDD a different decision if desired, such as
   explicit error state rather than silently treating failure as an empty catalog.
3. Replace one Mockito stub with a hand-written fake and explain which reads better.
4. Add cart boundary tests at exactly 100 and 200, plus a UI remove-button test.

## Commands Cheat Sheet

```bash
# All JVM tests; no emulator required
./gradlew :app:testDebugUnitTest

# Focused tests after creating the exercise classes
./gradlew :app:testDebugUnitTest --tests '*LoginService*Test' --tests '*ShopViewModel*Test'

# Compile app/device tests without an emulator
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest

# UI/device tests; requires a connected device or running emulator
./gradlew :app:connectedDebugAndroidTest

# Inspect the coroutine version for the bonus
./gradlew :app:dependencyInsight --dependency kotlinx-coroutines-core --configuration debugUnitTestRuntimeClasspath

# JVM report
open app/build/reports/tests/testDebugUnitTest/index.html
```

## Mockito-Kotlin Cheat Sheet

```kotlin
import org.mockito.kotlin.*

val repo = mock<UserRepository>()
whenever(repo.passwordFor("a@b.com")).thenReturn("password123")
whenever(repo.passwordFor(any())).thenThrow(IllegalStateException("Store unavailable"))
verify(repo).passwordFor("a@b.com")
verify(repo, never()).passwordFor(any())
verifyNoInteractions(repo)
verifyNoMoreInteractions(repo)
val spied = spy(FakeUserRepository())
doReturn("password123").whenever(spied).passwordFor("a@b.com")

// For suspend functions, inside runTest:
whenever(api.passwordFor(any())).thenReturn("password123")
verify(api).passwordFor(any())
```

These are independent examples, not one test to run in sequence. Mockito mocks return
defaults for unstubbed calls, which can hide missing setup. Stub values explicitly and
use `MockitoJUnitRunner.StrictStubs` for pure JUnit tests when helpful. Keep the
`RobolectricTestRunner` on Compose JVM tests.