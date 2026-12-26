package com.example.projectmobile.network

import com.squareup.moshi.Json

data class WeatherResponse(
    val current: CurrentWeatherDto? = null
)

data class CurrentWeatherDto(
    @param:Json(name = "temperature_2m") val temperatureC: Double? = null,
    @param:Json(name = "weather_code") val weatherCode: Int? = null,
    @param:Json(name = "wind_speed_10m") val windSpeedKmh: Double? = null
)

data class WeatherSnapshot(
    val temperatureC: Double,
    val weatherCode: Int,
    val windSpeedKmh: Double,
    val fetchedAtMillis: Long,
    val locationName: String = "UTeM Melaka"
)

data class ExchangeRateResponse(
    val base: String? = null,
    val date: String? = null,
    val rates: Map<String, Double>? = null
)

data class ExchangeRateSnapshot(
    val base: String = "MYR",
    val date: String,
    val rates: Map<String, Double>,
    val fetchedAtMillis: Long
)

data class MealSearchResponse(
    val meals: List<MealDto>? = null
)

data class MealDto(
    val idMeal: String = "",
    val strMeal: String = "",
    val strCategory: String? = null,
    val strArea: String? = null,
    val strInstructions: String? = null,
    val strMealThumb: String? = null
)
