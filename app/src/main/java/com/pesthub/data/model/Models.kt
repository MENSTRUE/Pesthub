package com.pesthub.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

// ─── Severity Enum ───────────────────────────────────────────────────────────
enum class TingkatBahaya(val label: String) {
    AMAN("Aman"),
    SEDANG("Sedang"),
    TINGGI("Tinggi");

    companion object {
        fun from(value: String): TingkatBahaya = when (value.lowercase()) {
            "aman"   -> AMAN
            "sedang" -> SEDANG
            "tinggi" -> TINGGI
            else     -> SEDANG
        }
    }
}

// ─── Jenis Enum ──────────────────────────────────────────────────────────────
enum class JenisPest(val label: String) {
    HAMA("Hama"),
    PENYAKIT("Penyakit"),
    SEHAT("Sehat"),
    UNKNOWN("Unknown");

    companion object {
        fun from(value: String): JenisPest = when (value.lowercase()) {
            "hama"     -> HAMA
            "penyakit" -> PENYAKIT
            "sehat"    -> SEHAT
            else       -> UNKNOWN
        }
    }
}

// ─── Gejala ──────────────────────────────────────────────────────────────────
data class Gejala(
    val awal   : String = "",
    val lanjut : String = "",
    val parah  : String = ""
)

// ─── Penanganan ──────────────────────────────────────────────────────────────
data class Penanganan(
    val preventif : List<String> = emptyList(),
    val organik   : List<String> = emptyList(),
    val kimia     : List<String> = emptyList(),
    val darurat   : String       = ""
)

// ─── PestInfo — domain model utama ───────────────────────────────────────────
data class PestInfo(
    val label           : String,
    val namaIndonesia   : String,
    val namaIlmiah      : String?    = null,
    val jenis           : String,
    val deskripsi       : String,
    val tingkatBahaya   : String,
    val waktuKritis     : String?    = null,
    val sumberReferensi : String?    = null,
    val iconEmoji       : String     = "🌱",
    val gejala          : Gejala     = Gejala(),
    val penanganan      : Penanganan = Penanganan()
) {
    val tingkatBahayaEnum: TingkatBahaya
        get() = TingkatBahaya.from(tingkatBahaya)

    val jenisEnum: JenisPest
        get() = JenisPest.from(jenis)
}

// ─── Room Type Converters ─────────────────────────────────────────────────────
class PestConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromGejala(value: Gejala): String = gson.toJson(value)

    @TypeConverter
    fun toGejala(value: String): Gejala =
        gson.fromJson(value, Gejala::class.java)

    @TypeConverter
    fun fromPenanganan(value: Penanganan): String = gson.toJson(value)

    @TypeConverter
    fun toPenanganan(value: String): Penanganan =
        gson.fromJson(value, Penanganan::class.java)

    @TypeConverter
    fun fromStringList(value: List<String>): String = gson.toJson(value)

    @TypeConverter
    fun toStringList(value: String): List<String> =
        gson.fromJson(value, object : TypeToken<List<String>>() {}.type)
}

// ─── ScanRecord — disimpan ke Room database ───────────────────────────────────
@Entity(tableName = "scan_records")
@TypeConverters(PestConverters::class)
data class ScanRecord(
    @PrimaryKey(autoGenerate = true)
    val id            : Long    = 0L,
    val label         : String,
    val namaIndonesia : String,
    val tingkatBahaya : String,
    val confidence    : Float,
    val timestamp     : Long    = System.currentTimeMillis(),
    val imagePath     : String? = null,
    val iconEmoji     : String  = "🌱"
)

// ─── DetectionResult — output sementara dari ML ───────────────────────────────
data class DetectionResult(
    val label       : String,
    val confidence  : Float,
    val boundingBox : BoundingBox,
    val pestInfo    : PestInfo? = null
)

// ─── BoundingBox ─────────────────────────────────────────────────────────────
data class BoundingBox(
    val left   : Float,
    val top    : Float,
    val right  : Float,
    val bottom : Float
) {
    val width : Float get() = right - left
    val height: Float get() = bottom - top
}

// ─── YoloOutput — hasil lengkap satu frame inference ─────────────────────────
data class YoloOutput(
    val detections  : List<DetectionResult> = emptyList(),
    val fps         : Float                 = 0f,
    val inferenceMs : Long                  = 0L
)