package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.data.QuickBiteRepository
import com.example.projectmobile.data.VoucherEntity
import com.example.projectmobile.data.VoucherValidationResult
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import kotlin.math.min

class CartActivity : AppCompatActivity() {

    private lateinit var repository: QuickBiteRepository
    private lateinit var cartRecyclerView: RecyclerView
    private lateinit var checkoutContent: View
    private lateinit var checkoutFooter: View
    private lateinit var emptyStateLayout: View
    private lateinit var cartItemCountText: TextView
    private lateinit var cartSubtotalText: TextView
    private lateinit var deliveryFeeRow: View
    private lateinit var discountRow: View
    private lateinit var discountText: TextView
    private lateinit var cartTotalText: TextView
    private lateinit var paymentButton: Button
    private lateinit var orderTypeChips: ChipGroup
    private lateinit var tableOrAddressLayout: TextInputLayout
    private lateinit var tableOrAddressInput: TextInputEditText
    private lateinit var paymentMethodChips: ChipGroup
    private lateinit var voucherLayout: TextInputLayout
    private lateinit var voucherInput: TextInputEditText
    private lateinit var applyVoucherButton: Button
    private lateinit var voucherStatusText: TextView
    private lateinit var redeemPointsSwitch: MaterialSwitch
    private lateinit var adapter: CartAdapter

    private var currentOrderType = "Takeaway"
    private var currentPaymentMethod = "Cash at Counter"
    private var currentSubtotal = 0.0
    private var currentQty = 0
    private var appliedVoucher: VoucherEntity? = null
    private var appliedVoucherDiscount = 0.0
    private var availablePoints = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        repository = QuickBiteRepository(this)

        findViewById<ImageButton>(R.id.backButton).setOnClickListener { finish() }
        findViewById<Button>(R.id.browseMenuButton).setOnClickListener { finish() }

        cartRecyclerView = findViewById(R.id.cartRecyclerView)
        checkoutContent = findViewById(R.id.checkoutContent)
        checkoutFooter = findViewById(R.id.checkoutFooter)
        emptyStateLayout = findViewById(R.id.emptyStateLayout)
        cartItemCountText = findViewById(R.id.cartItemCountText)
        cartSubtotalText = findViewById(R.id.cartSubtotalText)
        deliveryFeeRow = findViewById(R.id.deliveryFeeRow)
        discountRow = findViewById(R.id.discountRow)
        discountText = findViewById(R.id.discountText)
        cartTotalText = findViewById(R.id.cartTotalText)
        paymentButton = findViewById(R.id.paymentButton)
        orderTypeChips = findViewById(R.id.orderTypeChips)
        tableOrAddressLayout = findViewById(R.id.tableOrAddressLayout)
        tableOrAddressInput = findViewById(R.id.tableOrAddressInput)
        paymentMethodChips = findViewById(R.id.paymentMethodChips)
        voucherLayout = findViewById(R.id.voucherLayout)
        voucherInput = findViewById(R.id.voucherInput)
        applyVoucherButton = findViewById(R.id.applyVoucherButton)
        voucherStatusText = findViewById(R.id.voucherStatusText)
        redeemPointsSwitch = findViewById(R.id.redeemPointsSwitch)

        cartRecyclerView.layoutManager = LinearLayoutManager(this)
        adapter = CartAdapter(
            items = emptyList(),
            onQuantityChange = { item, newQty ->
                lifecycleScope.launch {
                    repository.updateCartQuantity(item, newQty)
                    reloadCart()
                }
            },
            onRemove = { item ->
                lifecycleScope.launch {
                    repository.removeCartItem(item.id)
                    reloadCart()
                }
            }
        )
        cartRecyclerView.adapter = adapter

        orderTypeChips.setOnCheckedStateChangeListener { _, checkedIds ->
            when {
                checkedIds.contains(R.id.chipDineIn) -> {
                    currentOrderType = "Dine-In"
                    tableOrAddressLayout.visibility = View.VISIBLE
                    tableOrAddressLayout.hint = "Table number (optional)"
                }
                checkedIds.contains(R.id.chipDelivery) -> {
                    currentOrderType = "Delivery"
                    tableOrAddressLayout.visibility = View.VISIBLE
                    tableOrAddressLayout.hint = "Delivery address"
                }
                else -> {
                    currentOrderType = "Takeaway"
                    tableOrAddressLayout.visibility = View.GONE
                }
            }
            updateTotalsUi()
        }

        paymentMethodChips.setOnCheckedStateChangeListener { _, checkedIds ->
            currentPaymentMethod = when {
                checkedIds.contains(R.id.chipTng) -> "Touch 'n Go"
                checkedIds.contains(R.id.chipFpx) -> "FPX / Card"
                else -> "Cash at Counter"
            }
        }

        applyVoucherButton.setOnClickListener {
            if (appliedVoucher != null) {
                appliedVoucher = null
                appliedVoucherDiscount = 0.0
                voucherInput.setText("")
                voucherStatusText.visibility = View.GONE
                applyVoucherButton.text = "Apply"
                voucherLayout.error = null
                updateTotalsUi()
                return@setOnClickListener
            }

            val code = voucherInput.text?.toString().orEmpty()
            lifecycleScope.launch {
                voucherLayout.error = null
                when (val result = repository.validateVoucher(code, currentSubtotal)) {
                    is VoucherValidationResult.Valid -> {
                        appliedVoucher = result.voucher
                        appliedVoucherDiscount = result.discountAmount
                        voucherStatusText.visibility = View.VISIBLE
                        voucherStatusText.text =
                            "Applied ${result.voucher.code}: -${FormatUtils.formatPrice(result.discountAmount)}"
                        applyVoucherButton.text = "Remove"
                        updateTotalsUi()
                    }
                    is VoucherValidationResult.Invalid -> {
                        voucherLayout.error = result.message
                        voucherStatusText.visibility = View.GONE
                    }
                }
            }
        }

        redeemPointsSwitch.setOnCheckedChangeListener { _, _ ->
            updateTotalsUi()
        }

        paymentButton.setOnClickListener {
            val sharedPreferences = getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
            val isGuest = sharedPreferences.getBoolean("isGuest", false)

            if (isGuest) {
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.guest_checkout_title)
                    .setMessage(R.string.guest_checkout_message)
                    .setPositiveButton(R.string.action_login) { _, _ ->
                        sharedPreferences.edit()
                            .putBoolean("isGuest", false)
                            .putBoolean("isLoggedIn", false)
                            .apply()
                        val intent = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                        startActivity(intent)
                        finish()
                    }
                    .setNegativeButton(R.string.action_cancel, null)
                    .show()
                return@setOnClickListener
            }

            val detail = tableOrAddressInput.text?.toString()?.trim().orEmpty()
            if (currentOrderType == "Delivery" && detail.isEmpty()) {
                tableOrAddressLayout.error = "Enter a delivery address"
                return@setOnClickListener
            }
            tableOrAddressLayout.error = null

            val username = sharedPreferences.getString("Username", "Customer") ?: "Customer"
            val email = sharedPreferences.getString("Email", "").orEmpty()

            paymentButton.isEnabled = false
            lifecycleScope.launch {
                val order = repository.placeOrder(
                    customerName = username,
                    customerEmail = email,
                    orderType = currentOrderType,
                    tableOrAddress = detail,
                    paymentMethod = currentPaymentMethod,
                    voucherCode = appliedVoucher?.code.orEmpty(),
                    redeemLoyaltyPoints = redeemPointsSwitch.isChecked
                )
                if (order == null) {
                    reloadCart()
                    return@launch
                }
                QuickToast.show(
                    this@CartActivity,
                    "Order ${order.orderId} placed (${FormatUtils.formatPrice(order.totalPrice)}).",
                    QuickToast.Type.SUCCESS,
                    longDuration = true
                )
                startActivity(Intent(this@CartActivity, CustomerOrdersActivity::class.java))
                finish()
            }
        }

        loadLoyaltyPoints()
        reloadCart()
    }

    private fun loadLoyaltyPoints() {
        val prefs = getSharedPreferences("LoginPrefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("isGuest", false)) return
        val username = prefs.getString("Username", "Customer") ?: "Customer"
        val email = prefs.getString("Email", "").orEmpty()
        lifecycleScope.launch {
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

    private fun reloadCart() {
        lifecycleScope.launch {
            val items = repository.getCartItems()
            adapter.submitList(items)

            val isEmpty = items.isEmpty()
            checkoutContent.visibility = if (isEmpty) View.GONE else View.VISIBLE
            checkoutFooter.visibility = if (isEmpty) View.GONE else View.VISIBLE
            emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE

            currentQty = items.sumOf { it.quantity }
            currentSubtotal = items.sumOf { it.unitPrice * it.quantity }

            // Re-validate applied voucher if subtotal dropped
            val voucher = appliedVoucher
            if (voucher != null) {
                if (currentSubtotal < voucher.minSpend) {
                    appliedVoucher = null
                    appliedVoucherDiscount = 0.0
                    applyVoucherButton.text = "Apply"
                    voucherStatusText.visibility = View.GONE
                    voucherLayout.error = "Minimum spend is ${FormatUtils.formatPrice(voucher.minSpend)}"
                } else {
                    appliedVoucherDiscount =
                        com.example.projectmobile.data.VoucherCalculator.computeDiscount(voucher, currentSubtotal)
                    voucherStatusText.text =
                        "Applied ${voucher.code}: -${FormatUtils.formatPrice(appliedVoucherDiscount)}"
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

        cartItemCountText.text = if (currentQty == 1) "Subtotal (1 item)" else "Subtotal ($currentQty items)"
        cartSubtotalText.text = FormatUtils.formatPrice(currentSubtotal)

        deliveryFeeRow.visibility = if (deliveryFee > 0.0) View.VISIBLE else View.GONE
        discountRow.visibility = if (totalDiscount > 0.0) View.VISIBLE else View.GONE
        discountText.text = "-${FormatUtils.formatPrice(totalDiscount)}"
        cartTotalText.text = FormatUtils.formatPrice(total)
        paymentButton.isEnabled = currentQty > 0
        paymentButton.text = "${getString(R.string.action_place_order)} • ${FormatUtils.formatPrice(total)}"
    }
}
