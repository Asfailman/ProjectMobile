package com.example.projectmobile

import com.example.projectmobile.data.VoucherCalculator
import com.example.projectmobile.data.VoucherEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class VoucherCalculatorTest {

    @Test
    fun fixedVoucher_respectsMinSpendAndClampsToSubtotal() {
        val voucher = VoucherEntity(
            code = "SAVE5",
            description = "RM 5 off",
            discountType = "FIXED",
            discountValue = 5.0,
            minSpend = 25.0,
            isActive = true
        )
        assertEquals(0.0, VoucherCalculator.computeDiscount(voucher, 20.0), 0.001)
        assertEquals(5.0, VoucherCalculator.computeDiscount(voucher, 30.0), 0.001)
        assertEquals(0.0, VoucherCalculator.computeDiscount(voucher.copy(isActive = false), 30.0), 0.001)
    }

    @Test
    fun percentVoucher_calculatesPercentageDiscount() {
        val voucher = VoucherEntity(
            code = "COMBO10",
            description = "10% off",
            discountType = "PERCENT",
            discountValue = 10.0,
            minSpend = 0.0,
            isActive = true
        )
        assertEquals(2.50, VoucherCalculator.computeDiscount(voucher, 25.0), 0.001)
    }

    @Test
    fun loyaltyPoints_awardsOnePointPerRm() {
        assertEquals(0, VoucherCalculator.earnedPoints(0.0))
        assertEquals(0, VoucherCalculator.earnedPoints(0.99))
        assertEquals(1, VoucherCalculator.earnedPoints(1.00))
        assertEquals(16, VoucherCalculator.earnedPoints(16.90))
        assertEquals(25, VoucherCalculator.earnedPoints(25.00))
    }
}
