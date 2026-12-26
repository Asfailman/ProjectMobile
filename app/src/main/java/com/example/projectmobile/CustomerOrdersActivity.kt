package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.OrderEntity
import com.example.projectmobile.data.QuickBiteRepository
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class CustomerOrdersActivity : AppCompatActivity() {

    private lateinit var repository: QuickBiteRepository
    private lateinit var adapter: OrderAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyStateLayout: View
    private lateinit var loyaltyPointsText: TextView
    private lateinit var loyaltyHintText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_customer_orders)

        repository = QuickBiteRepository(this)

        findViewById<ImageButton>(R.id.backButton).setOnClickListener { finish() }

        loyaltyPointsText = findViewById(R.id.loyaltyPointsText)
        loyaltyHintText = findViewById(R.id.loyaltyHintText)
        recyclerView = findViewById(R.id.ordersRecyclerView)
        emptyStateLayout = findViewById(R.id.emptyStateLayout)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = OrderAdapter(
            orders = emptyList(),
            isAdmin = false,
            onUpdateClick = {},
            onReorderClick = { order -> handleReorder(order) },
            onReceiptClick = { order -> showReceiptDialog(order) }
        )
        recyclerView.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        loadOrders()
    }

    private fun loadOrders() {
        val sharedPreferences = getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        val username = sharedPreferences.getString("Username", "Customer") ?: "Customer"
        val email = sharedPreferences.getString("Email", "").orEmpty()

        lifecycleScope.launch {
            val pts = repository.getCustomerLoyaltyPoints(username, email)
            loyaltyPointsText.text = "$pts pts"
            loyaltyHintText.text = if (pts >= CategoryVisuals.REDEEM_POINTS_COST) {
                "Ready to redeem RM 5.00 off in cart"
            } else {
                "Earn 1 pt per RM 1 on completed orders"
            }

            val myOrders = repository.getOrdersForCustomer(username, email)
            adapter.submitList(myOrders)
            recyclerView.visibility = if (myOrders.isEmpty()) View.GONE else View.VISIBLE
            emptyStateLayout.visibility = if (myOrders.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun handleReorder(order: OrderEntity) {
        lifecycleScope.launch {
            val count = repository.reorder(order.orderId)
            if (count > 0) {
                QuickToast.show(
                    this@CustomerOrdersActivity,
                    "Added $count item(s) to cart"
                )
                startActivity(Intent(this@CustomerOrdersActivity, CartActivity::class.java))
            } else {
                QuickToast.show(
                    this@CustomerOrdersActivity,
                    "Items from this order are no longer available"
                )
            }
        }
    }

    private fun showReceiptDialog(order: OrderEntity) {
        val receipt = buildString {
            appendLine("Order #${order.orderId}")
            appendLine("Status: ${order.status}")
            appendLine("Type: ${order.orderType}" + if (order.tableOrAddress.isNotBlank()) " (${order.tableOrAddress})" else "")
            appendLine("Payment: ${order.paymentMethod}")
            appendLine("Date: ${FormatUtils.formatDateTime(order.createdAt)}")
            appendLine()
            appendLine("Items:")
            appendLine(order.itemsSummary)
            appendLine()
            appendLine("Subtotal: ${FormatUtils.formatPrice(if (order.subtotal > 0.0) order.subtotal else order.totalPrice)}")
            if (order.deliveryFee > 0.0) {
                appendLine("Delivery fee: ${FormatUtils.formatPrice(order.deliveryFee)}")
            }
            if (order.discountAmount > 0.0) {
                appendLine("Discount (${order.voucherCode}): -${FormatUtils.formatPrice(order.discountAmount)}")
            }
            appendLine("Total: ${FormatUtils.formatPrice(order.totalPrice)}")
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Order receipt")
            .setMessage(receipt)
            .setPositiveButton("Close", null)
            .show()
    }
}
