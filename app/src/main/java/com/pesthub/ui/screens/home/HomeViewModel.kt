package com.pesthub.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pesthub.data.model.ScanRecord
import com.pesthub.data.repository.PestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val recentScans : List<ScanRecord> = emptyList(),
    val totalScans  : Int              = 0,
    val isLoading   : Boolean          = true
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: PestRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init { loadData() }

    private fun loadData() {
        viewModelScope.launch {
            repository.getRecentScans(5)
                .combine(repository.getAllScans()) { recent, all ->
                    HomeUiState(
                        recentScans = recent,
                        totalScans  = all.size,
                        isLoading   = false
                    )
                }
                .catch { _uiState.update { it.copy(isLoading = false) } }
                .collect { _uiState.value = it }
        }
    }
}