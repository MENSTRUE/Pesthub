package com.pesthub.ml

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import com.pesthub.data.model.BoundingBox
import com.pesthub.data.model.DetectionResult
import com.pesthub.data.model.YoloOutput
import dagger.hilt.android.qualifiers.ApplicationContext
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.common.FileUtil
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.support.image.ops.ResizeOp
import org.tensorflow.lite.support.tensorbuffer.TensorBuffer
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

@Singleton
class YoloDetector @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG            = "YoloDetector"
        private const val MODEL_FILE     = "yolov8s.tflite"
        private const val INPUT_SIZE     = 640
        private const val NUM_CLASSES    = 53
        private const val CONF_THRESHOLD = 0.35f
        private const val IOU_THRESHOLD  = 0.45f
        private const val MAX_DET        = 10
    }

    private var interpreter  : Interpreter? = null
    private var isInitialized: Boolean      = false

    // ── Cek dulu label dari model.names di Python sebelum build! ──────────────
    // Jalankan: from ultralytics import YOLO; m=YOLO("yolo26n.pt"); print(m.names)
    val classLabels = listOf(
        "busuk_buah_antraknosa", "kutu_daun_persik", "tanaman_sehat",
        "bercak_daun_cercospora", "lalat_buah", "tungau_merah",
        "hawar_daun_phytophthora", "ulat_grayak", "layu_fusarium",
        "busuk_pangkal_batang", "embun_tepung", "thrips",
        "kutu_putih_tepung", "karat_daun", "virus_kuning",
        "belalang_kembara", "ulat_perusak_daun", "busuk_akar",
        "bercak_bakteri", "nematoda_akar", "hawar_bakteri",
        "wereng_coklat", "penggerek_batang_padi", "walang_sangit",
        "hawar_daun_padi", "sundep", "blas_daun",
        "tikus_sawah", "kepik_hijau", "penyakit_mosaic",
        "ulat_buah_tomat", "kutu_kebul", "penyakit_downy_mildew",
        "bercak_coklat", "penggerek_jagung", "busuk_tongkol",
        "hawar_upih_daun", "grayak_tomat", "antraknosa_mangga",
        "kutu_sisik", "busuk_buah_pisang", "phytoplasma",
        "busuk_buah_pepaya", "embun_jelaga", "layu_bakteri",
        "penggerek_polong", "busuk_kering", "tungro",
        "bercak_ungu_bawang", "busuk_umbi_bawang", "bercak_daun_jagung",
        "penyakit_layu_cabai", "alternaria_tomat"
    )

    fun initialize(): Boolean {
        return try {
            val options = Interpreter.Options().apply {
                numThreads = 4
                useNNAPI   = false
            }
            val model: ByteBuffer = FileUtil.loadMappedFile(context, MODEL_FILE)
            interpreter   = Interpreter(model, options)
            isInitialized = true

            // Log input/output shape untuk debugging
            val inShape  = interpreter!!.getInputTensor(0).shape()
            val outShape = interpreter!!.getOutputTensor(0).shape()
            Log.d(TAG, "✅ Model loaded OK")
            Log.d(TAG, "📥 Input shape : ${inShape.toList()}")
            Log.d(TAG, "📤 Output shape: ${outShape.toList()}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "❌ Model load FAILED: ${e.message}")
            false
        }
    }

    fun detect(bitmap: Bitmap): YoloOutput {
        if (!isInitialized || interpreter == null) return YoloOutput()
        val t0 = SystemClock.elapsedRealtime()

        return try {
            // ── Preprocess ────────────────────────────────────────────────────
            val processor = ImageProcessor.Builder()
                .add(ResizeOp(INPUT_SIZE, INPUT_SIZE, ResizeOp.ResizeMethod.BILINEAR))
                .build()
            val tensorImg = TensorImage(DataType.FLOAT32).also { it.load(bitmap) }
            val processed = processor.process(tensorImg)

            // ── Run inference ─────────────────────────────────────────────────
            val outShape = interpreter!!.getOutputTensor(0).shape()
            Log.d(TAG, "Output shape saat inference: ${outShape.toList()}")

            val outBuf = TensorBuffer.createFixedSize(outShape, DataType.FLOAT32)
            interpreter!!.run(processed.buffer, outBuf.buffer.rewind())

            val ms   = SystemClock.elapsedRealtime() - t0
            val fps  = if (ms > 0) 1000f / ms else 0f

            // ── Parse output ──────────────────────────────────────────────────
            val dets  = parseYoloOutput(outBuf.floatArray, outShape, bitmap.width, bitmap.height)
            val final = nms(dets).take(MAX_DET)

            Log.d(TAG, "⚡ FPS: $fps | Deteksi: ${final.size} | Waktu: ${ms}ms")
            YoloOutput(detections = final, fps = fps, inferenceMs = ms)

        } catch (e: Exception) {
            Log.e(TAG, "❌ Inference error: ${e.message}")
            YoloOutput()
        }
    }

    private fun parseYoloOutput(
        output  : FloatArray,
        shape   : IntArray,
        imgW    : Int,
        imgH    : Int
    ): List<DetectionResult> {
        val results = mutableListOf<DetectionResult>()

        // YOLOv8 output bisa [1, 4+classes, numBoxes] atau [1, numBoxes, 4+classes]
        // shape[1] dan shape[2] menentukan layout
        val dim1 = shape[1]
        val dim2 = shape[2]

        Log.d(TAG, "Parse output - dim1: $dim1, dim2: $dim2, NUM_CLASSES: $NUM_CLASSES")

        return when {
            // Layout: [1, 4+NUM_CLASSES, numBoxes] — YOLOv8 default TFLite export
            dim1 == (4 + NUM_CLASSES) -> {
                Log.d(TAG, "Layout: [1, ${4+NUM_CLASSES}, $dim2] — transposed")
                parseTransposed(output, dim2, imgW, imgH)
            }
            // Layout: [1, numBoxes, 4+NUM_CLASSES]
            dim2 == (4 + NUM_CLASSES) -> {
                Log.d(TAG, "Layout: [1, $dim1, ${4+NUM_CLASSES}] — normal")
                parseNormal(output, dim1, imgW, imgH)
            }
            // Fallback — coba transposed dulu
            else -> {
                Log.w(TAG, "⚠️ Shape tidak dikenali, coba transposed: $dim1 x $dim2")
                parseTransposed(output, dim2, imgW, imgH)
            }
        }
    }

    // Layout [1, 4+classes, numBoxes] — default YOLOv8 TFLite
    private fun parseTransposed(
        output  : FloatArray,
        numBoxes: Int,
        imgW    : Int,
        imgH    : Int
    ): List<DetectionResult> {
        val results = mutableListOf<DetectionResult>()

        for (i in 0 until numBoxes) {
            val cx = output[0 * numBoxes + i]
            val cy = output[1 * numBoxes + i]
            val w  = output[2 * numBoxes + i]
            val h  = output[3 * numBoxes + i]

            var maxConf  = 0f
            var maxClass = 0
            for (c in 0 until NUM_CLASSES) {
                val conf = output[(4 + c) * numBoxes + i]
                if (conf > maxConf) {
                    maxConf  = conf
                    maxClass = c
                }
            }

            if (maxConf >= CONF_THRESHOLD) {
                val left   = ((cx - w / 2f) * imgW).coerceIn(0f, imgW.toFloat())
                val top    = ((cy - h / 2f) * imgH).coerceIn(0f, imgH.toFloat())
                val right  = ((cx + w / 2f) * imgW).coerceIn(0f, imgW.toFloat())
                val bottom = ((cy + h / 2f) * imgH).coerceIn(0f, imgH.toFloat())

                if (right > left && bottom > top) {
                    results.add(
                        DetectionResult(
                            label       = classLabels.getOrElse(maxClass) { "unknown_$maxClass" },
                            confidence  = maxConf,
                            boundingBox = BoundingBox(left, top, right, bottom)
                        )
                    )
                }
            }
        }
        return results
    }

    // Layout [1, numBoxes, 4+classes]
    private fun parseNormal(
        output  : FloatArray,
        numBoxes: Int,
        imgW    : Int,
        imgH    : Int
    ): List<DetectionResult> {
        val results  = mutableListOf<DetectionResult>()
        val stride   = 4 + NUM_CLASSES

        for (i in 0 until numBoxes) {
            val base = i * stride
            val cx   = output[base + 0]
            val cy   = output[base + 1]
            val w    = output[base + 2]
            val h    = output[base + 3]

            var maxConf  = 0f
            var maxClass = 0
            for (c in 0 until NUM_CLASSES) {
                val conf = output[base + 4 + c]
                if (conf > maxConf) {
                    maxConf  = conf
                    maxClass = c
                }
            }

            if (maxConf >= CONF_THRESHOLD) {
                val left   = ((cx - w / 2f) * imgW).coerceIn(0f, imgW.toFloat())
                val top    = ((cy - h / 2f) * imgH).coerceIn(0f, imgH.toFloat())
                val right  = ((cx + w / 2f) * imgW).coerceIn(0f, imgW.toFloat())
                val bottom = ((cy + h / 2f) * imgH).coerceIn(0f, imgH.toFloat())

                if (right > left && bottom > top) {
                    results.add(
                        DetectionResult(
                            label       = classLabels.getOrElse(maxClass) { "unknown_$maxClass" },
                            confidence  = maxConf,
                            boundingBox = BoundingBox(left, top, right, bottom)
                        )
                    )
                }
            }
        }
        return results
    }

    private fun nms(dets: List<DetectionResult>): List<DetectionResult> {
        val sorted = dets.sortedByDescending { it.confidence }.toMutableList()
        val kept   = mutableListOf<DetectionResult>()
        while (sorted.isNotEmpty()) {
            val best = sorted.removeAt(0)
            kept.add(best)
            sorted.removeAll { iou(best.boundingBox, it.boundingBox) >= IOU_THRESHOLD }
        }
        return kept
    }

    private fun iou(a: BoundingBox, b: BoundingBox): Float {
        val iL    = max(a.left, b.left)
        val iT    = max(a.top, b.top)
        val iR    = min(a.right, b.right)
        val iB    = min(a.bottom, b.bottom)
        val inter = max(0f, iR - iL) * max(0f, iB - iT)
        val union = a.width * a.height + b.width * b.height - inter
        return if (union <= 0f) 0f else inter / union
    }

    fun close() {
        interpreter?.close()
        interpreter   = null
        isInitialized = false
    }
}