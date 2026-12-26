package com.example.projectmobile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.OrderEntity
import com.example.projectmobile.data.QuickBiteRepository
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class AdminOrdersFragment : Fragment() {

    private lateinit var repository: QuickBiteRepository
    private lateinit var adapter: OrderAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyLayout: View
    private lateinit var statusChips: ChipGroup

    private var selectedStatus: String = "All"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_admin_orders, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = QuickBiteRepository(requireContext())

        selectedStatus = arguments?.getString(ARG_INITIAL_STATUS) ?: "All"

        recyclerView = view.findViewById(R.id.adminOrdersRecyclerView)
        emptyLayout = view.findViewById(R.id.adminOrdersEmptyLayout)
        statusChips = view.findViewById(R.id.adminOrderStatusChips)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = OrderAdapter(
            orders = emptyList(),
            isAdmin = true,
            onUpdateClick = { order -> showUpdateStatusDialog(order) },
            onDeleteClick = { order -> confirmDeleteOrder(order) },
            onReceiptClick = { order -> showReceiptDialog(order) }
        )
        recyclerView.adapter = adapter

        setupStatusChips()
        loadOrders()
    }

    private fun setupStatusChips() {
        statusChips.removeAllViews()
        CategoryVisuals.ORDER_FILTER_STATUSES.forEach { status ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = status
                isCheckable = true
                isChecked = status == selectedStatus
                minimumHeight = (44 * resources.displayMetrics.density).toInt()
            }
            statusChips.addView(chip)
        }
        statusChips.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedId) ?: return@setOnCheckedStateChangeListener
            selectedStatus = chip.text.toString()
            loadOrders()
        }
    }

    private fun loadOrders() {
        viewLifecycleOwner.lifecycleScope.launch {
            val orders = repository.getAllOrders(selectedStatus)
            adapter.submitList(orders)
            recyclerView.visibility = if (orders.isEmpty()) View.GONE else View.VISIBLE
            emptyLayout.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun showUpdateStatusDialog(order: OrderEntity) {
        val statuses = CategoryVisuals.ORDER_STATUSES.toTypedArray()
        val checkedIndex = statuses.indexOf(order.status).takeIf { it >= 0 } ?: 0

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Update order #${order.orderId}")
            .setSingleChoiceItems(statuses, checkedIndex) { dialog, which ->
                val newStatus = statuses[which]
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.updateOrderStatus(order.orderId, newStatus)
                    QuickToast.show(
                        requireContext(),
                        "Order #${order.orderId} set to $newStatus"
                    )
                    loadOrders()
                    dialog.dismiss()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun showReceiptDialog(order: OrderEntity) {
        val receipt = buildString {
            appendLine("Order #${order.orderId}")
            appendLine("Customer: ${order.customerName}" + if (order.customerEmail.isNotBlank()) " (${order.customerEmail})" else "")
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
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Order receipt")
            .setMessage(receipt)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun confirmDeleteOrder(order: OrderEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete order #${order.orderId}?")
            .setMessage("This permanently removes the order and its items from the local database.")
            .setPositiveButton(R.string.action_delete) { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.deleteOrder(order.orderId)
                    QuickToast.show(
                        requireContext(),
                        "Deleted order #${order.orderId}"
                    )
                    loadOrders()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    companion object {
        private const val ARG_INITIAL_STATUS = "initial_status"

        fun newInstance(initialStatus: String = "All"): AdminOrdersFragment {
            return AdminOrdersFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_INITIAL_STATUS, initialStatus)
                }
            }
        }
    }
}
