package com.example.projectmobile

import com.example.projectmobile.network.CurrencyHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {

    @Volatile
    private var activeCurrency: String = CurrencyHelper.DEFAULT_CODE

    @Volatile
    private var activeRates: Map<String, Double> = emptyMap()

    fun updateDisplayCurrency(code: String, rates: Map<String, Double>) {
        activeCurrency = code
        activeRates = rates
    }

    fun getActiveCurrency(): String = activeCurrency

    fun formatPrice(amount: Double): String {
        return CurrencyHelper.formatAmount(amount, activeCurrency, activeRates)
    }

    fun formatRmExact(amount: Double): String {
        return CurrencyHelper.formatAmount(amount, CurrencyHelper.DEFAULT_CODE, emptyMap())
    }

    fun formatDateTime(epochMillis: Long): String {
        if (epochMillis <= 0L) return ""
        val formatter = SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.US)
        return formatter.format(Date(epochMillis))
    }

    fun formatShortDate(epochMillis: Long): String {
        if (epochMillis <= 0L) return ""
        val formatter = SimpleDateFormat("dd MMM yyyy", Locale.US)
        return formatter.format(Date(epochMillis))
    }

    fun statusColors(status: String): Pair<Int, Int> {
        return when (status) {
            "Preparing" -> R.color.qb_status_preparing_text to R.color.qb_status_preparing_bg
            "Ready" -> R.color.qb_status_ready_text to R.color.qb_status_ready_bg
            "Completed" -> R.color.qb_status_completed_text to R.color.qb_status_completed_bg
            "Cancelled" -> R.color.qb_error to R.color.qb_error_bg
            else -> R.color.qb_status_pending_text to R.color.qb_status_pending_bg
        }
    }
}
