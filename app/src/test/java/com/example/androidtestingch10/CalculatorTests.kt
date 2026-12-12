package com.example.androidtestingch10

import org.junit.Test

class CalculatorTests {

    @Test
    fun testAddition() {
        val calculator = Calculator()
        val result = calculator.add(5, 5)
        assert(result == 10)
    }

}