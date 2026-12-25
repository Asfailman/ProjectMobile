package com.example.projectmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class CustomerMenuAdapter(
    private val items: List<Product>,
    private val onAddToCartClick: (Product) -> Unit
) : RecyclerView.Adapter<CustomerMenuAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.itemTitle)
        val description: TextView = view.findViewById(R.id.itemDescription)
        val price: TextView = view.findViewById(R.id.itemPrice)
        val editButton: Button = view.findViewById(R.id.editButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_layout, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val product = items[position]
        holder.title.text = product.title
        holder.description.text = product.description
        holder.price.text = String.format("$%.2f", product.price)

        holder.editButton.text = "Add to Cart"
        holder.editButton.setOnClickListener {
            onAddToCartClick(product)
        }
    }

    override fun getItemCount() = items.size
}