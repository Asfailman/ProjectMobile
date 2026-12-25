package com.example.projectmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class OrderAdapter(
    private val orders: List<Order>,
    private val isAdmin: Boolean,
    private val onUpdateClick: (Order) -> Unit
) : RecyclerView.Adapter<OrderAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val orderId: TextView = view.findViewById(R.id.orderIdText)
        val customerName: TextView = view.findViewById(R.id.customerNameText)
        val orderStatus: TextView = view.findViewById(R.id.orderStatusText)
        val orderItems: TextView = view.findViewById(R.id.orderItemsText)
        val orderTotal: TextView = view.findViewById(R.id.orderTotalText)
        val updateButton: Button = view.findViewById(R.id.updateStatusButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_order, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val order = orders[position]
        holder.orderId.text = "Order #${order.orderId}"
        holder.customerName.text = "Customer: ${order.customerName}"
        holder.orderStatus.text = order.status
        holder.orderTotal.text = String.format("Total: $%.2f", order.totalPrice)

        val itemsStr = order.items.joinToString(", ") { "${it.quantity}x ${it.product.title}" }
        holder.orderItems.text = itemsStr

        if (isAdmin) {
            holder.updateButton.visibility = View.VISIBLE
            holder.updateButton.setOnClickListener {
                onUpdateClick(order)
            }
        } else {
            holder.updateButton.visibility = View.GONE
        }
    }

    override fun getItemCount() = orders.size
}