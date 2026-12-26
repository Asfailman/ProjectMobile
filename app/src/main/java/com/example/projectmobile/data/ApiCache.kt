package com.example.projectmobile.data

import android.content.Context
import com.example.projectmobile.FormatUtils
import com.example.projectmobile.network.CurrencyHelper
import com.example.projectmobile.network.ExchangeRateSnapshot
import com.example.projectmobile.network.WeatherSnapshot

class ApiCache(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveWeather(snapshot: WeatherSnapshot) {
        prefs.edit()
            .putString(KEY_WEATHER_TEMP, snapshot.temperatureC.toString())
            .putInt(KEY_WEATHER_CODE, snapshot.weatherCode)
            .putString(KEY_WEATHER_WIND, snapshot.windSpeedKmh.toString())
            .putLong(KEY_WEATHER_FETCHED_AT, snapshot.fetchedAtMillis)
            .apply()
    }

    fun getCachedWeather(): WeatherSnapshot? {
        val fetchedAt = prefs.getLong(KEY_WEATHER_FETCHED_AT, 0L)
        if (fetchedAt <= 0L) return null
        val temp = prefs.getString(KEY_WEATHER_TEMP, null)?.toDoubleOrNull() ?: return null
        val code = prefs.getInt(KEY_WEATHER_CODE, 0)
        val wind = prefs.getString(KEY_WEATHER_WIND, null)?.toDoubleOrNull() ?: 0.0
        return WeatherSnapshot(
            temperatureC = temp,
            weatherCode = code,
            windSpeedKmh = wind,
            fetchedAtMillis = fetchedAt
        )
    }

    fun saveExchangeRates(snapshot: ExchangeRateSnapshot) {
        val encoded = snapshot.rates.entries.joinToString(",") { "${it.key}:${it.value}" }
        prefs.edit()
            .putString(KEY_RATES_DATE, snapshot.date)
            .putString(KEY_RATES_MAP, encoded)
            .putLong(KEY_RATES_FETCHED_AT, snapshot.fetchedAtMillis)
            .apply()
        FormatUtils.updateDisplayCurrency(getSelectedCurrency(), snapshot.rates)
    }

    fun getCachedExchangeRates(): ExchangeRateSnapshot? {
        val fetchedAt = prefs.getLong(KEY_RATES_FETCHED_AT, 0L)
        val date = prefs.getString(KEY_RATES_DATE, null)
        val rawMap = prefs.getString(KEY_RATES_MAP, null)
        if (fetchedAt <= 0L || date.isNullOrBlank() || rawMap.isNullOrBlank()) return null

        val rates = rawMap.split(",")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size != 2) return@mapNotNull null
                val rate = parts[1].toDoubleOrNull() ?: return@mapNotNull null
                parts[0] to rate
            }
            .toMap()

        if (rates.isEmpty()) return null
        return ExchangeRateSnapshot(
            base = CurrencyHelper.BASE_CURRENCY,
            date = date,
            rates = rates,
            fetchedAtMillis = fetchedAt
        )
    }

    fun setSelectedCurrency(code: String) {
        val safeCode = if (code in CurrencyHelper.SUPPORTED_CODES) code else CurrencyHelper.DEFAULT_CODE
        prefs.edit().putString(KEY_SELECTED_CURRENCY, safeCode).apply()
        FormatUtils.updateDisplayCurrency(safeCode, getCachedExchangeRates()?.rates.orEmpty())
    }

    fun getSelectedCurrency(): String {
        val saved = prefs.getString(KEY_SELECTED_CURRENCY, CurrencyHelper.DEFAULT_CODE)
        return if (saved in CurrencyHelper.SUPPORTED_CODES) saved!! else CurrencyHelper.DEFAULT_CODE
    }

    fun hydrateFormatUtils() {
        FormatUtils.updateDisplayCurrency(getSelectedCurrency(), getCachedExchangeRates()?.rates.orEmpty())
    }

    companion object {
        private const val PREFS_NAME = "QuickBiteApiCache"
        private const val KEY_WEATHER_TEMP = "weather_temp"
        private const val KEY_WEATHER_CODE = "weather_code"
        private const val KEY_WEATHER_WIND = "weather_wind"
        private const val KEY_WEATHER_FETCHED_AT = "weather_fetched_at"
        private const val KEY_RATES_DATE = "rates_date"
        private const val KEY_RATES_MAP = "rates_map"
        private const val KEY_RATES_FETCHED_AT = "rates_fetched_at"
        private const val KEY_SELECTED_CURRENCY = "selected_currency"
    }
}
