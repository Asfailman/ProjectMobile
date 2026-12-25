package com.example.projectmobile

import android.content.Context
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class CustomerOrdersActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_customer_orders)

        findViewById<ImageView>(R.id.backButton).setOnClickListener {
            finish()
        }

        val sharedPreferences = getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        val username = sharedPreferences.getString("Username", "Customer") ?: "Customer"

        val myOrders = DataManager.ordersList.filter { it.customerName == username }

        val recyclerView = findViewById<RecyclerView>(R.id.ordersRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val adapter = OrderAdapter(myOrders, isAdmin = false) { }
        recyclerView.adapter = adapter
    }
}