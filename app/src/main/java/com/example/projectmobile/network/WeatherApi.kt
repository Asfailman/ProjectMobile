package com.example.projectmobile.network

import retrofit2.http.GET
import retrofit2.http.Query

interface WeatherApi {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double = 2.3138,
        @Query("longitude") longitude: Double = 102.3210,
        @Query("current") current: String = "temperature_2m,weather_code,wind_speed_10m",
        @Query("timezone") timezone: String = "Asia/Kuala_Lumpur"
    ): WeatherResponse
}
