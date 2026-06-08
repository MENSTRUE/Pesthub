package com.pesthub.ui.screens.scan

import android.Manifest
import android.util.Log
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.accompanist.permissions.*
import com.pesthub.data.model.BoundingBox
import com.pesthub.data.model.DetectionResult
import com.pesthub.data.model.TingkatBahaya
import com.pesthub.ui.screens.detail.PestDetailContent
import com.pesthub.ui.theme.*
import java.util.concurrent.Executors

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun ScanScreen(
    onNavigateBack : () -> Unit,
    onDetailClick  : (String) -> Unit,
    viewModel      : ScanViewModel = hiltViewModel()
) {
    val camPerm = rememberPermissionState(Manifest.permission.CAMERA)

    LaunchedEffect(Unit) {
        if (!camPerm.status.isGranted) camPerm.launchPermissionRequest()
    }

    when {
        camPerm.status.isGranted           -> ScanContent(viewModel, onNavigateBack, onDetailClick)
        camPerm.status.shouldShowRationale -> PermissionRationale { camPerm.launchPermissionRequest() }
        else                               -> PermissionDenied()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScanContent(
    viewModel      : ScanViewModel,
    onNavigateBack : () -> Unit,
    onDetailClick  : (String) -> Unit
) {
    val state          by viewModel.uiState.collectAsState()
    val context        = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor       = remember { Executors.newSingleThreadExecutor() }
    var camera         by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(state.isTorchOn) {
        camera?.cameraControl?.enableTorch(state.isTorchOn)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // ── CameraX Preview ───────────────────────────────────────────────────
        AndroidView(
            factory = { ctx ->
                val preview = PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType          = PreviewView.ScaleType.FILL_CENTER
                }
                ProcessCameraProvider.getInstance(ctx).addListener({
                    val provider    = ProcessCameraProvider.getInstance(ctx).get()
                    val previewUC   = Preview.Builder().build()
                        .also { it.setSurfaceProvider(preview.surfaceProvider) }
                    val analyzer    = ImageAnalysis.Builder()
                        .setTargetResolution(android.util.Size(640, 640))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build()
                        .also { ia ->
                            ia.setAnalyzer(executor) { proxy ->
                                viewModel.analyzeFrame(proxy.toBitmap())
                                proxy.close()
                            }
                        }
                    try {
                        provider.unbindAll()
                        camera = provider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            previewUC,
                            analyzer
                        )
                    } catch (e: Exception) {
                        Log.e("ScanScreen", "Bind error: ${e.message}")
                    }
                }, ContextCompat.getMainExecutor(ctx))
                preview
            },
            modifier = Modifier.fillMaxSize()
        )

        // ── Bounding Box Canvas ───────────────────────────────────────────────
        if (state.detections.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                state.detections.forEach { det ->
                    val bb     = det.boundingBox
                    val sX     = size.width  / 640f
                    val sY     = size.height / 640f
                    val color  = when (det.pestInfo?.tingkatBahayaEnum ?: TingkatBahaya.SEDANG) {
                        TingkatBahaya.AMAN   -> Color(0xFF2ECC71)
                        TingkatBahaya.SEDANG -> Color(0xFFF39C12)
                        TingkatBahaya.TINGGI -> Color(0xFFE74C3C)
                    }
                    drawRoundRect(
                        color        = color,
                        topLeft      = Offset(bb.left * sX, bb.top * sY),
                        size         = Size((bb.right - bb.left) * sX, (bb.bottom - bb.top) * sY),
                        cornerRadius = CornerRadius(8f),
                        style        = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            // Badge label di atas setiap detection
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val w = constraints.maxWidth.toFloat()
                val h = constraints.maxHeight.toFloat()
                state.detections.forEach { det ->
                    val bb   = det.boundingBox
                    val lx   = (bb.left / 640f) * w
                    val ty   = (bb.top  / 640f) * h
                    val conf = (det.confidence * 100).toInt()
                    val col  = when (det.pestInfo?.tingkatBahayaEnum ?: TingkatBahaya.SEDANG) {
                        TingkatBahaya.AMAN   -> Color(0xFF2ECC71)
                        TingkatBahaya.SEDANG -> Color(0xFFF39C12)
                        TingkatBahaya.TINGGI -> Color(0xFFE74C3C)
                    }
                    Surface(
                        shape    = RoundedCornerShape(6.dp),
                        color    = Color.Black.copy(alpha = 0.8f),
                        modifier = Modifier
                            .absoluteOffset(lx.dp / 3f, ty.dp / 3f)
                            .clickable { viewModel.onDetectionTapped(det) }
                    ) {
                        Row(
                            modifier          = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text  = det.pestInfo?.namaIndonesia ?: det.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color      = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text  = "$conf%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color      = col,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }

        // ── Top HUD ───────────────────────────────────────────────────────────
        Row(
            modifier              = Modifier
                .fillMaxWidth()
                .padding(top = 52.dp, start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.65f)
            ) {
                Text(
                    text     = "${state.fps.toInt()} FPS   ${state.detections.size} detected",
                    style    = MaterialTheme.typography.labelMedium.copy(
                        color      = BrandGreen,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HudButton(onClick = { viewModel.toggleTorch() }) {
                    Icon(
                        imageVector        = if (state.isTorchOn) Icons.Default.FlashOn
                        else Icons.Default.FlashOff,
                        contentDescription = "Flash",
                        tint               = if (state.isTorchOn) BrandGreen else Color.White,
                        modifier           = Modifier.size(20.dp)
                    )
                }
                HudButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector        = Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint               = Color.White,
                        modifier           = Modifier.size(20.dp)
                    )
                }
            }
        }

        // ── Bottom hint ───────────────────────────────────────────────────────
        if (state.detections.isEmpty()) {
            Text(
                text      = "Arahkan kamera ke bagian tanaman yang bergejala",
                style     = MaterialTheme.typography.bodyMedium.copy(
                    color      = Color.White,
                    fontWeight = FontWeight.Medium
                ),
                textAlign = TextAlign.Center,
                modifier  = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 100.dp, start = 32.dp, end = 32.dp)
            )
        }

        // ── Detail Bottom Sheet ───────────────────────────────────────────────
        if (state.showDetailSheet && state.selectedPest != null) {
            ModalBottomSheet(
                onDismissRequest = { viewModel.dismissSheet() },
                containerColor   = SurfaceCard,
                shape            = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 4.dp)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(BorderDefault)
                    )
                }
            ) {
                PestDetailContent(
                    pestInfo   = state.selectedPest!!,
                    confidence = state.lastConfidence,
                    onViewFull = {
                        viewModel.dismissSheet()
                        onDetailClick(state.selectedPest!!.label)
                    }
                )
            }
        }
    }
}

@Composable
private fun HudButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        shape    = CircleShape,
        color    = Color.Black.copy(alpha = 0.65f),
        modifier = Modifier
            .size(40.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun PermissionRationale(onRequest: () -> Unit) {
    Box(
        modifier         = Modifier
            .fillMaxSize()
            .background(BackgroundPrimary),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier            = Modifier.padding(32.dp)
        ) {
            Text("📷", fontSize = 64.sp)
            Spacer(Modifier.height(24.dp))
            Text(
                text  = "Izin Kamera Diperlukan",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text      = "PestHub membutuhkan kamera untuk mendeteksi hama dan penyakit tanaman secara real-time.",
                style     = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onRequest,
                colors  = ButtonDefaults.buttonColors(containerColor = BrandGreen)
            ) {
                Text("Berikan Izin", color = Color.Black, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PermissionDenied() {
    Box(
        modifier         = Modifier
            .fillMaxSize()
            .background(BackgroundPrimary),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier            = Modifier.padding(32.dp)
        ) {
            Text("🚫", fontSize = 64.sp)
            Spacer(Modifier.height(16.dp))
            Text(
                text  = "Izin Kamera Ditolak",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text      = "Buka Pengaturan → Aplikasi → PestHub → Izin → aktifkan Kamera.",
                style     = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
                textAlign = TextAlign.Center
            )
        }
    }
}