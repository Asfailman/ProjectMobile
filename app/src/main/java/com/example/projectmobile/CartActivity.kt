package com.example.projectmobile

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class CartActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        val backButton = findViewById<ImageView>(R.id.backButton)
        val cartItemsText = findViewById<TextView>(R.id.cartItemsText)
        val cartTotalText = findViewById<TextView>(R.id.cartTotalText)
        val paymentButton = findViewById<Button>(R.id.paymentButton)

        backButton.setOnClickListener {
            finish()
        }

        if (DataManager.cart.isEmpty()) {
            cartItemsText.text = "Your cart is empty."
            cartTotalText.text = "Total: $0.00"
            paymentButton.isEnabled = false
        } else {
            val itemsBuilder = StringBuilder()
            for (item in DataManager.cart) {
                itemsBuilder.append("${item.quantity}x ${item.product.title} - $${String.format("%.2f", item.product.price * item.quantity)}\n\n")
            }
            cartItemsText.text = itemsBuilder.toString()
            cartTotalText.text = String.format("Total: $%.2f", DataManager.getCartTotal())
            paymentButton.isEnabled = true
        }

        paymentButton.setOnClickListener {
            val sharedPreferences = getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
            val username = sharedPreferences.getString("Username", "Customer") ?: "Customer"

            // Create Order
            val newOrder = Order(
                customerName = username,
                items = DataManager.cart.toList(), // Copy current cart
                totalPrice = DataManager.getCartTotal()
            )
            DataManager.ordersList.add(newOrder)

            // Clear Cart
            DataManager.clearCart()

            Toast.makeText(this, "Payment successful! Order placed.", Toast.LENGTH_SHORT).show()
            finish() // Return to Menu
        }
    }
}