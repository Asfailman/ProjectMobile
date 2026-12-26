package com.example.projectmobile.network

import retrofit2.http.GET
import retrofit2.http.Query

interface MealDbApi {
    @GET("search.php")
    suspend fun searchMeals(
        @Query("s") query: String
    ): MealSearchResponse
}
