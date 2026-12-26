package com.example.projectmobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.projectmobile.data.RemoteApiRepository
import com.example.projectmobile.network.MealDto
import com.example.projectmobile.network.MealMapper
import com.example.projectmobile.network.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MealDiscoveryViewModel(
    private val repository: RemoteApiRepository
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<List<MealDto>>>(UiState.Loading)
    val state: StateFlow<UiState<List<MealDto>>> = _state.asStateFlow()

    private var lastQuery: String = "chicken"
    private var searchJob: Job? = null

    init {
        search("chicken", immediate = true)
    }

    fun search(rawQuery: String, immediate: Boolean = false) {
        lastQuery = MealMapper.sanitizeQuery(rawQuery)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (!immediate) {
                delay(350)
            }
            _state.value = UiState.Loading
            _state.value = repository.searchMeals(lastQuery)
        }
    }

    fun retry() {
        search(lastQuery, immediate = true)
    }
}
