package com.pesthub.ui.screens.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pesthub.data.model.PestInfo
import com.pesthub.data.repository.PestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DetailUiState(
    val pestInfo  : PestInfo? = null,
    val isLoading : Boolean   = true,
    val error     : String?   = null
)

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val repository : PestRepository,
    savedState             : SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    init {
        val label = savedState.get<String>("pestLabel") ?: ""
        loadPest(label)
    }

    fun loadPest(label: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val pest = repository.getPestByLabel(label)
                _uiState.update {
                    it.copy(
                        pestInfo  = pest,
                        isLoading = false,
                        error     = if (pest == null) "Data tidak ditemukan" else null
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }
}