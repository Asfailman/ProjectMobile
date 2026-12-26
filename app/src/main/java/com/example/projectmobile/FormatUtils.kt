package com.example.projectmobile

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {

    fun formatPrice(amount: Double): String {
        val safeAmount = if (amount.isNaN() || amount < 0.0) 0.0 else amount
        return String.format(Locale.US, "RM %.2f", safeAmount)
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
