package com.example.projectmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.VoucherEntity

class AdminVoucherAdapter(
    private var items: List<VoucherEntity>,
    private val onEditClick: (VoucherEntity) -> Unit,
    private val onDeleteClick: (VoucherEntity) -> Unit
) : RecyclerView.Adapter<AdminVoucherAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val codeText: TextView = view.findViewById(R.id.voucherCodeText)
        val descText: TextView = view.findViewById(R.id.voucherDescText)
        val metaText: TextView = view.findViewById(R.id.voucherMetaText)
        val editButton: ImageButton = view.findViewById(R.id.editVoucherButton)
        val deleteButton: ImageButton = view.findViewById(R.id.deleteVoucherButton)
    }

    fun submitList(newItems: List<VoucherEntity>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_voucher, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val voucher = items[position]
        holder.codeText.text = voucher.code
        holder.descText.text = voucher.description
        val status = if (voucher.isActive) "Active" else "Inactive"
        val valueLabel = if (voucher.discountType == "PERCENT") {
            "${voucher.discountValue.toInt()}% off"
        } else {
            "${FormatUtils.formatPrice(voucher.discountValue)} off"
        }
        val minLabel = if (voucher.minSpend > 0.0) {
            " • Min ${FormatUtils.formatPrice(voucher.minSpend)}"
        } else {
            ""
        }
        holder.metaText.text = "$status • $valueLabel$minLabel"

        holder.editButton.setOnClickListener { onEditClick(voucher) }
        holder.deleteButton.setOnClickListener { onDeleteClick(voucher) }
    }

    override fun getItemCount() = items.size
}
