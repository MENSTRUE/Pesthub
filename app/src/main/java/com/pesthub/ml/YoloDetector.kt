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

    // Sesuaikan urutan ini dengan output model.names dari Python!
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
                numThreads = 2        // kurangi thread untuk stabilitas
                useNNAPI   = false
            }
            val model: ByteBuffer = FileUtil.loadMappedFile(context, MODEL_FILE)
            interpreter   = Interpreter(model, options)
            isInitialized = true

            val inShape  = interpreter!!.getInputTensor(0).shape()
            val outShape = interpreter!!.getOutputTensor(0).shape()
            Log.d(TAG, "✅ Model loaded OK")
            Log.d(TAG, "📥 Input  shape: ${inShape.toList()}")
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
            val resized   = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true)
            val processor = ImageProcessor.Builder()
                .add(ResizeOp(INPUT_SIZE, INPUT_SIZE, ResizeOp.ResizeMethod.BILINEAR))
                .build()
            val tensorImg = TensorImage(DataType.FLOAT32).also { it.load(resized) }
            val processed = processor.process(tensorImg)

            // ── Prepare output buffer ─────────────────────────────────────────
            val outShape = interpreter!!.getOutputTensor(0).shape()
            val outBuf   = TensorBuffer.createFixedSize(outShape, DataType.FLOAT32)

            // ── Run inference ─────────────────────────────────────────────────
            interpreter!!.run(processed.buffer.rewind(), outBuf.buffer.rewind())

            val ms  = SystemClock.elapsedRealtime() - t0
            val fps = if (ms > 0) 1000f / ms else 0f

            // ── Parse berdasarkan shape ───────────────────────────────────────
            val dets  = parseOutput(outBuf.floatArray, outShape, bitmap.width, bitmap.height)
            val final = nms(dets).take(MAX_DET)

            Log.d(TAG, "⚡ FPS: ${"%.1f".format(fps)} | Det: ${final.size} | ${ms}ms")
            YoloOutput(detections = final, fps = fps, inferenceMs = ms)

        } catch (e: Exception) {
            Log.e(TAG, "❌ Inference error: ${e.message}")
            e.printStackTrace()
            YoloOutput()
        }
    }

    private fun parseOutput(
        output : FloatArray,
        shape  : IntArray,
        imgW   : Int,
        imgH   : Int
    ): List<DetectionResult> {

        Log.d(TAG, "Shape: ${shape.toList()}, array size: ${output.size}")

        return when {

            // ── Format [1, N, 6]: post-processed
            // tiap baris = [x1, y1, x2, y2, confidence, class_id]
            shape.size == 3 && shape[2] == 6 -> {
                Log.d(TAG, "✅ Format post-processed [1, ${shape[1]}, 6]")
                parsePostProcessed(output, shape[1], imgW, imgH)
            }

            // ── Format [1, N, 5+classes]: post-processed dengan score per class
            shape.size == 3 && shape[2] == (5 + NUM_CLASSES) -> {
                Log.d(TAG, "✅ Format [1, N, 5+classes]")
                parsePostProcessedWithClasses(output, shape[1], imgW, imgH)
            }

            // ── Format [1, 4+classes, 8400]: YOLOv8 raw transposed
            shape.size == 3 && shape[1] == (4 + NUM_CLASSES) -> {
                Log.d(TAG, "✅ Format YOLOv8 raw transposed [1, ${4+NUM_CLASSES}, 8400]")
                parseRawTransposed(output, shape[2], imgW, imgH)
            }

            // ── Format [1, 8400, 4+classes]: YOLOv8 raw normal
            shape.size == 3 && shape[2] == (4 + NUM_CLASSES) -> {
                Log.d(TAG, "✅ Format YOLOv8 raw normal [1, 8400, ${4+NUM_CLASSES}]")
                parseRawNormal(output, shape[1], imgW, imgH)
            }

            else -> {
                Log.w(TAG, "⚠️ Unknown shape ${shape.toList()}, skip")
                emptyList()
            }
        }
    }

    // ── [1, N, 6] = [x1, y1, x2, y2, conf, class_id] ─────────────────────────
    // koordinat sudah dalam skala 0-1 atau piksel — cek dulu dari nilainya
    private fun parsePostProcessed(
        output  : FloatArray,
        numDets : Int,
        imgW    : Int,
        imgH    : Int
    ): List<DetectionResult> {
        val results = mutableListOf<DetectionResult>()

        for (i in 0 until numDets) {
            val base = i * 6
            if (base + 5 >= output.size) break

            val x1   = output[base + 0]
            val y1   = output[base + 1]
            val x2   = output[base + 2]
            val y2   = output[base + 3]
            val conf = output[base + 4]
            val cls  = output[base + 5].toInt()

            if (conf < CONF_THRESHOLD) continue
            if (cls < 0 || cls >= NUM_CLASSES) continue

            // Deteksi apakah koordinat dalam skala [0,1] atau [0,640]
            val scaleX = if (x2 <= 1.0f) imgW.toFloat() else imgW.toFloat() / INPUT_SIZE
            val scaleY = if (y2 <= 1.0f) imgH.toFloat() else imgH.toFloat() / INPUT_SIZE

            val left   = (x1 * scaleX).coerceIn(0f, imgW.toFloat())
            val top    = (y1 * scaleY).coerceIn(0f, imgH.toFloat())
            val right  = (x2 * scaleX).coerceIn(0f, imgW.toFloat())
            val bottom = (y2 * scaleY).coerceIn(0f, imgH.toFloat())

            if (right > left && bottom > top) {
                results.add(
                    DetectionResult(
                        label       = classLabels.getOrElse(cls) { "unknown_$cls" },
                        confidence  = conf,
                        boundingBox = BoundingBox(left, top, right, bottom)
                    )
                )
            }
        }

        Log.d(TAG, "Post-processed: found ${results.size} detections above threshold")
        return results
    }

    // ── [1, N, 5+classes] = [x1, y1, x2, y2, obj_conf, cls0, cls1, ...] ──────
    private fun parsePostProcessedWithClasses(
        output  : FloatArray,
        numDets : Int,
        imgW    : Int,
        imgH    : Int
    ): List<DetectionResult> {
        val results = mutableListOf<DetectionResult>()
        val stride  = 5 + NUM_CLASSES

        for (i in 0 until numDets) {
            val base    = i * stride
            if (base + stride > output.size) break

            val x1      = output[base + 0]
            val y1      = output[base + 1]
            val x2      = output[base + 2]
            val y2      = output[base + 3]
            val objConf = output[base + 4]

            var maxConf  = 0f
            var maxClass = 0
            for (c in 0 until NUM_CLASSES) {
                val s = output[base + 5 + c] * objConf
                if (s > maxConf) { maxConf = s; maxClass = c }
            }

            if (maxConf < CONF_THRESHOLD) continue

            val scaleX = if (x2 <= 1.0f) imgW.toFloat() else imgW.toFloat() / INPUT_SIZE
            val scaleY = if (y2 <= 1.0f) imgH.toFloat() else imgH.toFloat() / INPUT_SIZE

            val left   = (x1 * scaleX).coerceIn(0f, imgW.toFloat())
            val top    = (y1 * scaleY).coerceIn(0f, imgH.toFloat())
            val right  = (x2 * scaleX).coerceIn(0f, imgW.toFloat())
            val bottom = (y2 * scaleY).coerceIn(0f, imgH.toFloat())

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
        return results
    }

    // ── [1, 4+classes, 8400] YOLOv8 raw transposed ───────────────────────────
    private fun parseRawTransposed(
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
            var maxConf = 0f; var maxClass = 0
            for (c in 0 until NUM_CLASSES) {
                val s = output[(4 + c) * numBoxes + i]
                if (s > maxConf) { maxConf = s; maxClass = c }
            }
            if (maxConf < CONF_THRESHOLD) continue
            val left   = ((cx - w / 2f) * imgW).coerceIn(0f, imgW.toFloat())
            val top    = ((cy - h / 2f) * imgH).coerceIn(0f, imgH.toFloat())
            val right  = ((cx + w / 2f) * imgW).coerceIn(0f, imgW.toFloat())
            val bottom = ((cy + h / 2f) * imgH).coerceIn(0f, imgH.toFloat())
            if (right > left && bottom > top) {
                results.add(DetectionResult(
                    label       = classLabels.getOrElse(maxClass) { "unknown_$maxClass" },
                    confidence  = maxConf,
                    boundingBox = BoundingBox(left, top, right, bottom)
                ))
            }
        }
        return results
    }

    // ── [1, 8400, 4+classes] YOLOv8 raw normal ───────────────────────────────
    private fun parseRawNormal(
        output  : FloatArray,
        numBoxes: Int,
        imgW    : Int,
        imgH    : Int
    ): List<DetectionResult> {
        val results = mutableListOf<DetectionResult>()
        val stride  = 4 + NUM_CLASSES
        for (i in 0 until numBoxes) {
            val base = i * stride
            if (base + stride > output.size) break
            val cx = output[base]; val cy = output[base+1]
            val w  = output[base+2]; val h  = output[base+3]
            var maxConf = 0f; var maxClass = 0
            for (c in 0 until NUM_CLASSES) {
                val s = output[base + 4 + c]
                if (s > maxConf) { maxConf = s; maxClass = c }
            }
            if (maxConf < CONF_THRESHOLD) continue
            val left   = ((cx - w/2f) * imgW).coerceIn(0f, imgW.toFloat())
            val top    = ((cy - h/2f) * imgH).coerceIn(0f, imgH.toFloat())
            val right  = ((cx + w/2f) * imgW).coerceIn(0f, imgW.toFloat())
            val bottom = ((cy + h/2f) * imgH).coerceIn(0f, imgH.toFloat())
            if (right > left && bottom > top) {
                results.add(DetectionResult(
                    label       = classLabels.getOrElse(maxClass) { "unknown_$maxClass" },
                    confidence  = maxConf,
                    boundingBox = BoundingBox(left, top, right, bottom)
                ))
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
        val iL = max(a.left, b.left); val iT = max(a.top, b.top)
        val iR = min(a.right, b.right); val iB = min(a.bottom, b.bottom)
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