package com.example.projectmobile.network

import retrofit2.http.GET
import retrofit2.http.Query

interface CurrencyApi {
    @GET("latest")
    suspend fun getLatestRates(
        @Query("from") from: String = CurrencyHelper.BASE_CURRENCY,
        @Query("to") to: String = "USD,SGD,EUR,JPY"
    ): ExchangeRateResponse
}
