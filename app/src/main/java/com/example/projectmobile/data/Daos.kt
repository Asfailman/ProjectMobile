package com.example.projectmobile.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface MenuDao {

    @Query("SELECT * FROM menu_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MenuItemEntity?

    @Query("SELECT * FROM menu_items ORDER BY isFeatured DESC, category ASC, title ASC")
    suspend fun getAll(): List<MenuItemEntity>

    @Query(
        """
        SELECT * FROM menu_items
        WHERE (:category IS NULL OR category = :category)
          AND (:favoritesOnly = 0 OR isFavorite = 1)
          AND (:search IS NULL OR title LIKE '%' || :search || '%' OR description LIKE '%' || :search || '%')
        ORDER BY isFeatured DESC, category ASC, title ASC
        """
    )
    suspend fun search(category: String?, favoritesOnly: Boolean, search: String?): List<MenuItemEntity>

    @Query("SELECT * FROM menu_items WHERE isFeatured = 1 AND isAvailable = 1 ORDER BY id ASC LIMIT 3")
    suspend fun getFeatured(): List<MenuItemEntity>

    @Query("UPDATE menu_items SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query("SELECT COUNT(*) FROM menu_items")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(*) FROM menu_items WHERE isAvailable = 1")
    suspend fun countAvailable(): Int

    @Insert
    suspend fun insert(item: MenuItemEntity): Long

    @Insert
    suspend fun insertAll(items: List<MenuItemEntity>)

    @Update
    suspend fun update(item: MenuItemEntity)

    @Delete
    suspend fun delete(item: MenuItemEntity)
}

@Dao
interface CartDao {

    @Query("SELECT * FROM cart_items ORDER BY id ASC")
    suspend fun getAll(): List<CartItemEntity>

    @Query(
        """
        SELECT * FROM cart_items
        WHERE productId = :productId
          AND mealType = :mealType
          AND drinkChoice = :drinkChoice
          AND spiceLevel = :spiceLevel
          AND notes = :notes
        LIMIT 1
        """
    )
    suspend fun findMatching(
        productId: Long,
        mealType: String,
        drinkChoice: String,
        spiceLevel: String,
        notes: String
    ): CartItemEntity?

    @Query("SELECT COALESCE(SUM(quantity), 0) FROM cart_items")
    suspend fun totalQuantity(): Int

    @Query("SELECT COALESCE(SUM(unitPrice * quantity), 0.0) FROM cart_items")
    suspend fun totalPrice(): Double

    @Insert
    suspend fun insert(item: CartItemEntity): Long

    @Update
    suspend fun update(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE id = :cartItemId")
    suspend fun deleteById(cartItemId: Long)

    @Query("DELETE FROM cart_items")
    suspend fun clear()
}

@Dao
interface OrderDao {

    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    suspend fun getAll(): List<OrderEntity>

    @Query("SELECT * FROM orders WHERE orderId = :orderId LIMIT 1")
    suspend fun getById(orderId: String): OrderEntity?

    @Query("SELECT * FROM orders WHERE status = :status ORDER BY createdAt DESC")
    suspend fun getByStatus(status: String): List<OrderEntity>

    @Query("SELECT * FROM order_items WHERE orderId = :orderId ORDER BY id ASC")
    suspend fun getOrderItems(orderId: String): List<OrderItemEntity>

    @Query(
        """
        SELECT * FROM orders
        WHERE (LOWER(customerEmail) = LOWER(:email) AND :email != '')
           OR LOWER(customerName) = LOWER(:username)
        ORDER BY createdAt DESC
        """
    )
    suspend fun getForCustomer(username: String, email: String): List<OrderEntity>

    @Insert
    suspend fun insertOrder(order: OrderEntity)

    @Insert
    suspend fun insertOrderItems(items: List<OrderItemEntity>)

    @Query("UPDATE orders SET status = :newStatus WHERE orderId = :orderId")
    suspend fun updateStatus(orderId: String, newStatus: String)

    @Query("UPDATE orders SET pointsAwarded = 1 WHERE orderId = :orderId")
    suspend fun markPointsAwarded(orderId: String)

    @Query("DELETE FROM orders WHERE orderId = :orderId")
    suspend fun deleteById(orderId: String)

    @Query("SELECT COALESCE(SUM(totalPrice), 0.0) FROM orders WHERE status != 'Cancelled'")
    suspend fun totalRevenue(): Double

    @Query("SELECT COUNT(*) FROM orders")
    suspend fun countAll(): Int

    @Query("SELECT status, COUNT(*) as count FROM orders GROUP BY status")
    suspend fun countByStatus(): List<StatusCount>

    @Query(
        """
        SELECT oi.title AS title,
               SUM(oi.quantity) AS totalQty,
               SUM(oi.lineTotal) AS totalRevenue
        FROM order_items oi
        INNER JOIN orders o ON o.orderId = oi.orderId
        WHERE o.status != 'Cancelled'
        GROUP BY oi.title
        ORDER BY totalQty DESC, totalRevenue DESC
        LIMIT 5
        """
    )
    suspend fun topSellingItems(): List<TopSellingItem>
}

@Dao
interface CustomerDao {

    @Query(
        """
        SELECT * FROM customers
        WHERE (:search IS NULL OR username LIKE '%' || :search || '%' OR email LIKE '%' || :search || '%')
        ORDER BY registeredAt DESC
        """
    )
    suspend fun search(search: String?): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getByEmail(email: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getByUsername(username: String): CustomerEntity?

    @Query("SELECT COUNT(*) FROM customers")
    suspend fun countAll(): Int

    @Query("UPDATE customers SET loyaltyPoints = MAX(0, loyaltyPoints + :delta) WHERE id = :customerId")
    suspend fun adjustLoyaltyPoints(customerId: Long, delta: Int)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(customer: CustomerEntity): Long

    @Update
    suspend fun update(customer: CustomerEntity)

    @Delete
    suspend fun delete(customer: CustomerEntity)
}

@Dao
interface VoucherDao {

    @Query("SELECT * FROM vouchers ORDER BY isActive DESC, createdAt DESC")
    suspend fun getAll(): List<VoucherEntity>

    @Query("SELECT * FROM vouchers WHERE UPPER(code) = UPPER(:code) LIMIT 1")
    suspend fun getByCode(code: String): VoucherEntity?

    @Query("SELECT COUNT(*) FROM vouchers WHERE isActive = 1")
    suspend fun countActive(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(voucher: VoucherEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(vouchers: List<VoucherEntity>)

    @Update
    suspend fun update(voucher: VoucherEntity)

    @Delete
    suspend fun delete(voucher: VoucherEntity)
}

@Dao
interface SavedPlaceDao {

    @Query("SELECT * FROM saved_places WHERE LOWER(customerEmail) = LOWER(:email) ORDER BY isDefault DESC, id DESC")
    suspend fun getForCustomer(email: String): List<SavedPlaceEntity>

    @Query("UPDATE saved_places SET isDefault = 0 WHERE LOWER(customerEmail) = LOWER(:email)")
    suspend fun clearDefault(email: String)

    @Insert
    suspend fun insert(place: SavedPlaceEntity): Long

    @Update
    suspend fun update(place: SavedPlaceEntity)

    @Delete
    suspend fun delete(place: SavedPlaceEntity)
}

@Dao
interface PointTransactionDao {

    @Query("SELECT * FROM point_transactions WHERE LOWER(customerEmail) = LOWER(:email) ORDER BY createdAt DESC LIMIT 50")
    suspend fun getForCustomer(email: String): List<PointTransactionEntity>

    @Insert
    suspend fun insert(tx: PointTransactionEntity)
}

@Dao
interface RewardItemDao {

    @Query("SELECT * FROM reward_items ORDER BY pointsCost ASC")
    suspend fun getAll(): List<RewardItemEntity>

    @Insert
    suspend fun insertAll(items: List<RewardItemEntity>)
}
