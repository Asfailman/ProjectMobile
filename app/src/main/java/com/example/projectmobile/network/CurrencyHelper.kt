package com.example.projectmobile.network

import java.util.Locale

object CurrencyHelper {

    const val BASE_CURRENCY = "MYR"
    const val DEFAULT_CODE = "RM"

    val SUPPORTED_CODES = listOf("RM", "USD", "SGD", "EUR", "JPY")

    fun apiCodeFor(displayCode: String): String {
        return if (displayCode == DEFAULT_CODE) BASE_CURRENCY else displayCode
    }

    fun formatAmount(
        amountInRm: Double,
        selectedCode: String = DEFAULT_CODE,
        rates: Map<String, Double> = emptyMap()
    ): String {
        val safeAmount = if (amountInRm.isNaN() || amountInRm < 0.0) 0.0 else amountInRm
        if (selectedCode == DEFAULT_CODE || selectedCode == BASE_CURRENCY) {
            return String.format(Locale.US, "RM %.2f", safeAmount)
        }
        val rate = rates[selectedCode]
        if (rate == null || rate.isNaN() || rate <= 0.0) {
            return String.format(Locale.US, "RM %.2f", safeAmount)
        }
        val converted = safeAmount * rate
        return when (selectedCode) {
            "USD" -> String.format(Locale.US, "$%.2f", converted)
            "SGD" -> String.format(Locale.US, "S$%.2f", converted)
            "EUR" -> String.format(Locale.US, "€%.2f", converted)
            "JPY" -> String.format(Locale.US, "¥%.0f", converted)
            else -> String.format(Locale.US, "RM %.2f", safeAmount)
        }
    }

    fun formatRateSummary(selectedCode: String, snapshot: ExchangeRateSnapshot?): String {
        if (selectedCode == DEFAULT_CODE || selectedCode == BASE_CURRENCY) {
            return "Prices shown in Malaysian Ringgit (RM)"
        }
        val rate = snapshot?.rates?.get(selectedCode) ?: return "Rate unavailable. Showing RM."
        val decimals = if (selectedCode == "JPY") "%.2f" else "%.4f"
        val formattedRate = String.format(Locale.US, decimals, rate)
        val dateSuffix = if (!snapshot.date.isNullOrBlank()) " (${snapshot.date})" else ""
        return "1 RM = $formattedRate $selectedCode$dateSuffix"
    }
}
