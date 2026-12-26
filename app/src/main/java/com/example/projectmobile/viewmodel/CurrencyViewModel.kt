package com.example.projectmobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.projectmobile.data.RemoteApiRepository
import com.example.projectmobile.network.ExchangeRateSnapshot
import com.example.projectmobile.network.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CurrencyViewModel(
    private val repository: RemoteApiRepository
) : ViewModel() {

    private val _ratesState = MutableStateFlow<UiState<ExchangeRateSnapshot>>(UiState.Loading)
    val ratesState: StateFlow<UiState<ExchangeRateSnapshot>> = _ratesState.asStateFlow()

    private val _selectedCurrency = MutableStateFlow(repository.cache.getSelectedCurrency())
    val selectedCurrency: StateFlow<String> = _selectedCurrency.asStateFlow()

    init {
        repository.cache.hydrateFormatUtils()
        val cached = repository.cache.getCachedExchangeRates()
        if (cached != null) {
            _ratesState.value = UiState.Success(cached, isFromCache = true)
        }
        refreshRates()
    }

    fun selectCurrency(code: String) {
        repository.cache.setSelectedCurrency(code)
        _selectedCurrency.value = repository.cache.getSelectedCurrency()
    }

    fun refreshRates() {
        viewModelScope.launch {
            if (_ratesState.value !is UiState.Success) {
                _ratesState.value = UiState.Loading
            }
            _ratesState.value = repository.fetchExchangeRates()
        }
    }
}
