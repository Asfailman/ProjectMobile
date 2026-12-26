package com.example.projectmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.projectmobile.data.MenuItemEntity

class CustomerMenuAdapter(
    private var items: List<MenuItemEntity>,
    private val onItemClick: (MenuItemEntity) -> Unit,
    private val onAddToCartClick: (MenuItemEntity) -> Unit,
    private val onFavoriteClick: (MenuItemEntity) -> Unit
) : RecyclerView.Adapter<CustomerMenuAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.itemCategoryIcon)
        val category: TextView = view.findViewById(R.id.itemCategoryText)
        val title: TextView = view.findViewById(R.id.itemTitle)
        val description: TextView = view.findViewById(R.id.itemDescription)
        val price: TextView = view.findViewById(R.id.itemPrice)
        val addButton: Button = view.findViewById(R.id.editButton)
        val favoriteButton: ImageButton = view.findViewById(R.id.favoriteButton)
    }

    fun submitList(newItems: List<MenuItemEntity>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_layout, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val product = items[position]
        val fallback = CategoryVisuals.photoRes(product.imageKey)
        if (product.imageUrl.isNotBlank()) {
            holder.icon.load(product.imageUrl) {
                crossfade(true)
                placeholder(fallback)
                error(fallback)
            }
        } else {
            holder.icon.setImageResource(fallback)
        }
        holder.category.text = product.category
        holder.title.text = product.title
        holder.description.text = product.description
        holder.price.text = FormatUtils.formatPrice(product.price)

        holder.favoriteButton.setImageResource(
            if (product.isFavorite) R.drawable.ic_qb_heart_filled else R.drawable.ic_qb_heart_outline
        )
        holder.favoriteButton.setOnClickListener {
            onFavoriteClick(product)
        }

        if (product.isAvailable) {
            holder.itemView.isEnabled = true
            holder.itemView.setOnClickListener { onItemClick(product) }
            holder.addButton.isEnabled = true
            holder.addButton.alpha = 1f
            holder.addButton.setText(R.string.action_add_to_cart)
            holder.addButton.setOnClickListener {
                onAddToCartClick(product)
            }
        } else {
            holder.itemView.setOnClickListener(null)
            holder.addButton.isEnabled = false
            holder.addButton.alpha = 0.55f
            holder.addButton.setText(R.string.action_sold_out)
            holder.addButton.setOnClickListener(null)
        }
    }

    override fun getItemCount() = items.size
}
