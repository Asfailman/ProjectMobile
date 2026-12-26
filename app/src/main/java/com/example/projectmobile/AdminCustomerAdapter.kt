package com.example.projectmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.CustomerEntity

class AdminCustomerAdapter(
    private var items: List<CustomerEntity>,
    private val onEditClick: (CustomerEntity) -> Unit,
    private val onDeleteClick: (CustomerEntity) -> Unit
) : RecyclerView.Adapter<AdminCustomerAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val initialAvatar: TextView = view.findViewById(R.id.customerInitialAvatar)
        val username: TextView = view.findViewById(R.id.customerUsernameText)
        val email: TextView = view.findViewById(R.id.customerEmailText)
        val meta: TextView = view.findViewById(R.id.customerMetaText)
        val editButton: ImageButton = view.findViewById(R.id.editCustomerButton)
        val deleteButton: ImageButton = view.findViewById(R.id.deleteCustomerButton)
    }

    fun submitList(newItems: List<CustomerEntity>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_customer, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val customer = items[position]
        val initial = customer.username.firstOrNull()?.uppercase() ?: "C"
        holder.initialAvatar.text = initial
        holder.username.text = customer.username
        holder.email.text = customer.email
        val phonePart = if (customer.phone.isNotBlank()) " • ${customer.phone}" else ""
        holder.meta.text = "${customer.role} • ${customer.status}$phonePart"

        holder.editButton.setOnClickListener { onEditClick(customer) }
        holder.deleteButton.setOnClickListener { onDeleteClick(customer) }
    }

    override fun getItemCount() = items.size
}
