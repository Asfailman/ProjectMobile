package com.example.projectmobile

import com.example.projectmobile.network.CurrencyHelper
import com.example.projectmobile.network.ExchangeRateSnapshot
import com.example.projectmobile.network.MealDto
import com.example.projectmobile.network.MealMapper
import com.example.projectmobile.network.UiState
import com.example.projectmobile.network.WeatherHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiHelpersTest {

    @Test
    fun weatherCodeMapsToLabelsAndAdvisories() {
        assertEquals("Clear sky", WeatherHelper.conditionLabel(0))
        assertEquals("Rain", WeatherHelper.conditionLabel(61))
        assertEquals("Thunderstorm", WeatherHelper.conditionLabel(95))
        assertFalse(WeatherHelper.isRainyOrStorm(0))
        assertTrue(WeatherHelper.isRainyOrStorm(63))
        assertTrue(WeatherHelper.customerAdvisory(63).contains("extra time"))
        assertTrue(WeatherHelper.adminAdvisory(95).contains("Storm alert"))
        assertEquals("29°C", WeatherHelper.formatTemperature(28.7))
        assertEquals("12 km/h wind", WeatherHelper.formatWind(12.2))
    }

    @Test
    fun currencyFormattingConvertsOrFallsBackToRm() {
        val rates = mapOf("USD" to 0.22, "SGD" to 0.30, "JPY" to 34.0)
        assertEquals("RM 10.00", CurrencyHelper.formatAmount(10.0, "RM", rates))
        assertEquals("$2.20", CurrencyHelper.formatAmount(10.0, "USD", rates))
        assertEquals("S$3.00", CurrencyHelper.formatAmount(10.0, "SGD", rates))
        assertEquals("¥340", CurrencyHelper.formatAmount(10.0, "JPY", rates))
        // Missing rate falls back safely to RM
        assertEquals("RM 10.00", CurrencyHelper.formatAmount(10.0, "EUR", rates))
        // Negative / NaN safely clamp to 0
        assertEquals("$0.00", CurrencyHelper.formatAmount(-5.0, "USD", rates))
        assertEquals("RM 0.00", CurrencyHelper.formatAmount(Double.NaN, "RM", rates))

        val snapshot = ExchangeRateSnapshot("MYR", "2026-12-26", rates, 1000L)
        assertEquals("1 RM = 0.2200 USD (2026-12-26)", CurrencyHelper.formatRateSummary("USD", snapshot))
    }

    @Test
    fun mealMapperMapsCategoryAndTruncatesDescription() {
        assertEquals(CategoryVisuals.CHICKEN, MealMapper.mapCategory("Chicken"))
        assertEquals(CategoryVisuals.BURGERS, MealMapper.mapCategory("Beef"))
        assertEquals(CategoryVisuals.SIDES, MealMapper.mapCategory("Side"))
        assertEquals(CategoryVisuals.COMBOS, MealMapper.mapCategory("Pasta"))

        val longMeal = MealDto(
            idMeal = "1",
            strMeal = "Spicy Chicken",
            strCategory = "Chicken",
            strArea = "Malaysian",
            strInstructions = "A".repeat(200)
        )
        val desc = MealMapper.shortDescription(longMeal, maxLength = 50)
        assertTrue(desc.startsWith("Malaysian • Chicken."))
        assertTrue(desc.length <= 50)
        assertTrue(desc.endsWith("..."))
        assertEquals("chicken", MealMapper.sanitizeQuery("   "))
    }

    @Test
    fun uiStateHandlesAllFourStates() {
        val loading: UiState<String> = UiState.Loading
        val success: UiState<String> = UiState.Success("ok", isFromCache = true)
        val empty: UiState<String> = UiState.Empty("nothing here")
        val error: UiState<String> = UiState.Error("offline")

        assertTrue(loading is UiState.Loading)
        assertTrue(success is UiState.Success && success.isFromCache)
        assertTrue(empty is UiState.Empty)
        assertTrue(error is UiState.Error)
    }
}
