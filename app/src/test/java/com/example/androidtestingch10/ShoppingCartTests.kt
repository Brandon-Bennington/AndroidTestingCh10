package com.example.androidtestingch10

import org.junit.Before
import org.junit.Test


/**
 * Requirements
 * 1. Create an empty shopping cart
 * 2. Users should be able to add items to the shopping cart
 * 3. Users should be able to remove items from the shopping cart
 * 4. Users should be able to view a summary of the items in the shopping cart
 * 5. Users should be able to view the total price of the items in the shopping cart
 * 6. Users should be able to clear the shopping cart
 * 7. If the subtotal is greater than $100, the user should receive a 10% discount
 * 8. If the subtotal is greater than $200, the user should receive a 20% discount
 */

class ShoppingCartTests {

    var shoppingCart: ShoppingCart = ShoppingCart()
    // Executed before each test case
    @Before
    fun setUp() {
        // Initialize the shopping cart before each test

        // Arrange
        shoppingCart = ShoppingCart()
    }

    // REQ1
    @Test
    fun testWhenCreatingShoppingCartItHas0Items() {
        // Act
        val itemCount = shoppingCart.getItemCount()

        // Assert
        assert(itemCount == 0)
    }

    // REQ2
    @Test
    fun testWhenAddingItemsToShoppingCartTheItemCountIncreases() {
        // ARRANGE
        val mouse = Product("Mouse", 25.0)
        shoppingCart.addItem(mouse)
        //ACT
        val itemCount = shoppingCart.getItemCount()


        // Assert
        assert(itemCount == 1)
    }

    // REQ3
    @Test
    fun testWhenRemovingItemsFromShoppingCartTheItemCountDecreases() {
        // ARRANGE
        val mouse = Product("Mouse", 25.0)
        shoppingCart.addItem(mouse)

        // ACT
        var itemCount = shoppingCart.getItemCount()

        // ASSERT
        assert(itemCount == 1)

        // ACT
        shoppingCart.removeItem(mouse)
        itemCount = shoppingCart.getItemCount()

        // ASSERT
        assert(itemCount == 0)
    }

    // REQ4
    @Test
    fun testWhenGettingItemShoppingCartSummaryReturnsSummary() {
        // ARRANGE
        val mouse = Product("Mouse", 25.0)
        shoppingCart.addItem(mouse)

        // ACT
        assert(shoppingCart.getProducsSummary() == "Name: Mouse Price: 25.0")
    }

    // REQ5
    @Test
    fun testWhenGettingTotalPriceShoppingCartReturnsCorrectTotal() {

        // ARRANGE
        val mouse = Product("Mouse", 25.0)
        shoppingCart.addItem(mouse)

        val keyboard = Product("Keyboard", 25.0)
        shoppingCart.addItem(keyboard)

        // ACT
        val totalPrice = shoppingCart.getTotalPrice()

        // ASSERT
        assert(totalPrice == 50.0)
    }

    // REQ6
    @Test
    fun testWhenClearingShoppingCartTheItemCountIs0() {
        // ARRANGE
        val mouse = Product("Mouse", 25.0)
        shoppingCart.addItem(mouse)

        val keyboard = Product("Keyboard", 25.0)
        shoppingCart.addItem(keyboard)

        // ACT
        shoppingCart.clear()

        // ASSERT
        assert(shoppingCart.getItemCount() == 0)

    }

    // REQ7
    @Test
    fun testWhenSubtotalIsGreaterThan100UserReceives10PercentDiscount() {
        // ARRANGE
        val mouse = Product("Mouse", 100.0)
        shoppingCart.addItem(mouse)

        val keyboard = Product("Keyboard", 50.0)
        shoppingCart.addItem(keyboard)

        // ACT
        val totalPrice = shoppingCart.getTotalPrice()

        // ASSERT
        assert(totalPrice == 135.0)
    }

    // REQ8
    @Test
    fun testWhenSubtotalIsGreaterThan200UserReceives20PercentDiscount() {
        // ARRANGE
        val mouse = Product("Mouse", 200.0)
        shoppingCart.addItem(mouse)

        val keyboard = Product("Keyboard", 200.0)
        shoppingCart.addItem(keyboard)

        // ACT
        val totalPrice = shoppingCart.getTotalPrice()

        // ASSERT
        assert(totalPrice == 320.0)
    }
}
