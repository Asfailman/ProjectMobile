package com.example.projectmobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.projectmobile.data.RemoteApiRepository
import com.example.projectmobile.network.UiState
import com.example.projectmobile.network.WeatherSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WeatherViewModel(
    private val repository: RemoteApiRepository
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<WeatherSnapshot>>(UiState.Loading)
    val state: StateFlow<UiState<WeatherSnapshot>> = _state.asStateFlow()

    init {
        val cached = repository.cache.getCachedWeather()
        if (cached != null) {
            _state.value = UiState.Success(cached, isFromCache = true)
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            if (_state.value !is UiState.Success) {
                _state.value = UiState.Loading
            }
            _state.value = repository.fetchWeather()
        }
    }
}
