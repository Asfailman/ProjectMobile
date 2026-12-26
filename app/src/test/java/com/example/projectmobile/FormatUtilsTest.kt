package com.example.projectmobile

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatUtilsTest {

    @Test
    fun formatPrice_formatsMalaysianRinggitWithTwoDecimals() {
        assertEquals("RM 0.00", FormatUtils.formatPrice(0.0))
        assertEquals("RM 12.90", FormatUtils.formatPrice(12.9))
        assertEquals("RM 142.50", FormatUtils.formatPrice(142.5))
        assertEquals("RM 8.99", FormatUtils.formatPrice(8.99))
    }

    @Test
    fun formatPrice_clampsNegativeAndNaNToZero() {
        assertEquals("RM 0.00", FormatUtils.formatPrice(-5.0))
        assertEquals("RM 0.00", FormatUtils.formatPrice(Double.NaN))
    }

    @Test
    fun categoryKeyMapping_handlesCategoriesAndKeys() {
        assertEquals("burger", CategoryVisuals.keyForCategory("Burgers"))
        assertEquals("chicken", CategoryVisuals.keyForCategory("Chicken"))
        assertEquals("combo", CategoryVisuals.keyForCategory("Combos"))
        assertEquals("sides", CategoryVisuals.keyForCategory("Sides"))
        assertEquals("drink", CategoryVisuals.keyForCategory("Drinks"))
        assertEquals("dish", CategoryVisuals.keyForCategory("Other"))
    }
}
