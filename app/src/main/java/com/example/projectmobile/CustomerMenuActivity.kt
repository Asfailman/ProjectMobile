package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton

class CustomerMenuActivity : AppCompatActivity() {

    private lateinit var adapter: CustomerMenuAdapter
    private lateinit var cartFab: ExtendedFloatingActionButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_customer_menu)

        val sharedPreferences = getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        val savedUsername = sharedPreferences.getString("Username", "Customer")

        val welcomeText = findViewById<TextView>(R.id.welcomeText)
        welcomeText.text = "Welcome, $savedUsername!"

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = CustomerMenuAdapter(DataManager.menuList) { product ->
            val existingItem = DataManager.cart.find { it.product.title == product.title }
            if (existingItem != null) {
                existingItem.quantity++
            } else {
                DataManager.cart.add(CartItem(product))
            }
            updateCartFab()
            Toast.makeText(this, "${product.title} added to cart", Toast.LENGTH_SHORT).show()
        }
        recyclerView.adapter = adapter

        cartFab = findViewById(R.id.cartFab)
        cartFab.setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }

        findViewById<Button>(R.id.myOrdersButton).setOnClickListener {
            startActivity(Intent(this, CustomerOrdersActivity::class.java))
        }

        findViewById<ImageView>(R.id.logoutButton).setOnClickListener {
            val editor = sharedPreferences.edit()
            editor.putBoolean("isLoggedIn", false)
            editor.apply()

            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        updateCartFab()
    }

    private fun updateCartFab() {
        val totalItems = DataManager.cart.sumOf { it.quantity }
        cartFab.text = "Cart ($totalItems)"
    }
}