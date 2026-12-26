package com.example.projectmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.projectmobile.data.MenuItemEntity

class AdminMenuAdapter(
    private var items: List<MenuItemEntity>,
    private val onEditClick: (MenuItemEntity) -> Unit,
    private val onDeleteClick: (MenuItemEntity) -> Unit
) : RecyclerView.Adapter<AdminMenuAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.adminItemIcon)
        val meta: TextView = view.findViewById(R.id.adminItemMeta)
        val title: TextView = view.findViewById(R.id.adminItemTitle)
        val price: TextView = view.findViewById(R.id.adminItemPrice)
        val editButton: ImageButton = view.findViewById(R.id.adminEditMenuButton)
        val deleteButton: ImageButton = view.findViewById(R.id.adminDeleteMenuButton)
    }

    fun submitList(newItems: List<MenuItemEntity>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_menu, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val fallback = CategoryVisuals.photoRes(item.imageKey)
        if (item.imageUrl.isNotBlank()) {
            holder.icon.load(item.imageUrl) {
                crossfade(true)
                placeholder(fallback)
                error(fallback)
            }
        } else {
            holder.icon.setImageResource(fallback)
        }
        val availability = if (item.isAvailable) "Available" else "Sold out"
        val featuredTag = if (item.isFeatured) " • Featured" else ""
        holder.meta.text = "${item.category} • $availability$featuredTag"
        holder.title.text = item.title
        holder.price.text = FormatUtils.formatRmExact(item.price)

        holder.editButton.setOnClickListener { onEditClick(item) }
        holder.deleteButton.setOnClickListener { onDeleteClick(item) }
    }

    override fun getItemCount() = items.size
}
