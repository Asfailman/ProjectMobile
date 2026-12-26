package com.example.projectmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.CartItemEntity

class CartAdapter(
    private var items: List<CartItemEntity>,
    private val onQuantityChange: (CartItemEntity, Int) -> Unit,
    private val onRemove: (CartItemEntity) -> Unit
) : RecyclerView.Adapter<CartAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val photo: ImageView = view.findViewById(R.id.cartItemPhoto)
        val title: TextView = view.findViewById(R.id.cartItemTitle)
        val options: TextView = view.findViewById(R.id.cartItemOptions)
        val unitPrice: TextView = view.findViewById(R.id.cartItemUnitPrice)
        val subtotal: TextView = view.findViewById(R.id.cartItemSubtotal)
        val quantity: TextView = view.findViewById(R.id.quantityText)
        val decreaseButton: ImageButton = view.findViewById(R.id.decreaseButton)
        val increaseButton: ImageButton = view.findViewById(R.id.increaseButton)
        val removeButton: ImageButton = view.findViewById(R.id.removeItemButton)
    }

    fun submitList(newItems: List<CartItemEntity>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_cart, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.photo.setImageResource(CategoryVisuals.photoRes(item.category))
        holder.title.text = item.title
        val optionStr = item.optionSummary()
        if (optionStr.isBlank()) {
            holder.options.visibility = View.GONE
        } else {
            holder.options.visibility = View.VISIBLE
            holder.options.text = optionStr
        }
        holder.unitPrice.text = "${FormatUtils.formatPrice(item.unitPrice)} each"
        holder.subtotal.text = FormatUtils.formatPrice(item.unitPrice * item.quantity)
        holder.quantity.text = item.quantity.toString()

        holder.decreaseButton.setOnClickListener {
            onQuantityChange(item, item.quantity - 1)
        }
        holder.increaseButton.setOnClickListener {
            onQuantityChange(item, item.quantity + 1)
        }
        holder.removeButton.setOnClickListener {
            onRemove(item)
        }
    }

    override fun getItemCount() = items.size
}
