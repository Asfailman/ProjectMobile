package com.example.projectmobile

import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AdminOrdersActivity : AppCompatActivity() {

    private lateinit var adapter: OrderAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_orders)

        findViewById<ImageView>(R.id.backButton).setOnClickListener {
            finish()
        }

        val recyclerView = findViewById<RecyclerView>(R.id.ordersRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = OrderAdapter(DataManager.ordersList, isAdmin = true) { order ->
            showUpdateStatusDialog(order)
        }
        recyclerView.adapter = adapter
    }

    private fun showUpdateStatusDialog(order: Order) {
        val statuses = arrayOf("Pending", "Preparing", "Completed")
        val checkedItem = statuses.indexOf(order.status).takeIf { it >= 0 } ?: 0

        AlertDialog.Builder(this)
            .setTitle("Update Order Status")
            .setSingleChoiceItems(statuses, checkedItem) { dialog, which ->
                order.status = statuses[which]
                adapter.notifyDataSetChanged()
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}