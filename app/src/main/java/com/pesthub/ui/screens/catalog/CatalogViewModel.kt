package com.pesthub.ui.screens.catalog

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

val CATALOG_CATEGORIES = listOf("Semua", "Hama", "Penyakit", "Sehat")

data class CatalogUiState(
    val allPests        : List<PestInfo> = emptyList(),
    val filteredPests   : List<PestInfo> = emptyList(),
    val searchQuery     : String         = "",
    val selectedCategory: String         = "Semua",
    val isLoading       : Boolean        = true
)

@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val repository: PestRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CatalogUiState())
    val uiState: StateFlow<CatalogUiState> = _uiState.asStateFlow()

    init { loadCatalog() }

    private fun loadCatalog() {
        viewModelScope.launch {
            val pests = repository.getAllPestInfo()
            _uiState.update {
                it.copy(
                    allPests      = pests,
                    filteredPests = pests,
                    isLoading     = false
                )
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        applyFilters()
    }

    fun onCategorySelected(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
        applyFilters()
    }

    private fun applyFilters() {
        val s        = _uiState.value
        val q        = s.searchQuery.lowercase().trim()
        val category = s.selectedCategory

        val filtered = s.allPests.filter { pest ->
            val matchCat   = category == "Semua" ||
                    pest.jenis.equals(category, ignoreCase = true)
            val matchQuery = q.isEmpty() ||
                    pest.namaIndonesia.lowercase().contains(q) ||
                    pest.label.lowercase().contains(q) ||
                    pest.namaIlmiah?.lowercase()?.contains(q) == true
            matchCat && matchQuery
        }
        _uiState.update { it.copy(filteredPests = filtered) }
    }
}