package com.pesthub.ui.screens.scan

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pesthub.data.model.DetectionResult
import com.pesthub.data.model.PestInfo
import com.pesthub.data.model.ScanRecord
import com.pesthub.data.repository.PestRepository
import com.pesthub.ml.YoloDetector
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class ScanUiState(
    val detections      : List<DetectionResult> = emptyList(),
    val fps             : Float                 = 0f,
    val inferenceMs     : Long                  = 0L,
    val selectedPest    : PestInfo?             = null,
    val showDetailSheet : Boolean               = false,
    val isModelReady    : Boolean               = false,
    val isTorchOn       : Boolean               = false,
    val lastConfidence  : Float                 = 0f
)

@HiltViewModel
class ScanViewModel @Inject constructor(
    private val detector   : YoloDetector,
    private val repository : PestRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    init { initModel() }

    private fun initModel() {
        viewModelScope.launch(Dispatchers.IO) {
            val ready = detector.initialize()
            _uiState.update { it.copy(isModelReady = ready) }
        }
    }

    private var isProcessing = false

    fun analyzeFrame(bitmap: Bitmap) {
        if (!_uiState.value.isModelReady) return
        if (isProcessing) return  // ← SKIP frame kalau masih proses
        isProcessing = true

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val output   = detector.detect(bitmap)
                val enriched = output.detections.map { det ->
                    det.copy(pestInfo = repository.getPestByLabel(det.label))
                }
                withContext(Dispatchers.Main) {
                    _uiState.update { s ->
                        s.copy(
                            detections     = enriched,
                            fps            = output.fps,
                            inferenceMs    = output.inferenceMs,
                            lastConfidence = enriched.maxOfOrNull { it.confidence } ?: 0f
                        )
                    }
                }
                enriched.firstOrNull { it.confidence >= 0.7f }?.let { det ->
                    det.pestInfo?.let { info ->
                        repository.saveScanRecord(
                            ScanRecord(
                                label         = info.label,
                                namaIndonesia = info.namaIndonesia,
                                tingkatBahaya = info.tingkatBahaya,
                                confidence    = det.confidence,
                                iconEmoji     = info.iconEmoji
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e("ScanViewModel", "Frame error: ${e.message}")
            } finally {
                isProcessing = false  // ← reset setelah selesai
            }
        }
    }

    fun onDetectionTapped(det: DetectionResult) {
        viewModelScope.launch {
            val info = det.pestInfo ?: repository.getPestByLabel(det.label)
            _uiState.update { it.copy(selectedPest = info, showDetailSheet = info != null) }
        }
    }

    fun dismissSheet() {
        _uiState.update { it.copy(showDetailSheet = false, selectedPest = null) }
    }

    fun toggleTorch() {
        _uiState.update { it.copy(isTorchOn = !it.isTorchOn) }
    }

    override fun onCleared() {
        super.onCleared()
        detector.close()
    }
}