package com.example.androidtestingch10

class ShoppingCart {

    private var products = mutableListOf<Product>()

    fun removeItem(product: Product) {
        products.remove(product)
    }

    fun addItem(product: Product) {
        products.add(product)
    }

    fun getItemCount(): Int {
        return products.size
    }

    fun getProducsSummary(): String {
        return products.joinToString(separator = " ") { "Name: ${it.name} Price: ${it.price}" }
    }

    fun getTotalPrice(): Double {
        val total = products.sumOf { it.price }
        var percentage = 1.0
        when {
            total > 200 -> percentage = 0.8
            total > 100 -> percentage = 0.9
        }
        return total * percentage
    }

    fun clear() {
        products.clear()
    }
}

