package com.pesthub.ui.screens.detail

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pesthub.data.model.PestInfo
import com.pesthub.ui.components.CategoryBadge
import com.pesthub.ui.components.DaruratBanner
import com.pesthub.ui.components.EmojiIcon
import com.pesthub.ui.components.GejalaStageItem
import com.pesthub.ui.components.PestHubDivider
import com.pesthub.ui.components.SectionCard
import com.pesthub.ui.components.SeverityBadge
import com.pesthub.ui.components.TreatmentSection
import com.pesthub.ui.theme.BackgroundPrimary
import com.pesthub.ui.theme.BrandGreen
import com.pesthub.ui.theme.BrandGreenContainer
import com.pesthub.ui.theme.SeverityHigh
import com.pesthub.ui.theme.SeverityModerate
import com.pesthub.ui.theme.SeveritySafe
import com.pesthub.ui.theme.TextMuted
import com.pesthub.ui.theme.TextPrimary

// ─── Full Page Detail Screen ──────────────────────────────────────────────────
@Composable
fun DetailScreen(
    pestLabel      : String,
    onNavigateBack : () -> Unit,
    viewModel      : DetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(pestLabel) { viewModel.loadPest(pestLabel) }

    when {
        state.isLoading      -> LoadingDetail()
        state.error != null  -> ErrorDetail(state.error!!, onNavigateBack)
        state.pestInfo != null -> {
            Scaffold(
                containerColor = BackgroundPrimary,
                topBar = {
                    DetailTopBar(
                        title          = state.pestInfo!!.namaIndonesia,
                        onNavigateBack = onNavigateBack
                    )
                }
            ) { padding ->
                LazyColumn(
                    modifier            = Modifier
                        .fillMaxSize()
                        .background(BackgroundPrimary)
                        .padding(padding),
                    contentPadding      = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        PestDetailContent(
                            pestInfo   = state.pestInfo!!,
                            confidence = null,
                            onViewFull = null
                        )
                    }
                }
            }
        }
    }
}

// ─── Reusable content — dipakai di DetailScreen dan ScanScreen BottomSheet ────
@Composable
fun PestDetailContent(
    pestInfo   : PestInfo,
    confidence : Float?,
    onViewFull : (() -> Unit)?
) {
    Column(
        modifier            = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ── Hero Header ───────────────────────────────────────────────────────
        Row(
            modifier          = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            EmojiIcon(emoji = pestInfo.iconEmoji, size = 64.dp)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text  = pestInfo.namaIndonesia,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
                if (!pestInfo.namaIlmiah.isNullOrBlank()) {
                    Text(
                        text  = pestInfo.namaIlmiah,
                        style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryBadge(jenis = pestInfo.jenis)
                    SeverityBadge(tingkatBahaya = pestInfo.tingkatBahayaEnum)
                    confidence?.let {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BrandGreenContainer
                        ) {
                            Text(
                                text  = "${(it * 100).toInt()}% akurat",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color      = BrandGreen,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(
                                    horizontal = 10.dp,
                                    vertical   = 5.dp
                                )
                            )
                        }
                    }
                }
            }
        }

        // ── Info Ringkas ──────────────────────────────────────────────────────
        SectionCard(title = "Info Ringkas") {
            Text(
                text  = pestInfo.deskripsi,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp)
            )
            if (!pestInfo.waktuKritis.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Text("🕐  ", fontSize = 13.sp)
                    Text(
                        text  = "Waktu Kritis: ${pestInfo.waktuKritis}",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                    )
                }
            }
            if (!pestInfo.sumberReferensi.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Text("📚  ", fontSize = 13.sp)
                    Text(
                        text  = "Referensi: ${pestInfo.sumberReferensi}",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                    )
                }
            }
        }

        // ── Gejala Klinis ─────────────────────────────────────────────────────
        SectionCard(title = "Gejala Klinis") {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GejalaStageItem(
                    stage      = "Tahap Awal",
                    text       = pestInfo.gejala.awal,
                    stageColor = SeveritySafe
                )
                PestHubDivider()
                GejalaStageItem(
                    stage      = "Tahap Lanjut",
                    text       = pestInfo.gejala.lanjut,
                    stageColor = SeverityModerate
                )
                PestHubDivider()
                GejalaStageItem(
                    stage      = "Tahap Parah",
                    text       = pestInfo.gejala.parah,
                    stageColor = SeverityHigh
                )
            }
        }

        // ── Penanganan Triple Stack ────────────────────────────────────────────
        Text(
            text  = "PENANGANAN",
            style = MaterialTheme.typography.labelSmall.copy(
                color         = TextMuted,
                letterSpacing = 1.2.sp
            )
        )

        if (pestInfo.penanganan.preventif.isNotEmpty()) {
            TreatmentSection(
                title       = "Preventif",
                items       = pestInfo.penanganan.preventif,
                accentColor = SeveritySafe
            )
        }
        if (pestInfo.penanganan.organik.isNotEmpty()) {
            TreatmentSection(
                title       = "Organik",
                items       = pestInfo.penanganan.organik,
                accentColor = Color(0xFF27AE60)
            )
        }
        if (pestInfo.penanganan.kimia.isNotEmpty()) {
            TreatmentSection(
                title       = "Kimia",
                items       = pestInfo.penanganan.kimia,
                accentColor = Color(0xFF5DADE2)
            )
        }

        // ── Darurat Banner ────────────────────────────────────────────────────
        if (pestInfo.penanganan.darurat.isNotBlank()) {
            DaruratBanner(text = pestInfo.penanganan.darurat)
        }

        // ── Tombol View Full (dari bottom sheet) ──────────────────────────────
        onViewFull?.let {
            OutlinedButton(
                onClick  = it,
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(12.dp),
                colors   = ButtonDefaults.outlinedButtonColors(contentColor = BrandGreen),
                border   = androidx.compose.foundation.BorderStroke(1.dp, BrandGreen)
            ) {
                Icon(
                    imageVector        = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier           = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(text = "Lihat Detail Lengkap", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

// ─── Top Bar ──────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailTopBar(title: String, onNavigateBack: () -> Unit) {
    TopAppBar(
        title = {
            Text(
                text     = title,
                style    = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1
            )
        },
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector        = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint               = TextPrimary
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor          = BackgroundPrimary,
            titleContentColor       = TextPrimary,
            navigationIconContentColor = TextPrimary
        )
    )
}

// ─── Loading & Error ──────────────────────────────────────────────────────────
@Composable
private fun LoadingDetail() {
    Box(
        modifier         = Modifier
            .fillMaxSize()
            .background(BackgroundPrimary),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = BrandGreen)
    }
}

@Composable
private fun ErrorDetail(message: String, onBack: () -> Unit) {
    Box(
        modifier         = Modifier
            .fillMaxSize()
            .background(BackgroundPrimary),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("😕", fontSize = 48.sp)
            Spacer(Modifier.height(16.dp))
            Text(
                text  = message,
                style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted)
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onBack,
                colors  = ButtonDefaults.buttonColors(containerColor = BrandGreen)
            ) {
                Text("Kembali", color = Color.Black, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}