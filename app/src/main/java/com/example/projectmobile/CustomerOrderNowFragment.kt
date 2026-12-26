package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.QuickBiteRepository
import com.example.projectmobile.data.VoucherCalculator
import com.example.projectmobile.data.VoucherEntity
import com.example.projectmobile.data.VoucherValidationResult
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import kotlin.math.min

class CustomerOrderNowFragment : Fragment() {

    private lateinit var repository: QuickBiteRepository
    private lateinit var adapter: CartAdapter
    private lateinit var emptyLayout: View
    private lateinit var contentLayout: View
    private lateinit var locationLayout: TextInputLayout
    private lateinit var locationInput: TextInputEditText
    private lateinit var pickSavedPlaceBtn: Button
    private lateinit var voucherLayout: TextInputLayout
    private lateinit var voucherInput: TextInputEditText
    private lateinit var applyVoucherBtn: Button
    private lateinit var voucherStatusText: TextView
    private lateinit var redeemPointsSwitch: MaterialSwitch
    private lateinit var subtotalText: TextView
    private lateinit var deliveryText: TextView
    private lateinit var discountText: TextView
    private lateinit var totalText: TextView
    private lateinit var placeOrderBtn: Button

    private var currentOrderType = "Takeaway"
    private var currentPaymentMethod = "Cash at Counter"
    private var currentSubtotal = 0.0
    private var currentQty = 0
    private var appliedVoucher: VoucherEntity? = null
    private var appliedVoucherDiscount = 0.0
    private var availablePoints = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_customer_order_now, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repository = QuickBiteRepository(requireContext())

        emptyLayout = view.findViewById(R.id.orderNowEmptyLayout)
        contentLayout = view.findViewById(R.id.orderNowContent)
        locationLayout = view.findViewById(R.id.onLocationLayout)
        locationInput = view.findViewById(R.id.onLocationInput)
        pickSavedPlaceBtn = view.findViewById(R.id.onPickSavedPlaceBtn)
        voucherLayout = view.findViewById(R.id.onVoucherLayout)
        voucherInput = view.findViewById(R.id.onVoucherInput)
        applyVoucherBtn = view.findViewById(R.id.onApplyVoucherBtn)
        voucherStatusText = view.findViewById(R.id.onVoucherStatusText)
        redeemPointsSwitch = view.findViewById(R.id.onRedeemPointsSwitch)
        subtotalText = view.findViewById(R.id.onSubtotalText)
        deliveryText = view.findViewById(R.id.onDeliveryText)
        discountText = view.findViewById(R.id.onDiscountText)
        totalText = view.findViewById(R.id.onTotalText)
        placeOrderBtn = view.findViewById(R.id.onPlaceOrderBtn)

        view.findViewById<Button>(R.id.orderNowBrowseBtn).setOnClickListener {
            (activity as? CustomerHubActivity)?.openMenuTab()
        }

        val recycler = view.findViewById<RecyclerView>(R.id.orderNowRecyclerView)
        recycler.layoutManager = LinearLayoutManager(requireContext())
        adapter = CartAdapter(
            items = emptyList(),
            onQuantityChange = { item, newQty ->
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.updateCartQuantity(item, newQty)
                    reloadCart()
                }
            },
            onRemove = { item ->
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.removeCartItem(item.id)
                    reloadCart()
                }
            }
        )
        recycler.adapter = adapter

        view.findViewById<ChipGroup>(R.id.onOrderTypeChips).setOnCheckedStateChangeListener { _, ids ->
            when {
                ids.contains(R.id.onChipDineIn) -> {
                    currentOrderType = "Dine-In"
                    locationLayout.visibility = View.VISIBLE
                    locationLayout.hint = "Table number (optional)"
                    pickSavedPlaceBtn.visibility = View.GONE
                }
                ids.contains(R.id.onChipDelivery) -> {
                    currentOrderType = "Delivery"
                    locationLayout.visibility = View.VISIBLE
                    locationLayout.hint = "Delivery address"
                    pickSavedPlaceBtn.visibility = View.VISIBLE
                }
                else -> {
                    currentOrderType = "Takeaway"
                    locationLayout.visibility = View.GONE
                    pickSavedPlaceBtn.visibility = View.GONE
                }
            }
            updateTotalsUi()
        }

        pickSavedPlaceBtn.setOnClickListener {
            showSavedPlacesPicker()
        }

        view.findViewById<ChipGroup>(R.id.onPaymentChips).setOnCheckedStateChangeListener { _, ids ->
            currentPaymentMethod = when {
                ids.contains(R.id.onChipTng) -> "Touch 'n Go"
                ids.contains(R.id.onChipFpx) -> "FPX / Card"
                else -> "Cash at Counter"
            }
        }

        applyVoucherBtn.setOnClickListener {
            if (appliedVoucher != null) {
                appliedVoucher = null
                appliedVoucherDiscount = 0.0
                voucherInput.setText("")
                voucherStatusText.visibility = View.GONE
                applyVoucherBtn.text = "Apply"
                voucherLayout.error = null
                updateTotalsUi()
                return@setOnClickListener
            }

            val code = voucherInput.text?.toString().orEmpty()
            viewLifecycleOwner.lifecycleScope.launch {
                voucherLayout.error = null
                when (val result = repository.validateVoucher(code, currentSubtotal)) {
                    is VoucherValidationResult.Valid -> {
                        appliedVoucher = result.voucher
                        appliedVoucherDiscount = result.discountAmount
                        voucherStatusText.visibility = View.VISIBLE
                        voucherStatusText.text =
                            "Applied ${result.voucher.code}: -${FormatUtils.formatPrice(result.discountAmount)}"
                        applyVoucherBtn.text = "Remove"
                        updateTotalsUi()
                    }
                    is VoucherValidationResult.Invalid -> {
                        voucherLayout.error = result.message
                        voucherStatusText.visibility = View.GONE
                    }
                }
            }
        }

        redeemPointsSwitch.setOnCheckedChangeListener { _, _ -> updateTotalsUi() }

        placeOrderBtn.setOnClickListener { submitOrder() }
    }

    override fun onResume() {
        super.onResume()
        loadLoyaltyAndPrefs()
        reloadCart()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && isAdded) {
            loadLoyaltyAndPrefs()
            reloadCart()
        }
    }

    private fun loadLoyaltyAndPrefs() {
        val prefs = requireContext().getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("isGuest", false)) {
            redeemPointsSwitch.visibility = View.GONE
            return
        }
        val username = prefs.getString("Username", "Customer") ?: "Customer"
        val email = prefs.getString("Email", "").orEmpty()
        viewLifecycleOwner.lifecycleScope.launch {
            availablePoints = repository.getCustomerLoyaltyPoints(username, email)
            if (availablePoints >= CategoryVisuals.REDEEM_POINTS_COST) {
                redeemPointsSwitch.visibility = View.VISIBLE
                redeemPointsSwitch.text = "Use 100 pts (RM 5.00 off) • Balance: $availablePoints pts"
            } else {
                redeemPointsSwitch.visibility = View.GONE
                redeemPointsSwitch.isChecked = false
            }
        }
    }

    private fun showSavedPlacesPicker() {
        val prefs = requireContext().getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        val email = prefs.getString("Email", "").orEmpty()
        viewLifecycleOwner.lifecycleScope.launch {
            val places = repository.getSavedPlaces(email)
            if (places.isEmpty()) {
                QuickToast.show(
                    requireContext(),
                    "No saved places yet. Add one in My Account."
                )
                return@launch
            }
            val labels = places.map { "${it.label}: ${it.address}" }.toTypedArray()
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Choose saved place")
                .setItems(labels) { _, which ->
                    locationInput.setText(places[which].address)
                }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
        }
    }

    private fun reloadCart() {
        viewLifecycleOwner.lifecycleScope.launch {
            val items = repository.getCartItems()
            adapter.submitList(items)
            (activity as? CustomerHubActivity)?.refreshBagBadge()

            val isEmpty = items.isEmpty()
            emptyLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
            contentLayout.visibility = if (isEmpty) View.GONE else View.VISIBLE

            currentQty = items.sumOf { it.quantity }
            currentSubtotal = items.sumOf { it.unitPrice * it.quantity }

            val v = appliedVoucher
            if (v != null) {
                if (currentSubtotal < v.minSpend) {
                    appliedVoucher = null
                    appliedVoucherDiscount = 0.0
                    applyVoucherBtn.text = "Apply"
                    voucherStatusText.visibility = View.GONE
                } else {
                    appliedVoucherDiscount = VoucherCalculator.computeDiscount(v, currentSubtotal)
                    voucherStatusText.text =
                        "Applied ${v.code}: -${FormatUtils.formatPrice(appliedVoucherDiscount)}"
                }
            }
            updateTotalsUi()
        }
    }

    private fun updateTotalsUi() {
        val deliveryFee = if (currentOrderType == "Delivery") CategoryVisuals.DELIVERY_FEE_RM else 0.0
        val pointsDiscount = if (redeemPointsSwitch.isChecked && availablePoints >= CategoryVisuals.REDEEM_POINTS_COST) {
            CategoryVisuals.REDEEM_DISCOUNT_RM
        } else {
            0.0
        }
        val totalDiscount = min(appliedVoucherDiscount + pointsDiscount, currentSubtotal)
        val total = (currentSubtotal + deliveryFee - totalDiscount).coerceAtLeast(0.0)

        subtotalText.text = "Subtotal ($currentQty item(s)): ${FormatUtils.formatPrice(currentSubtotal)}"
        deliveryText.visibility = if (deliveryFee > 0.0) View.VISIBLE else View.GONE
        discountText.visibility = if (totalDiscount > 0.0) View.VISIBLE else View.GONE
        discountText.text = "Discount: -${FormatUtils.formatPrice(totalDiscount)}"
        totalText.text = "Total: ${FormatUtils.formatPrice(total)}"
        placeOrderBtn.text = "${getString(R.string.action_place_order)} • ${FormatUtils.formatPrice(total)}"
    }

    private fun submitOrder() {
        val prefs = requireContext().getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("isGuest", false)) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.guest_checkout_title)
                .setMessage(R.string.guest_checkout_message)
                .setPositiveButton(R.string.action_login) { _, _ ->
                    prefs.edit().putBoolean("isGuest", false).putBoolean("isLoggedIn", false).apply()
                    startActivity(Intent(requireContext(), MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    })
                }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
            return
        }

        val detail = locationInput.text?.toString()?.trim().orEmpty()
        if (currentOrderType == "Delivery" && detail.isEmpty()) {
            locationLayout.error = "Enter a delivery address"
            return
        }
        locationLayout.error = null

        val username = prefs.getString("Username", "Customer") ?: "Customer"
        val email = prefs.getString("Email", "").orEmpty()

        placeOrderBtn.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            val order = repository.placeOrder(
                customerName = username,
                customerEmail = email,
                orderType = currentOrderType,
                tableOrAddress = detail,
                paymentMethod = currentPaymentMethod,
                voucherCode = appliedVoucher?.code.orEmpty(),
                redeemLoyaltyPoints = redeemPointsSwitch.isChecked
            )
            placeOrderBtn.isEnabled = true
            if (order == null) {
                reloadCart()
                return@launch
            }
            appliedVoucher = null
            appliedVoucherDiscount = 0.0
            applyVoucherBtn.text = "Apply"
            voucherInput.setText("")
            voucherStatusText.visibility = View.GONE
            redeemPointsSwitch.isChecked = false
            QuickToast.show(
                requireContext(),
                "Order ${order.orderId} placed (${FormatUtils.formatPrice(order.totalPrice)})",
                QuickToast.Type.SUCCESS,
                longDuration = true
            )
            startActivity(Intent(requireContext(), CustomerOrdersActivity::class.java))
            reloadCart()
        }
    }
}
