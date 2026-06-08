package com.pesthub.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pesthub.data.model.TingkatBahaya
import com.pesthub.ui.theme.BorderDefault
import com.pesthub.ui.theme.BrandGreen
import com.pesthub.ui.theme.SeverityHigh
import com.pesthub.ui.theme.SeverityHighContainer
import com.pesthub.ui.theme.SeverityModerate
import com.pesthub.ui.theme.SeverityModerateContainer
import com.pesthub.ui.theme.SeveritySafe
import com.pesthub.ui.theme.SeveritySafeContainer
import com.pesthub.ui.theme.SurfaceCard
import com.pesthub.ui.theme.SurfaceNested
import com.pesthub.ui.theme.TextMuted
import com.pesthub.ui.theme.TextSecondary

// ─── Severity Badge ───────────────────────────────────────────────────────────
@Composable
fun SeverityBadge(
    tingkatBahaya : TingkatBahaya,
    modifier      : Modifier = Modifier,
    compact       : Boolean  = false
) {
    val (bg, textColor, label) = when (tingkatBahaya) {
        TingkatBahaya.AMAN   -> Triple(SeveritySafeContainer,     SeveritySafe,     "Aman")
        TingkatBahaya.SEDANG -> Triple(SeverityModerateContainer,  SeverityModerate, "Sedang")
        TingkatBahaya.TINGGI -> Triple(SeverityHighContainer,      SeverityHigh,     "Tinggi")
    }
    Surface(
        shape    = RoundedCornerShape(50),
        color    = bg,
        modifier = modifier
    ) {
        Text(
            text  = label,
            color = textColor,
            style = if (compact)
                MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            else
                MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 12.dp,
                vertical   = if (compact) 3.dp else 5.dp
            )
        )
    }
}

// ─── Category Badge ───────────────────────────────────────────────────────────
@Composable
fun CategoryBadge(jenis: String, modifier: Modifier = Modifier) {
    val (bg, textColor) = when (jenis.lowercase()) {
        "hama"     -> Pair(Color(0xFF1A2A3A), Color(0xFF5DADE2))
        "penyakit" -> Pair(Color(0xFF2A1A2A), Color(0xFFBB8FCE))
        "sehat"    -> Pair(SeveritySafeContainer, SeveritySafe)
        else       -> Pair(SurfaceNested, TextMuted)
    }
    Surface(
        shape    = RoundedCornerShape(50),
        color    = bg,
        modifier = modifier
    ) {
        Text(
            text  = jenis,
            color = textColor,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

// ─── Section Card ─────────────────────────────────────────────────────────────
@Composable
fun SectionCard(
    title   : String,
    modifier: Modifier = Modifier,
    content : @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape    = RoundedCornerShape(16.dp),
        color    = SurfaceNested,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text  = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.2.sp,
                    color         = TextMuted
                )
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

// ─── Bullet Item ──────────────────────────────────────────────────────────────
@Composable
fun BulletItem(
    text     : String,
    modifier : Modifier = Modifier,
    dotColor : Color    = BrandGreen
) {
    Row(
        modifier              = modifier.fillMaxWidth(),
        verticalAlignment     = Alignment.Top,
        horizontalArrangement = Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp, end = 10.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text     = text,
            style    = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}

// ─── Treatment Section (Preventif / Organik / Kimia) ─────────────────────────
@Composable
fun TreatmentSection(
    title      : String,
    items      : List<String>,
    accentColor: Color,
    modifier   : Modifier = Modifier
) {
    Surface(
        shape    = RoundedCornerShape(14.dp),
        color    = SurfaceCard,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = accentColor.copy(alpha = 0.3f),
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text  = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color      = accentColor
                    )
                )
            }
            Spacer(Modifier.height(10.dp))
            items.forEachIndexed { i, item ->
                if (i > 0) Spacer(Modifier.height(8.dp))
                BulletItem(text = item, dotColor = accentColor)
            }
        }
    }
}

// ─── Darurat Banner ──────────────────────────────────────────────────────────
@Composable
fun DaruratBanner(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF3D0D0D), Color(0xFF5C1010))
                )
            )
            .border(1.dp, SeverityHigh.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("⚠️", fontSize = 18.sp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text  = "PROTOKOL DARURAT",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color         = SeverityHigh,
                        letterSpacing = 1.sp
                    )
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text  = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color      = TextSecondary,
                    lineHeight = 22.sp
                )
            )
        }
    }
}

// ─── Gejala Stage Item ────────────────────────────────────────────────────────
@Composable
fun GejalaStageItem(
    stage      : String,
    text       : String,
    stageColor : Color,
    modifier   : Modifier = Modifier
) {
    Row(
        modifier          = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = stageColor.copy(alpha = 0.15f)
        ) {
            Text(
                text  = stage,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color      = stageColor
                ),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text     = text,
            style    = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}

// ─── Divider ─────────────────────────────────────────────────────────────────
@Composable
fun PestHubDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(BorderDefault)
    )
}

// ─── Emoji Icon Box ───────────────────────────────────────────────────────────
@Composable
fun EmojiIcon(
    emoji    : String,
    size     : Dp      = 48.dp,
    modifier : Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier         = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceNested)
    ) {
        Text(
            text     = emoji,
            fontSize = (size.value * 0.5f).sp
        )
    }
}