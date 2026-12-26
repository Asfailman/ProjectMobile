package com.example.projectmobile.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.projectmobile.data.RemoteApiRepository

class AppViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val repository = RemoteApiRepository(context.applicationContext)
        return when {
            modelClass.isAssignableFrom(WeatherViewModel::class.java) -> WeatherViewModel(repository) as T
            modelClass.isAssignableFrom(CurrencyViewModel::class.java) -> CurrencyViewModel(repository) as T
            modelClass.isAssignableFrom(MealDiscoveryViewModel::class.java) -> MealDiscoveryViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
