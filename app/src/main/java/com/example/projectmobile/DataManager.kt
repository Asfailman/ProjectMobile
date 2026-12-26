package com.example.projectmobile

import java.util.UUID

data class CartItem(val product: Product, var quantity: Int = 1)

data class Order(
    val orderId: String = UUID.randomUUID().toString().substring(0, 8).uppercase(),
    val customerName: String,
    val items: List<CartItem>,
    val totalPrice: Double,
    var status: String = "Pending" // "Pending", "Preparing", "Completed"
)

object DataManager {
    val menuList = mutableListOf(
        Product("Classic Cheeseburger", "Beef patty, cheddar, lettuce, tomato", 8.99),
        Product("Pepperoni Pizza", "Large 14-inch, mozzarella, pepperoni", 14.50),
        Product("Spicy Chicken Wings", "6 pieces with blue cheese dip", 7.25),
        Product("Caesar Salad", "Romaine, croutons, parmesan", 6.50)
    )

    val cart = mutableListOf<CartItem>()
    val ordersList = mutableListOf<Order>()

    fun clearCart() {
        cart.clear()
    }

    fun getCartTotal(): Double {
        return cart.sumOf { it.product.price * it.quantity }
    }
}