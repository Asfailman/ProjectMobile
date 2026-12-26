package com.example.projectmobile.data

import android.content.Context
import com.example.projectmobile.CategoryVisuals
import com.example.projectmobile.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.floor
import kotlin.math.min

sealed class VoucherValidationResult {
    data class Valid(val voucher: VoucherEntity, val discountAmount: Double) : VoucherValidationResult()
    data class Invalid(val message: String) : VoucherValidationResult()
}

object VoucherCalculator {
    fun computeDiscount(voucher: VoucherEntity, subtotal: Double): Double {
        if (!voucher.isActive || subtotal <= 0.0 || subtotal < voucher.minSpend) return 0.0
        val raw = if (voucher.discountType == "PERCENT") {
            subtotal * (voucher.discountValue / 100.0)
        } else {
            voucher.discountValue
        }
        return min(raw, subtotal)
    }

    fun earnedPoints(totalPaidRm: Double): Int {
        if (totalPaidRm <= 0.0) return 0
        return floor(totalPaidRm * CategoryVisuals.POINTS_PER_RM).toInt()
    }
}

class QuickBiteRepository(context: Context) {

    private val db = QuickBiteDatabase.getInstance(context)
    private val menuDao = db.menuDao()
    private val cartDao = db.cartDao()
    private val orderDao = db.orderDao()
    private val customerDao = db.customerDao()
    private val voucherDao = db.voucherDao()
    private val savedPlaceDao = db.savedPlaceDao()
    private val pointTxDao = db.pointTransactionDao()
    private val rewardDao = db.rewardItemDao()

    private suspend fun ensureSeeded() {
        if (isSeeded) return
        seedLock.withLock {
            if (isSeeded) return
            if (menuDao.countAll() == 0) {
                menuDao.insertAll(QuickBiteDatabase.starterMenu())
            }
            if (voucherDao.getAll().isEmpty()) {
                voucherDao.insertAll(QuickBiteDatabase.starterVouchers())
            }
            if (rewardDao.getAll().isEmpty()) {
                rewardDao.insertAll(QuickBiteDatabase.starterRewards())
            }
            isSeeded = true
        }
    }

    // ---- Menu ----

    suspend fun getMenuItems(
        category: String? = null,
        query: String? = null
    ): List<MenuItemEntity> = withContext(Dispatchers.IO) {
        ensureSeeded()
        val favoritesOnly = category == CategoryVisuals.FAVORITES
        val cleanCategory = category?.takeIf {
            it.isNotBlank() && it != CategoryVisuals.ALL && it != CategoryVisuals.FAVORITES
        }
        val cleanQuery = query?.trim()?.takeIf { it.isNotEmpty() }
        menuDao.search(cleanCategory, favoritesOnly, cleanQuery)
    }

    suspend fun getFeaturedItems(): List<MenuItemEntity> = withContext(Dispatchers.IO) {
        ensureSeeded()
        menuDao.getFeatured()
    }

    suspend fun toggleFavorite(item: MenuItemEntity): Boolean = withContext(Dispatchers.IO) {
        val next = !item.isFavorite
        menuDao.setFavorite(item.id, next)
        next
    }

    suspend fun insertMenuItem(item: MenuItemEntity): Long = withContext(Dispatchers.IO) {
        ensureSeeded()
        menuDao.insert(item)
    }

    suspend fun updateMenuItem(item: MenuItemEntity) = withContext(Dispatchers.IO) {
        menuDao.update(item)
    }

    suspend fun deleteMenuItem(item: MenuItemEntity) = withContext(Dispatchers.IO) {
        menuDao.delete(item)
    }

    // ---- Cart ----

    suspend fun getCartItems(): List<CartItemEntity> = withContext(Dispatchers.IO) {
        cartDao.getAll()
    }

    suspend fun addToCart(
        product: MenuItemEntity,
        quantity: Int = 1,
        mealType: String = "Ala Carte",
        drinkChoice: String = "",
        spiceLevel: String = "Original",
        notes: String = "",
        unitPriceOverride: Double? = null
    ) = withContext(Dispatchers.IO) {
        val safeQty = quantity.coerceAtLeast(1)
        val cleanNotes = notes.trim()
        val unitPrice = unitPriceOverride ?: product.price
        val existing = cartDao.findMatching(
            productId = product.id,
            mealType = mealType,
            drinkChoice = drinkChoice,
            spiceLevel = spiceLevel,
            notes = cleanNotes
        )
        if (existing != null) {
            cartDao.update(
                existing.copy(
                    title = product.title,
                    unitPrice = unitPrice,
                    category = product.category,
                    quantity = existing.quantity + safeQty
                )
            )
        } else {
            cartDao.insert(
                CartItemEntity(
                    productId = product.id,
                    title = product.title,
                    unitPrice = unitPrice,
                    category = product.category,
                    quantity = safeQty,
                    mealType = mealType,
                    drinkChoice = drinkChoice,
                    spiceLevel = spiceLevel,
                    notes = cleanNotes
                )
            )
        }
    }

    suspend fun updateCartQuantity(item: CartItemEntity, newQuantity: Int) = withContext(Dispatchers.IO) {
        if (newQuantity <= 0) {
            cartDao.deleteById(item.id)
        } else {
            cartDao.update(item.copy(quantity = newQuantity))
        }
    }

    suspend fun removeCartItem(cartItemId: Long) = withContext(Dispatchers.IO) {
        cartDao.deleteById(cartItemId)
    }

    suspend fun clearCart() = withContext(Dispatchers.IO) {
        cartDao.clear()
    }

    suspend fun getCartSummary(): Pair<Int, Double> = withContext(Dispatchers.IO) {
        cartDao.totalQuantity() to cartDao.totalPrice()
    }

    // ---- Orders & Checkout ----

    suspend fun placeOrder(
        customerName: String,
        customerEmail: String,
        orderType: String = "Takeaway",
        tableOrAddress: String = "",
        paymentMethod: String = "Cash at Counter",
        voucherCode: String = "",
        redeemLoyaltyPoints: Boolean = false
    ): OrderEntity? = withContext(Dispatchers.IO) {
        ensureSeeded()
        val cartItems = cartDao.getAll()
        if (cartItems.isEmpty()) return@withContext null

        val subtotal = cartItems.sumOf { it.unitPrice * it.quantity }
        val deliveryFee = if (orderType == "Delivery") CategoryVisuals.DELIVERY_FEE_RM else 0.0

        var appliedVoucherCode = ""
        var discount = 0.0
        if (voucherCode.isNotBlank()) {
            val voucher = voucherDao.getByCode(voucherCode.trim())
            if (voucher != null && voucher.isActive && subtotal >= voucher.minSpend) {
                discount += VoucherCalculator.computeDiscount(voucher, subtotal)
                appliedVoucherCode = voucher.code
            }
        }

        if (redeemLoyaltyPoints) {
            val customer = findCustomer(customerName, customerEmail)
            if (customer != null && customer.loyaltyPoints >= CategoryVisuals.REDEEM_POINTS_COST) {
                discount += CategoryVisuals.REDEEM_DISCOUNT_RM
                customerDao.adjustLoyaltyPoints(customer.id, -CategoryVisuals.REDEEM_POINTS_COST)
                pointTxDao.insert(
                    PointTransactionEntity(
                        customerEmail = customer.email,
                        title = "Redeemed at checkout (RM 5.00 off)",
                        pointsDelta = -CategoryVisuals.REDEEM_POINTS_COST
                    )
                )
                appliedVoucherCode = if (appliedVoucherCode.isBlank()) {
                    "POINTS-100"
                } else {
                    "$appliedVoucherCode + POINTS"
                }
            }
        }

        val finalDiscount = min(discount, subtotal)
        val total = (subtotal + deliveryFee - finalDiscount).coerceAtLeast(0.0)

        val orderId = "QB-" + UUID.randomUUID().toString().substring(0, 6).uppercase()
        val summary = cartItems.joinToString("\n") { item ->
            val opts = item.optionSummary()
            if (opts.isBlank()) "${item.quantity}x ${item.title}"
            else "${item.quantity}x ${item.title} ($opts)"
        }

        val order = OrderEntity(
            orderId = orderId,
            customerName = customerName,
            customerEmail = customerEmail,
            itemsSummary = summary,
            subtotal = subtotal,
            deliveryFee = deliveryFee,
            discountAmount = finalDiscount,
            voucherCode = appliedVoucherCode,
            totalPrice = total,
            orderType = orderType,
            tableOrAddress = tableOrAddress.trim(),
            paymentMethod = paymentMethod,
            status = "Pending",
            pointsAwarded = false,
            createdAt = System.currentTimeMillis()
        )
        val orderItems = cartItems.map {
            OrderItemEntity(
                orderId = orderId,
                productId = it.productId,
                title = it.title,
                quantity = it.quantity,
                lineTotal = it.unitPrice * it.quantity,
                unitPrice = it.unitPrice,
                category = it.category,
                mealType = it.mealType,
                drinkChoice = it.drinkChoice,
                spiceLevel = it.spiceLevel,
                notes = it.notes
            )
        }
        orderDao.insertOrder(order)
        orderDao.insertOrderItems(orderItems)
        cartDao.clear()
        order
    }

    suspend fun reorder(orderId: String): Int = withContext(Dispatchers.IO) {
        val items = orderDao.getOrderItems(orderId)
        var addedCount = 0
        for (oi in items) {
            val menuItem = menuDao.getById(oi.productId) ?: continue
            if (!menuItem.isAvailable) continue
            addToCart(
                product = menuItem,
                quantity = oi.quantity,
                mealType = oi.mealType,
                drinkChoice = oi.drinkChoice,
                spiceLevel = oi.spiceLevel,
                notes = oi.notes,
                unitPriceOverride = if (oi.unitPrice > 0.0) oi.unitPrice else menuItem.price
            )
            addedCount += oi.quantity
        }
        addedCount
    }

    suspend fun getAllOrders(statusFilter: String? = null): List<OrderEntity> = withContext(Dispatchers.IO) {
        if (statusFilter.isNullOrBlank() || statusFilter == "All") {
            orderDao.getAll()
        } else {
            orderDao.getByStatus(statusFilter)
        }
    }

    suspend fun getOrdersForCustomer(
        username: String,
        email: String
    ): List<OrderEntity> = withContext(Dispatchers.IO) {
        orderDao.getForCustomer(username, email)
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: String) = withContext(Dispatchers.IO) {
        val existing = orderDao.getById(orderId) ?: return@withContext
        orderDao.updateStatus(orderId, newStatus)
        if (newStatus == "Completed" && !existing.pointsAwarded) {
            val customer = findCustomer(existing.customerName, existing.customerEmail)
            if (customer != null) {
                val pts = VoucherCalculator.earnedPoints(existing.totalPrice)
                if (pts > 0) {
                    customerDao.adjustLoyaltyPoints(customer.id, pts)
                    pointTxDao.insert(
                        PointTransactionEntity(
                            customerEmail = customer.email,
                            title = "Completed order #${existing.orderId}",
                            pointsDelta = pts
                        )
                    )
                }
            }
            orderDao.markPointsAwarded(orderId)
        }
    }

    suspend fun deleteOrder(orderId: String) = withContext(Dispatchers.IO) {
        orderDao.deleteById(orderId)
    }

    suspend fun getDashboardStats(): DashboardStats = withContext(Dispatchers.IO) {
        ensureSeeded()
        val countsByStatus = orderDao.countByStatus().associate { it.status to it.count }
        DashboardStats(
            totalRevenue = orderDao.totalRevenue(),
            totalOrders = orderDao.countAll(),
            pendingCount = countsByStatus["Pending"] ?: 0,
            preparingCount = countsByStatus["Preparing"] ?: 0,
            readyCount = countsByStatus["Ready"] ?: 0,
            completedCount = countsByStatus["Completed"] ?: 0,
            cancelledCount = countsByStatus["Cancelled"] ?: 0,
            menuCount = menuDao.countAll(),
            availableMenuCount = menuDao.countAvailable(),
            customerCount = customerDao.countAll(),
            voucherCount = voucherDao.countActive(),
            topSellingItems = orderDao.topSellingItems()
        )
    }

    // ---- Customers & Loyalty ----

    private suspend fun findCustomer(username: String, email: String): CustomerEntity? {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isNotEmpty()) {
            customerDao.getByEmail(cleanEmail)?.let { return it }
        }
        val cleanName = username.trim()
        if (cleanName.isNotEmpty()) {
            return customerDao.getByUsername(cleanName)
        }
        return null
    }

    suspend fun getCustomerLoyaltyPoints(username: String, email: String): Int =
        withContext(Dispatchers.IO) {
            findCustomer(username, email)?.loyaltyPoints ?: 0
        }

    suspend fun getCustomers(query: String? = null): List<CustomerEntity> = withContext(Dispatchers.IO) {
        val cleanQuery = query?.trim()?.takeIf { it.isNotEmpty() }
        customerDao.search(cleanQuery)
    }

    suspend fun syncCustomer(username: String, email: String, role: String) = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isEmpty()) return@withContext
        val existing = customerDao.getByEmail(cleanEmail)
        if (existing == null) {
            customerDao.insert(
                CustomerEntity(
                    username = username.trim(),
                    email = cleanEmail,
                    role = role,
                    status = "Active"
                )
            )
        } else if (existing.username != username.trim() || existing.role != role) {
            customerDao.update(existing.copy(username = username.trim(), role = role))
        }
    }

    suspend fun insertCustomer(customer: CustomerEntity): Long = withContext(Dispatchers.IO) {
        customerDao.insert(customer.copy(email = customer.email.trim().lowercase()))
    }

    suspend fun updateCustomer(customer: CustomerEntity) = withContext(Dispatchers.IO) {
        customerDao.update(customer.copy(email = customer.email.trim().lowercase()))
    }

    suspend fun deleteCustomer(customer: CustomerEntity) = withContext(Dispatchers.IO) {
        customerDao.delete(customer)
    }

    // ---- Vouchers ----

    suspend fun getVouchers(): List<VoucherEntity> = withContext(Dispatchers.IO) {
        ensureSeeded()
        voucherDao.getAll()
    }

    suspend fun validateVoucher(code: String, subtotal: Double): VoucherValidationResult =
        withContext(Dispatchers.IO) {
            ensureSeeded()
            val cleanCode = code.trim().uppercase()
            if (cleanCode.isEmpty()) {
                return@withContext VoucherValidationResult.Invalid("Enter a promo code")
            }
            val voucher = voucherDao.getByCode(cleanCode)
                ?: return@withContext VoucherValidationResult.Invalid("Promo code '$cleanCode' not found")
            if (!voucher.isActive) {
                return@withContext VoucherValidationResult.Invalid("Promo code '$cleanCode' is inactive")
            }
            if (subtotal < voucher.minSpend) {
                return@withContext VoucherValidationResult.Invalid(
                    "Minimum spend is ${FormatUtils.formatPrice(voucher.minSpend)}"
                )
            }
            val discount = VoucherCalculator.computeDiscount(voucher, subtotal)
            VoucherValidationResult.Valid(voucher, discount)
        }

    suspend fun insertVoucher(voucher: VoucherEntity) = withContext(Dispatchers.IO) {
        voucherDao.insert(voucher.copy(code = voucher.code.trim().uppercase()))
    }

    suspend fun updateVoucher(voucher: VoucherEntity) = withContext(Dispatchers.IO) {
        voucherDao.update(voucher.copy(code = voucher.code.trim().uppercase()))
    }

    suspend fun deleteVoucher(voucher: VoucherEntity) = withContext(Dispatchers.IO) {
        voucherDao.delete(voucher)
    }

    // ---- Saved Places ----

    suspend fun getSavedPlaces(email: String): List<SavedPlaceEntity> = withContext(Dispatchers.IO) {
        if (email.isBlank()) return@withContext emptyList()
        savedPlaceDao.getForCustomer(email.trim().lowercase())
    }

    suspend fun insertSavedPlace(place: SavedPlaceEntity): Long = withContext(Dispatchers.IO) {
        val cleanEmail = place.customerEmail.trim().lowercase()
        if (place.isDefault) savedPlaceDao.clearDefault(cleanEmail)
        savedPlaceDao.insert(place.copy(customerEmail = cleanEmail))
    }

    suspend fun updateSavedPlace(place: SavedPlaceEntity) = withContext(Dispatchers.IO) {
        val cleanEmail = place.customerEmail.trim().lowercase()
        if (place.isDefault) savedPlaceDao.clearDefault(cleanEmail)
        savedPlaceDao.update(place.copy(customerEmail = cleanEmail))
    }

    suspend fun deleteSavedPlace(place: SavedPlaceEntity) = withContext(Dispatchers.IO) {
        savedPlaceDao.delete(place)
    }

    // ---- Rewards & Point History ----

    suspend fun getRewardItems(): List<RewardItemEntity> = withContext(Dispatchers.IO) {
        ensureSeeded()
        rewardDao.getAll()
    }

    suspend fun getPointTransactions(email: String): List<PointTransactionEntity> =
        withContext(Dispatchers.IO) {
            if (email.isBlank()) return@withContext emptyList()
            pointTxDao.getForCustomer(email.trim().lowercase())
        }

    suspend fun redeemReward(
        username: String,
        email: String,
        reward: RewardItemEntity
    ): Result<VoucherEntity> = withContext(Dispatchers.IO) {
        ensureSeeded()
        val customer = findCustomer(username, email)
            ?: return@withContext Result.failure(IllegalStateException("Sign in to redeem rewards."))
        if (customer.loyaltyPoints < reward.pointsCost) {
            return@withContext Result.failure(
                IllegalStateException("Need ${reward.pointsCost} pts (you have ${customer.loyaltyPoints} pts).")
            )
        }
        val code = "${reward.rewardVoucherPrefix}${UUID.randomUUID().toString().substring(0, 4).uppercase()}"
        val voucher = VoucherEntity(
            code = code,
            description = "Reward: ${reward.title}",
            discountType = reward.discountType,
            discountValue = reward.discountValue,
            minSpend = 0.0,
            isActive = true
        )
        customerDao.adjustLoyaltyPoints(customer.id, -reward.pointsCost)
        pointTxDao.insert(
            PointTransactionEntity(
                customerEmail = customer.email,
                title = "Redeemed: ${reward.title} ($code)",
                pointsDelta = -reward.pointsCost
            )
        )
        voucherDao.insert(voucher)
        Result.success(voucher)
    }

    suspend fun getCustomerByEmailOrName(username: String, email: String): CustomerEntity? =
        withContext(Dispatchers.IO) {
            findCustomer(username, email)
        }

    suspend fun getLatestActiveOrder(username: String, email: String): OrderEntity? =
        withContext(Dispatchers.IO) {
            orderDao.getForCustomer(username, email)
                .firstOrNull { it.status == "Pending" || it.status == "Preparing" || it.status == "Ready" }
        }

    companion object {
        private val seedLock = Mutex()
        @Volatile
        private var isSeeded = false
    }
}
