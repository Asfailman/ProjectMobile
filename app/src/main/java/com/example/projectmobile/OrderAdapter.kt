package com.example.projectmobile

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.OrderEntity

class OrderAdapter(
    private var orders: List<OrderEntity>,
    private val isAdmin: Boolean,
    private val onUpdateClick: (OrderEntity) -> Unit,
    private val onDeleteClick: ((OrderEntity) -> Unit)? = null,
    private val onReorderClick: ((OrderEntity) -> Unit)? = null,
    private val onReceiptClick: ((OrderEntity) -> Unit)? = null
) : RecyclerView.Adapter<OrderAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val orderId: TextView = view.findViewById(R.id.orderIdText)
        val customerName: TextView = view.findViewById(R.id.customerNameText)
        val orderMeta: TextView = view.findViewById(R.id.orderMetaText)
        val orderDate: TextView = view.findViewById(R.id.orderDateText)
        val orderStatus: TextView = view.findViewById(R.id.orderStatusText)
        val trackerContainer: View = view.findViewById(R.id.orderTrackerContainer)
        val stepPendingBar: View = view.findViewById(R.id.stepPendingBar)
        val stepPreparingBar: View = view.findViewById(R.id.stepPreparingBar)
        val stepReadyBar: View = view.findViewById(R.id.stepReadyBar)
        val stepCompletedBar: View = view.findViewById(R.id.stepCompletedBar)
        val orderItems: TextView = view.findViewById(R.id.orderItemsText)
        val orderDiscount: TextView = view.findViewById(R.id.orderDiscountText)
        val orderTotal: TextView = view.findViewById(R.id.orderTotalText)
        val reorderButton: Button = view.findViewById(R.id.reorderButton)
        val updateButton: Button = view.findViewById(R.id.updateStatusButton)
        val deleteButton: ImageButton = view.findViewById(R.id.deleteOrderButton)
    }

    fun submitList(newOrders: List<OrderEntity>) {
        orders = newOrders
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_order, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val order = orders[position]
        val context = holder.itemView.context

        holder.orderId.text = "Order #${order.orderId}"
        holder.customerName.text = if (order.customerEmail.isNotBlank()) {
            "${order.customerName} (${order.customerEmail})"
        } else {
            order.customerName
        }

        val detailSuffix = if (order.tableOrAddress.isNotBlank()) " (${order.tableOrAddress})" else ""
        holder.orderMeta.text = "${order.orderType}$detailSuffix • ${order.paymentMethod}"
        holder.orderDate.text = FormatUtils.formatDateTime(order.createdAt)
        holder.orderStatus.text = order.status
        holder.orderTotal.text = "Total: ${FormatUtils.formatPrice(order.totalPrice)}"

        val (textColorRes, bgColorRes) = FormatUtils.statusColors(order.status)
        holder.orderStatus.setTextColor(ContextCompat.getColor(context, textColorRes))
        ViewCompat.setBackgroundTintList(
            holder.orderStatus,
            ColorStateList.valueOf(ContextCompat.getColor(context, bgColorRes))
        )

        if (order.discountAmount > 0.0) {
            holder.orderDiscount.visibility = View.VISIBLE
            val codePart = if (order.voucherCode.isNotBlank()) " (${order.voucherCode})" else ""
            holder.orderDiscount.text =
                "Saved ${FormatUtils.formatPrice(order.discountAmount)}$codePart"
        } else {
            holder.orderDiscount.visibility = View.GONE
        }

        holder.orderItems.text = order.itemsSummary

        // Visual 4-step tracker for customer non-cancelled orders
        if (!isAdmin && order.status != "Cancelled") {
            holder.trackerContainer.visibility = View.VISIBLE
            val activeColor = ContextCompat.getColor(context, R.color.qb_primary)
            val inactiveColor = ContextCompat.getColor(context, R.color.qb_outline)
            val step = when (order.status) {
                "Completed" -> 4
                "Ready" -> 3
                "Preparing" -> 2
                else -> 1
            }
            holder.stepPendingBar.setBackgroundColor(if (step >= 1) activeColor else inactiveColor)
            holder.stepPreparingBar.setBackgroundColor(if (step >= 2) activeColor else inactiveColor)
            holder.stepReadyBar.setBackgroundColor(if (step >= 3) activeColor else inactiveColor)
            holder.stepCompletedBar.setBackgroundColor(if (step >= 4) activeColor else inactiveColor)
        } else {
            holder.trackerContainer.visibility = View.GONE
        }

        holder.itemView.setOnClickListener {
            onReceiptClick?.invoke(order)
        }

        if (isAdmin) {
            holder.reorderButton.visibility = View.GONE
            holder.updateButton.visibility = View.VISIBLE
            holder.updateButton.setOnClickListener { onUpdateClick(order) }
            if (onDeleteClick != null) {
                holder.deleteButton.visibility = View.VISIBLE
                holder.deleteButton.setOnClickListener { onDeleteClick.invoke(order) }
            } else {
                holder.deleteButton.visibility = View.GONE
            }
        } else {
            holder.updateButton.visibility = View.GONE
            holder.deleteButton.visibility = View.GONE
            if (onReorderClick != null) {
                holder.reorderButton.visibility = View.VISIBLE
                holder.reorderButton.setOnClickListener { onReorderClick.invoke(order) }
            } else {
                holder.reorderButton.visibility = View.GONE
            }
        }
    }

    override fun getItemCount() = orders.size
}
