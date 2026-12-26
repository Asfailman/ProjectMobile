package com.example.projectmobile.network

import com.example.projectmobile.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    private const val WEATHER_BASE_URL = "https://api.open-meteo.com/"
    private const val CURRENCY_BASE_URL = "https://api.frankfurter.app/"
    private const val MEALDB_BASE_URL = "https://www.themealdb.com/api/json/v1/1/"

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        val builder = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            builder.addInterceptor(logging)
        }
        builder.build()
    }

    private fun buildRetrofit(baseUrl: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    val weatherApi: WeatherApi by lazy {
        buildRetrofit(WEATHER_BASE_URL).create(WeatherApi::class.java)
    }

    val currencyApi: CurrencyApi by lazy {
        buildRetrofit(CURRENCY_BASE_URL).create(CurrencyApi::class.java)
    }

    val mealDbApi: MealDbApi by lazy {
        buildRetrofit(MEALDB_BASE_URL).create(MealDbApi::class.java)
    }
}
