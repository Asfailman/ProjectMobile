package com.example.projectmobile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.QuickBiteRepository
import com.example.projectmobile.data.VoucherEntity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

class AdminVouchersFragment : Fragment() {

    private lateinit var repository: QuickBiteRepository
    private lateinit var adapter: AdminVoucherAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyLayout: View

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_admin_vouchers, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = QuickBiteRepository(requireContext())

        recyclerView = view.findViewById(R.id.adminVouchersRecyclerView)
        emptyLayout = view.findViewById(R.id.adminVouchersEmptyLayout)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = AdminVoucherAdapter(
            items = emptyList(),
            onEditClick = { voucher -> showVoucherDialog(voucher) },
            onDeleteClick = { voucher -> confirmDelete(voucher) }
        )
        recyclerView.adapter = adapter

        view.findViewById<FloatingActionButton>(R.id.adminAddVoucherFab).setOnClickListener {
            showVoucherDialog(null)
        }

        loadVouchers()
    }

    private fun loadVouchers() {
        viewLifecycleOwner.lifecycleScope.launch {
            val vouchers = repository.getVouchers()
            adapter.submitList(vouchers)
            recyclerView.visibility = if (vouchers.isEmpty()) View.GONE else View.VISIBLE
            emptyLayout.visibility = if (vouchers.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun showVoucherDialog(existing: VoucherEntity?) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_voucher, null)
        val codeLayout = dialogView.findViewById<TextInputLayout>(R.id.voucherCodeLayout)
        val valueLayout = dialogView.findViewById<TextInputLayout>(R.id.voucherValueLayout)
        val codeInput = dialogView.findViewById<TextInputEditText>(R.id.voucherCodeInput)
        val descInput = dialogView.findViewById<TextInputEditText>(R.id.voucherDescInput)
        val typeDropdown = dialogView.findViewById<AutoCompleteTextView>(R.id.voucherTypeDropdown)
        val valueInput = dialogView.findViewById<TextInputEditText>(R.id.voucherValueInput)
        val minSpendInput = dialogView.findViewById<TextInputEditText>(R.id.voucherMinSpendInput)
        val activeSwitch = dialogView.findViewById<MaterialSwitch>(R.id.voucherActiveSwitch)

        val types = listOf("FIXED", "PERCENT")
        typeDropdown.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, types))
        typeDropdown.setText(existing?.discountType ?: "FIXED", false)

        if (existing != null) {
            codeInput.setText(existing.code)
            codeInput.isEnabled = false
            descInput.setText(existing.description)
            valueInput.setText(existing.discountValue.toString())
            minSpendInput.setText(existing.minSpend.toString())
            activeSwitch.isChecked = existing.isActive
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Add promo voucher" else "Edit ${existing.code}")
            .setView(dialogView)
            .setPositiveButton("Save voucher", null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                codeLayout.error = null
                valueLayout.error = null

                val code = codeInput.text?.toString()?.trim()?.uppercase().orEmpty()
                val desc = descInput.text?.toString()?.trim().orEmpty()
                val type = typeDropdown.text?.toString()?.trim().orEmpty().ifEmpty { "FIXED" }
                val value = valueInput.text?.toString()?.trim()?.toDoubleOrNull()
                val minSpend = minSpendInput.text?.toString()?.trim()?.toDoubleOrNull() ?: 0.0

                var hasError = false
                if (code.isEmpty()) {
                    codeLayout.error = "Enter a promo code"
                    hasError = true
                }
                if (value == null || value <= 0.0) {
                    valueLayout.error = "Enter a valid discount value"
                    hasError = true
                } else if (type == "PERCENT" && value > 100.0) {
                    valueLayout.error = "Percent cannot exceed 100"
                    hasError = true
                }
                if (hasError) return@setOnClickListener

                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val safeDesc = desc.ifEmpty {
                            if (type == "PERCENT") "${value!!.toInt()}% off order"
                            else "${FormatUtils.formatPrice(value!!)} off order"
                        }
                        if (existing == null) {
                            repository.insertVoucher(
                                VoucherEntity(
                                    code = code,
                                    description = safeDesc,
                                    discountType = type,
                                    discountValue = value!!,
                                    minSpend = minSpend,
                                    isActive = activeSwitch.isChecked
                                )
                            )
                            QuickToast.show(requireContext(), "Created voucher $code")
                        } else {
                            repository.updateVoucher(
                                existing.copy(
                                    description = safeDesc,
                                    discountType = type,
                                    discountValue = value!!,
                                    minSpend = minSpend,
                                    isActive = activeSwitch.isChecked
                                )
                            )
                            QuickToast.show(requireContext(), "Updated voucher ${existing.code}")
                        }
                        loadVouchers()
                        dialog.dismiss()
                    } catch (_: Exception) {
                        codeLayout.error = "Voucher code already exists"
                    }
                }
            }
        }
        dialog.show()
    }

    private fun confirmDelete(voucher: VoucherEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete ${voucher.code}?")
            .setMessage("Customers will no longer be able to apply this promo code.")
            .setPositiveButton(R.string.action_delete) { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.deleteVoucher(voucher)
                    QuickToast.show(requireContext(), "Deleted ${voucher.code}")
                    loadVouchers()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }
}
