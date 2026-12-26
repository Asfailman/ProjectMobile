package com.example.projectmobile

object CategoryVisuals {

    const val ALL = "All"
    const val FAVORITES = "Favorites"
    const val LIMITED_TIME = "Limited Time"
    const val JIMAT_PADU = "Jimat Padu"
    const val COMBOS = "Combo Meals"
    const val FAMILY_BUCKET = "Family Bucket"
    const val BOX_MEALS = "Box Meals"
    const val BURGERS = "Burgers"
    const val CHICKEN = "Chicken"
    const val SIDES = "Sides"
    const val DRINKS = "Drinks"

    val CATEGORIES = listOf(
        LIMITED_TIME,
        JIMAT_PADU,
        COMBOS,
        FAMILY_BUCKET,
        BOX_MEALS,
        BURGERS,
        CHICKEN,
        SIDES,
        DRINKS
    )

    val FILTER_CATEGORIES = listOf(ALL, FAVORITES) + CATEGORIES

    val ORDER_STATUSES = listOf("Pending", "Preparing", "Ready", "Completed", "Cancelled")
    val ORDER_FILTER_STATUSES = listOf("All") + ORDER_STATUSES

    val ORDER_TYPES = listOf("Takeaway", "Dine-In", "Delivery")
    val PAYMENT_METHODS = listOf("Cash at Counter", "Touch 'n Go", "FPX / Card")

    val DRINK_CHOICES = listOf("Iced Lemon Tea", "Iced Cola", "Mineral Water")
    val SPICE_LEVELS = listOf("Original", "Spicy")

    const val COMBO_UPCHARGE_RM = 5.00
    const val DELIVERY_FEE_RM = 3.00
    const val POINTS_PER_RM = 1
    const val REDEEM_POINTS_COST = 100
    const val REDEEM_DISCOUNT_RM = 5.00

    fun keyForCategory(category: String): String {
        return when (category.lowercase()) {
            "burgers", "burger", "jimat padu" -> "burger"
            "chicken", "family bucket" -> "chicken"
            "combos", "combo", "combo meals", "box meals", "limited time" -> "combo"
            "sides", "side" -> "sides"
            "drinks", "drink" -> "drink"
            else -> "dish"
        }
    }

    fun photoRes(categoryOrKey: String): Int {
        return when (keyForCategory(categoryOrKey)) {
            "burger" -> R.drawable.food_burger
            "chicken" -> R.drawable.food_chicken
            "combo" -> R.drawable.food_combo
            "sides" -> R.drawable.food_sides
            "drink" -> R.drawable.food_drink
            else -> R.drawable.food_combo
        }
    }

    fun iconRes(categoryOrKey: String): Int {
        return when (keyForCategory(categoryOrKey)) {
            "burger" -> R.drawable.ic_cat_burger
            "chicken" -> R.drawable.ic_cat_chicken
            "combo" -> R.drawable.ic_cat_combo
            "sides" -> R.drawable.ic_cat_sides
            "drink" -> R.drawable.ic_cat_drink
            else -> R.drawable.ic_qb_dish
        }
    }
}
