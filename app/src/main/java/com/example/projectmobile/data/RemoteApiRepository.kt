package com.example.projectmobile.data

import android.content.Context
import com.example.projectmobile.network.CurrencyHelper
import com.example.projectmobile.network.ExchangeRateSnapshot
import com.example.projectmobile.network.MealDto
import com.example.projectmobile.network.MealMapper
import com.example.projectmobile.network.RetrofitClient
import com.example.projectmobile.network.UiState
import com.example.projectmobile.network.WeatherSnapshot
import java.io.IOException

class RemoteApiRepository(context: Context) {

    val cache = ApiCache(context)

    suspend fun fetchWeather(): UiState<WeatherSnapshot> {
        return try {
            val response = RetrofitClient.weatherApi.getCurrentWeather()
            val current = response.current
            if (current?.temperatureC == null || current.weatherCode == null) {
                val cached = cache.getCachedWeather()
                if (cached != null) {
                    UiState.Success(cached, isFromCache = true)
                } else {
                    UiState.Error("Weather data was incomplete.")
                }
            } else {
                val snapshot = WeatherSnapshot(
                    temperatureC = current.temperatureC,
                    weatherCode = current.weatherCode,
                    windSpeedKmh = current.windSpeedKmh ?: 0.0,
                    fetchedAtMillis = System.currentTimeMillis()
                )
                cache.saveWeather(snapshot)
                UiState.Success(snapshot, isFromCache = false)
            }
        } catch (e: IOException) {
            val cached = cache.getCachedWeather()
            if (cached != null) {
                UiState.Success(cached, isFromCache = true)
            } else {
                UiState.Error("No internet connection. Tap retry when back online.")
            }
        } catch (e: Exception) {
            val cached = cache.getCachedWeather()
            if (cached != null) {
                UiState.Success(cached, isFromCache = true)
            } else {
                UiState.Error("Could not load weather right now.")
            }
        }
    }

    suspend fun fetchExchangeRates(): UiState<ExchangeRateSnapshot> {
        return try {
            val response = RetrofitClient.currencyApi.getLatestRates()
            val rates = response.rates
            val date = response.date
            if (rates.isNullOrEmpty() || date.isNullOrBlank()) {
                val cached = cache.getCachedExchangeRates()
                if (cached != null) {
                    UiState.Success(cached, isFromCache = true)
                } else {
                    UiState.Error("Exchange rate data was incomplete.")
                }
            } else {
                val snapshot = ExchangeRateSnapshot(
                    base = response.base ?: CurrencyHelper.BASE_CURRENCY,
                    date = date,
                    rates = rates,
                    fetchedAtMillis = System.currentTimeMillis()
                )
                cache.saveExchangeRates(snapshot)
                UiState.Success(snapshot, isFromCache = false)
            }
        } catch (e: IOException) {
            val cached = cache.getCachedExchangeRates()
            if (cached != null) {
                UiState.Success(cached, isFromCache = true)
            } else {
                UiState.Error("Offline. Prices stay in RM until rates load.")
            }
        } catch (e: Exception) {
            val cached = cache.getCachedExchangeRates()
            if (cached != null) {
                UiState.Success(cached, isFromCache = true)
            } else {
                UiState.Error("Could not refresh exchange rates.")
            }
        }
    }

    suspend fun searchMeals(rawQuery: String): UiState<List<MealDto>> {
        val query = MealMapper.sanitizeQuery(rawQuery)
        return try {
            val response = RetrofitClient.mealDbApi.searchMeals(query)
            val meals = response.meals.orEmpty().filter { it.strMeal.isNotBlank() }
            if (meals.isEmpty()) {
                UiState.Empty("No dishes matched \"$query\". Try chicken, beef, burger, or pasta.")
            } else {
                UiState.Success(meals, isFromCache = false)
            }
        } catch (e: IOException) {
            UiState.Error("No internet connection. Check your network and tap retry.")
        } catch (e: Exception) {
            UiState.Error("Could not reach TheMealDB right now. Tap retry.")
        }
    }
}
