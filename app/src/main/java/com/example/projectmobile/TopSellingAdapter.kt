package com.example.projectmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.TopSellingItem

class TopSellingAdapter(
    private var items: List<TopSellingItem>
) : RecyclerView.Adapter<TopSellingAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val rank: TextView = view.findViewById(R.id.topSellingRank)
        val title: TextView = view.findViewById(R.id.topSellingTitle)
        val qty: TextView = view.findViewById(R.id.topSellingQty)
        val revenue: TextView = view.findViewById(R.id.topSellingRevenue)
    }

    fun submitList(newItems: List<TopSellingItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_top_selling, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.rank.text = (position + 1).toString()
        holder.title.text = item.title
        holder.qty.text = if (item.totalQty == 1) "1 sold" else "${item.totalQty} sold"
        holder.revenue.text = FormatUtils.formatPrice(item.totalRevenue)
    }

    override fun getItemCount() = items.size
}
