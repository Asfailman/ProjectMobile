package com.example.projectmobile.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "menu_items")
data class MenuItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val category: String,
    val price: Double,
    val isFeatured: Boolean = false,
    val isAvailable: Boolean = true,
    val isFavorite: Boolean = false,
    val imageKey: String = "dish",
    val imageUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "cart_items",
    foreignKeys = [
        ForeignKey(
            entity = MenuItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("productId")]
)
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val title: String,
    val unitPrice: Double,
    val category: String,
    val quantity: Int = 1,
    val mealType: String = "Ala Carte",
    val drinkChoice: String = "",
    val spiceLevel: String = "Original",
    val notes: String = ""
) {
    fun optionSummary(): String {
        val parts = mutableListOf<String>()
        if (mealType.isNotBlank() && mealType != "Ala Carte") parts.add(mealType)
        if (drinkChoice.isNotBlank()) parts.add(drinkChoice)
        if (spiceLevel.isNotBlank() && spiceLevel != "Original") parts.add(spiceLevel)
        if (notes.isNotBlank()) parts.add("Note: $notes")
        return parts.joinToString(" • ")
    }
}

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val orderId: String,
    val customerName: String,
    val customerEmail: String,
    val itemsSummary: String,
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val discountAmount: Double = 0.0,
    val voucherCode: String = "",
    val totalPrice: Double,
    val orderType: String = "Takeaway",
    val tableOrAddress: String = "",
    val paymentMethod: String = "Cash at Counter",
    val status: String = "Pending",
    val pointsAwarded: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "order_items",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["orderId"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("orderId")]
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: String,
    val productId: Long,
    val title: String,
    val quantity: Int,
    val lineTotal: Double,
    val unitPrice: Double = 0.0,
    val category: String = "Burgers",
    val mealType: String = "Ala Carte",
    val drinkChoice: String = "",
    val spiceLevel: String = "Original",
    val notes: String = ""
)

@Entity(
    tableName = "customers",
    indices = [Index(value = ["email"], unique = true)]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val email: String,
    val phone: String = "",
    val role: String = "Customer",
    val status: String = "Active",
    val loyaltyPoints: Int = 0,
    val registeredAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "vouchers")
data class VoucherEntity(
    @PrimaryKey val code: String,
    val description: String,
    val discountType: String = "FIXED", // "FIXED" or "PERCENT"
    val discountValue: Double,
    val minSpend: Double = 0.0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_places")
data class SavedPlaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerEmail: String,
    val label: String, // e.g. Home, Campus, Office
    val address: String,
    val isDefault: Boolean = false
)

@Entity(tableName = "point_transactions")
data class PointTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerEmail: String,
    val title: String,
    val pointsDelta: Int, // positive = earned, negative = redeemed
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reward_items")
data class RewardItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val pointsCost: Int,
    val rewardVoucherPrefix: String,
    val discountType: String = "FIXED",
    val discountValue: Double,
    val imageKey: String = "combo"
)

data class TopSellingItem(
    val title: String,
    val totalQty: Int,
    val totalRevenue: Double
)

data class StatusCount(
    val status: String,
    val count: Int
)

data class DashboardStats(
    val totalRevenue: Double,
    val totalOrders: Int,
    val pendingCount: Int,
    val preparingCount: Int,
    val readyCount: Int,
    val completedCount: Int,
    val cancelledCount: Int,
    val menuCount: Int,
    val availableMenuCount: Int,
    val customerCount: Int,
    val voucherCount: Int,
    val topSellingItems: List<TopSellingItem>
) {
    val activeQueueCount: Int
        get() = pendingCount + preparingCount + readyCount
}
