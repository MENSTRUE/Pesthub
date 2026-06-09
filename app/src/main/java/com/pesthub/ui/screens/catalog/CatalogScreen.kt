package com.pesthub.ui.screens.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pesthub.data.model.PestInfo
import com.pesthub.data.model.TingkatBahaya
import com.pesthub.ui.theme.BackgroundPrimary
import com.pesthub.ui.theme.BorderDefault
import com.pesthub.ui.theme.BrandGreen
import com.pesthub.ui.theme.SeverityHigh
import com.pesthub.ui.theme.SeverityModerate
import com.pesthub.ui.theme.SeveritySafe
import com.pesthub.ui.theme.SurfaceCard
import com.pesthub.ui.theme.SurfaceNested
import com.pesthub.ui.theme.TextMuted
import com.pesthub.ui.theme.TextPrimary

@Composable
fun CatalogScreen(
    onDetailClick : (String) -> Unit,
    viewModel     : CatalogViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundPrimary)
    ) {
        CatalogHeader(
            searchQuery      = state.searchQuery,
            onQueryChange    = viewModel::onSearchQueryChange,
            selectedCategory = state.selectedCategory,
            onCategoryClick  = viewModel::onCategorySelected
        )

        when {
            state.isLoading -> {
                Box(
                    modifier         = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = BrandGreen)
                }
            }
            state.filteredPests.isEmpty() -> EmptyCatalog(state.searchQuery)
            else -> {
                CatalogGrid(
                    pests       = state.filteredPests,
                    onItemClick = onDetailClick
                )
            }
        }
    }
}

@Composable
private fun CatalogHeader(
    searchQuery      : String,
    onQueryChange    : (String) -> Unit,
    selectedCategory : String,
    onCategoryClick  : (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BackgroundPrimary)
            .padding(top = 52.dp, start = 16.dp, end = 16.dp, bottom = 4.dp)
    ) {
        Text(
            text  = "Katalog Hama &\nPenyakit",
            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(Modifier.height(16.dp))

        // Search Bar
        Surface(
            shape    = RoundedCornerShape(14.dp),
            color    = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderDefault, RoundedCornerShape(14.dp))
        ) {
            Row(
                modifier          = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector        = Icons.Default.Search,
                    contentDescription = null,
                    tint               = TextMuted,
                    modifier           = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text  = "Cari hama atau penyakit...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted)
                        )
                    }
                    BasicTextField(
                        value         = searchQuery,
                        onValueChange = onQueryChange,
                        singleLine    = true,
                        textStyle     = MaterialTheme.typography.bodyMedium.copy(
                            color = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector        = Icons.Default.Close,
                        contentDescription = "Hapus",
                        tint               = TextMuted,
                        modifier           = Modifier
                            .size(18.dp)
                            .clickable { onQueryChange("") }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Category Filter Chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CATALOG_CATEGORIES.forEach { cat ->
                val selected = selectedCategory == cat
                Surface(
                    shape    = RoundedCornerShape(50),
                    color    = if (selected) BrandGreen else SurfaceCard,
                    modifier = Modifier
                        .border(
                            width = 1.dp,
                            color = if (selected) BrandGreen else BorderDefault,
                            shape = RoundedCornerShape(50)
                        )
                        .clickable { onCategoryClick(cat) }
                ) {
                    Text(
                        text  = cat,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color      = if (selected) Color.Black else TextMuted,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun CatalogGrid(
    pests       : List<PestInfo>,
    onItemClick : (String) -> Unit
) {
    LazyVerticalGrid(
        columns               = GridCells.Fixed(2),
        contentPadding        = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement   = Arrangement.spacedBy(10.dp),
        modifier              = Modifier.fillMaxSize()
    ) {
        items(pests, key = { it.label }) { pest ->
            CatalogCard(
                pest    = pest,
                onClick = { onItemClick(pest.label) }
            )
        }
        item(span = { GridItemSpan(2) }) {
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CatalogCard(pest: PestInfo, onClick: () -> Unit) {
    val dotColor = when (pest.tingkatBahayaEnum) {
        TingkatBahaya.AMAN   -> SeveritySafe
        TingkatBahaya.SEDANG -> SeverityModerate
        TingkatBahaya.TINGGI -> SeverityHigh
    }

    Surface(
        shape    = RoundedCornerShape(18.dp),
        color    = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderDefault, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Spacer(Modifier.height(4.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier         = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceNested)
            ) {
                Text(pest.iconEmoji, fontSize = 28.sp)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text     = pest.namaIndonesia,
                style    = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text  = pest.jenis,
                style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
            )
        }
    }
}

@Composable
private fun EmptyCatalog(query: String) {
    Box(
        modifier         = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier            = Modifier.padding(32.dp)
        ) {
            Text("🔍", fontSize = 56.sp)
            Spacer(Modifier.height(16.dp))
            Text(
                text  = if (query.isNotEmpty())
                    "Tidak ada hasil untuk \"$query\""
                else
                    "Tidak ada data dalam kategori ini",
                style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}