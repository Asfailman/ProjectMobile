package com.example.projectmobile.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.projectmobile.CategoryVisuals

@Database(
    entities = [
        MenuItemEntity::class,
        CartItemEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        CustomerEntity::class,
        VoucherEntity::class,
        SavedPlaceEntity::class,
        PointTransactionEntity::class,
        RewardItemEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class QuickBiteDatabase : RoomDatabase() {

    abstract fun menuDao(): MenuDao
    abstract fun cartDao(): CartDao
    abstract fun orderDao(): OrderDao
    abstract fun customerDao(): CustomerDao
    abstract fun voucherDao(): VoucherDao
    abstract fun savedPlaceDao(): SavedPlaceDao
    abstract fun pointTransactionDao(): PointTransactionDao
    abstract fun rewardItemDao(): RewardItemDao

    companion object {
        private const val DB_NAME = "quickbite_local.db"

        @Volatile
        private var INSTANCE: QuickBiteDatabase? = null

        fun getInstance(context: Context): QuickBiteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuickBiteDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        internal fun starterMenu(): List<MenuItemEntity> = listOf(
            // Limited Time
            MenuItemEntity(
                title = "Sambal Crispy Volcano Set",
                description = "Limited time spicy sambal burger, golden fries, iced cola",
                category = CategoryVisuals.LIMITED_TIME,
                price = 17.90,
                isFeatured = true,
                isAvailable = true,
                imageKey = "combo"
            ),
            // Jimat Padu
            MenuItemEntity(
                title = "Jimat Padu Duo",
                description = "Smash burger + golden basket fries at a student-friendly price",
                category = CategoryVisuals.JIMAT_PADU,
                price = 9.90,
                isFeatured = true,
                isAvailable = true,
                imageKey = "burger"
            ),
            MenuItemEntity(
                title = "Jimat Padu Crunch",
                description = "Crispy chicken bites + iced lemon tea value combo",
                category = CategoryVisuals.JIMAT_PADU,
                price = 10.90,
                isFeatured = false,
                isAvailable = true,
                imageKey = "chicken"
            ),
            // Combo Meals
            MenuItemEntity(
                title = "Double Beef Value Meal",
                description = "Double cheese burger, crinkle fries, chilled cola",
                category = CategoryVisuals.COMBOS,
                price = 18.50,
                isFeatured = true,
                isAvailable = true,
                imageKey = "combo"
            ),
            MenuItemEntity(
                title = "Crispy Fillet Combo",
                description = "Spicy crispy chicken burger, golden fries, iced lemon tea",
                category = CategoryVisuals.COMBOS,
                price = 16.90,
                isFeatured = false,
                isAvailable = true,
                imageKey = "combo"
            ),
            // Family Bucket
            MenuItemEntity(
                title = "6pc Family Feast Bucket",
                description = "6pc glazed chicken bites & crispy pieces, 2 large fries, 4 drinks",
                category = CategoryVisuals.FAMILY_BUCKET,
                price = 45.90,
                isFeatured = false,
                isAvailable = true,
                imageKey = "chicken"
            ),
            MenuItemEntity(
                title = "Weekend Sharing Bucket",
                description = "Shareable chicken feast, cheesy wedges, golden fries, 4 colas",
                category = CategoryVisuals.FAMILY_BUCKET,
                price = 52.90,
                isFeatured = false,
                isAvailable = true,
                imageKey = "combo"
            ),
            // Box Meals
            MenuItemEntity(
                title = "All-Star Box Meal",
                description = "Double cheese burger, 2pc chicken bites, fries, iced cola",
                category = CategoryVisuals.BOX_MEALS,
                price = 21.90,
                isFeatured = false,
                isAvailable = true,
                imageKey = "combo"
            ),
            MenuItemEntity(
                title = "Crispy Chicken Box",
                description = "Korean glazed chicken bites, crinkle fries, iced lemon tea",
                category = CategoryVisuals.BOX_MEALS,
                price = 18.90,
                isFeatured = false,
                isAvailable = true,
                imageKey = "chicken"
            ),
            // Burgers
            MenuItemEntity(
                title = "Double Cheese Burger",
                description = "Two grilled beef patties, cheddar cheese, pickles, house sauce",
                category = CategoryVisuals.BURGERS,
                price = 12.90,
                isFeatured = false,
                isAvailable = true,
                imageKey = "burger"
            ),
            MenuItemEntity(
                title = "Spicy Crispy Chicken Burger",
                description = "Crunchy marinated chicken fillet, shredded lettuce, spicy mayo",
                category = CategoryVisuals.BURGERS,
                price = 11.90,
                isFeatured = false,
                isAvailable = true,
                imageKey = "burger"
            ),
            MenuItemEntity(
                title = "Classic Smash Burger",
                description = "Single beef patty, melted cheese, caramelized onion, toasted bun",
                category = CategoryVisuals.BURGERS,
                price = 9.90,
                isFeatured = false,
                isAvailable = true,
                imageKey = "burger"
            ),
            // Chicken
            MenuItemEntity(
                title = "Korean Glazed Chicken Bites",
                description = "Crispy boneless bites glazed in sweet-spicy sesame sauce",
                category = CategoryVisuals.CHICKEN,
                price = 14.50,
                isFeatured = false,
                isAvailable = true,
                imageKey = "chicken"
            ),
            MenuItemEntity(
                title = "2pc Original Fried Chicken",
                description = "Crispy hand-breaded fried chicken served hot with chili sauce",
                category = CategoryVisuals.CHICKEN,
                price = 11.50,
                isFeatured = false,
                isAvailable = true,
                imageKey = "chicken"
            ),
            // Sides
            MenuItemEntity(
                title = "Golden Basket Fries",
                description = "Crispy golden salted fries served hot in a diner basket",
                category = CategoryVisuals.SIDES,
                price = 5.90,
                isFeatured = false,
                isAvailable = true,
                imageKey = "sides"
            ),
            MenuItemEntity(
                title = "Cheesy Wedges",
                description = "Seasoned potato wedges topped with warm cheese sauce",
                category = CategoryVisuals.SIDES,
                price = 7.50,
                isFeatured = false,
                isAvailable = true,
                imageKey = "sides"
            ),
            // Drinks
            MenuItemEntity(
                title = "Iced Lemon Tea",
                description = "Chilled brewed black tea with fresh lemon zest",
                category = CategoryVisuals.DRINKS,
                price = 4.50,
                isFeatured = false,
                isAvailable = true,
                imageKey = "drink"
            ),
            MenuItemEntity(
                title = "Iced Cola",
                description = "Ice-cold sparkling cola poured over crystal ice",
                category = CategoryVisuals.DRINKS,
                price = 4.90,
                isFeatured = false,
                isAvailable = true,
                imageKey = "drink"
            )
        )

        internal fun starterVouchers(): List<VoucherEntity> = listOf(
            VoucherEntity(
                code = "SAVE5",
                description = "RM 5.00 off orders RM 25.00 or more",
                discountType = "FIXED",
                discountValue = 5.00,
                minSpend = 25.00,
                isActive = true
            ),
            VoucherEntity(
                code = "COMBO10",
                description = "10% off any order",
                discountType = "PERCENT",
                discountValue = 10.0,
                minSpend = 0.0,
                isActive = true
            ),
            VoucherEntity(
                code = "WELCOME3",
                description = "RM 3.00 off orders RM 15.00 or more",
                discountType = "FIXED",
                discountValue = 3.00,
                minSpend = 15.00,
                isActive = true
            )
        )

        internal fun starterRewards(): List<RewardItemEntity> = listOf(
            RewardItemEntity(
                title = "Free Drink Voucher",
                description = "Save RM 4.90 on your next order",
                pointsCost = 80,
                rewardVoucherPrefix = "DRINK",
                discountType = "FIXED",
                discountValue = 4.90,
                imageKey = "drink"
            ),
            RewardItemEntity(
                title = "RM 5.00 Off Voucher",
                description = "Instant RM 5.00 discount at checkout",
                pointsCost = 100,
                rewardVoucherPrefix = "RWD5",
                discountType = "FIXED",
                discountValue = 5.00,
                imageKey = "sides"
            ),
            RewardItemEntity(
                title = "15% Off Combo Reward",
                description = "Take 15% off any combo or bucket order",
                pointsCost = 150,
                rewardVoucherPrefix = "CMB15",
                discountType = "PERCENT",
                discountValue = 15.0,
                imageKey = "combo"
            ),
            RewardItemEntity(
                title = "RM 12.00 Feast Voucher",
                description = "Big savings for Family Bucket or Box Meals",
                pointsCost = 250,
                rewardVoucherPrefix = "FEAST",
                discountType = "FIXED",
                discountValue = 12.00,
                imageKey = "chicken"
            )
        )
    }
}
