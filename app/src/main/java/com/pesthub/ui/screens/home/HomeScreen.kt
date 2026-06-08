package com.pesthub.ui.screens.home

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Notifications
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.pesthub.data.model.ScanRecord
import com.pesthub.data.model.TingkatBahaya
import com.pesthub.ui.components.SeverityBadge
import com.pesthub.ui.theme.BackgroundPrimary
import com.pesthub.ui.theme.BorderDefault
import com.pesthub.ui.theme.BrandGreen
import com.pesthub.ui.theme.SeverityHigh
import com.pesthub.ui.theme.SeverityModerate
import com.pesthub.ui.theme.SeveritySafe
import com.pesthub.ui.theme.SurfaceCard
import com.pesthub.ui.theme.SurfaceNested
import com.pesthub.ui.theme.TextMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    onScanClick   : () -> Unit,
    onDetailClick : (String) -> Unit,
    viewModel     : HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier            = Modifier
            .fillMaxSize()
            .background(BackgroundPrimary),
        contentPadding      = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item { HomeHeader() }
        item { HeroCta(onClick = onScanClick) }
        item { StatRow(scans = state.recentScans) }
        item {
            Row(
                modifier              = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text(
                    text  = "Riwayat Scan",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (state.recentScans.isNotEmpty()) {
                    Text(
                        text     = "Lihat Semua",
                        style    = MaterialTheme.typography.bodySmall.copy(color = BrandGreen),
                        modifier = Modifier.clickable { }
                    )
                }
            }
        }
        if (state.recentScans.isEmpty()) {
            item { EmptyHistory() }
        } else {
            items(state.recentScans, key = { it.id }) { record ->
                ScanHistoryCard(
                    record   = record,
                    onClick  = { onDetailClick(record.label) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeHeader() {
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 52.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text  = "Selamat Datang,",
                style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted)
            )
            Text(
                text  = "Petani Maju",
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape    = CircleShape,
                color    = SurfaceCard,
                modifier = Modifier
                    .size(44.dp)
                    .border(1.dp, BorderDefault, CircleShape)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("🌿", fontSize = 20.sp)
                }
            }
            Surface(
                shape    = CircleShape,
                color    = SurfaceCard,
                modifier = Modifier
                    .size(44.dp)
                    .border(1.dp, BorderDefault, CircleShape)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector        = Icons.Default.Notifications,
                        contentDescription = "Notifikasi",
                        tint               = TextMuted,
                        modifier           = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroCta(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(BrandGreen, Color(0xFF27AE60))
                )
            )
            .clickable(onClick = onClick)
            .padding(24.dp)
    ) {
        Column {
            Text(
                text  = "Deteksi Hama &\nPenyakit",
                style = MaterialTheme.typography.displayMedium.copy(
                    color      = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text  = "Gunakan AI YOLOv8 untuk identifikasi\nreal-time dan dapatkan solusi lengkap",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = Color.Black.copy(alpha = 0.7f)
                )
            )
            Spacer(Modifier.height(20.dp))
            Surface(
                shape    = RoundedCornerShape(12.dp),
                color    = Color.Black,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier              = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector        = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint               = Color.White,
                        modifier           = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text  = "Mulai Scan Tanaman",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color      = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun StatRow(scans: List<ScanRecord>) {
    val high     = scans.count { TingkatBahaya.from(it.tingkatBahaya) == TingkatBahaya.TINGGI }
    val moderate = scans.count { TingkatBahaya.from(it.tingkatBahaya) == TingkatBahaya.SEDANG }
    val safe     = scans.count { TingkatBahaya.from(it.tingkatBahaya) == TingkatBahaya.AMAN }

    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatCard("Kritis",  high.toString(),     SeverityHigh,     Modifier.weight(1f))
        StatCard("Sedang",  moderate.toString(), SeverityModerate, Modifier.weight(1f))
        StatCard("Aman",    safe.toString(),     SeveritySafe,     Modifier.weight(1f))
    }
}

@Composable
private fun StatCard(
    label    : String,
    value    : String,
    color    : Color,
    modifier : Modifier
) {
    Surface(
        shape    = RoundedCornerShape(14.dp),
        color    = SurfaceCard,
        modifier = modifier.border(1.dp, BorderDefault, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier              = Modifier.padding(14.dp),
            horizontalAlignment   = Alignment.CenterHorizontally
        ) {
            Text(
                text  = value,
                style = MaterialTheme.typography.headlineLarge.copy(
                    color      = color,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text  = label,
                style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
            )
        }
    }
}

@Composable
private fun ScanHistoryCard(
    record  : ScanRecord,
    onClick : () -> Unit,
    modifier: Modifier = Modifier
) {
    val severity = TingkatBahaya.from(record.tingkatBahaya)

    Surface(
        shape    = RoundedCornerShape(16.dp),
        color    = SurfaceCard,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BorderDefault, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier          = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier         = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceNested)
            ) {
                Text(record.iconEmoji, fontSize = 26.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text     = record.namaIndonesia,
                    style    = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text  = formatTimeAgo(record.timestamp),
                    style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                SeverityBadge(tingkatBahaya = severity, compact = true)
                Spacer(Modifier.height(4.dp))
                Icon(
                    imageVector        = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint               = TextMuted,
                    modifier           = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyHistory() {
    Box(
        modifier         = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🌱", fontSize = 52.sp)
            Spacer(Modifier.height(16.dp))
            Text(
                text  = "Belum ada riwayat scan",
                style = MaterialTheme.typography.titleMedium.copy(color = TextMuted)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text  = "Mulai scan tanaman untuk melihat hasil di sini",
                style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
            )
        }
    }
}

private fun formatTimeAgo(ts: Long): String {
    val diff = System.currentTimeMillis() - ts
    return when {
        diff < 60_000      -> "Baru saja"
        diff < 3_600_000   -> "${diff / 60_000} menit yang lalu"
        diff < 86_400_000  -> "${diff / 3_600_000} jam yang lalu"
        diff < 604_800_000 -> "${diff / 86_400_000} hari yang lalu"
        else -> SimpleDateFormat("dd MMM yyyy", Locale("id")).format(Date(ts))
    }
}