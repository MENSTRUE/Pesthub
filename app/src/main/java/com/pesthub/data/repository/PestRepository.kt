package com.pesthub.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pesthub.data.model.Gejala
import com.pesthub.data.model.Penanganan
import com.pesthub.data.model.PestInfo
import com.pesthub.data.model.ScanRecord
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PestRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: PestHubDatabase
) {
    private val dao  = db.scanRecordDao()
    private val gson = Gson()
    private var _cache: List<PestInfo>? = null

    // ─── Knowledge Base ───────────────────────────────────────────────────────
    suspend fun getAllPestInfo(): List<PestInfo> = withContext(Dispatchers.IO) {
        _cache ?: loadFromJson().also { _cache = it }
    }

    suspend fun getPestByLabel(label: String): PestInfo? =
        getAllPestInfo().find { it.label == label }

    suspend fun searchPests(query: String): List<PestInfo> {
        val q = query.lowercase().trim()
        if (q.isEmpty()) return getAllPestInfo()
        return getAllPestInfo().filter {
            it.namaIndonesia.lowercase().contains(q) ||
                    it.label.lowercase().contains(q) ||
                    it.namaIlmiah?.lowercase()?.contains(q) == true ||
                    it.deskripsi.lowercase().contains(q)
        }
    }

    suspend fun getPestsByCategory(category: String): List<PestInfo> {
        if (category.equals("Semua", ignoreCase = true)) return getAllPestInfo()
        return getAllPestInfo().filter {
            it.jenis.equals(category, ignoreCase = true)
        }
    }

    // ─── Scan History ─────────────────────────────────────────────────────────
    fun getRecentScans(limit: Int = 5): Flow<List<ScanRecord>> =
        dao.getRecentRecords(limit)

    fun getAllScans(): Flow<List<ScanRecord>> =
        dao.getAllRecords()

    suspend fun saveScanRecord(record: ScanRecord): Long =
        withContext(Dispatchers.IO) { dao.insert(record) }

    suspend fun deleteScanRecord(record: ScanRecord) =
        withContext(Dispatchers.IO) { dao.delete(record) }

    suspend fun clearAllScans() =
        withContext(Dispatchers.IO) { dao.clearAll() }

    // ─── JSON Loader ──────────────────────────────────────────────────────────
    private fun loadFromJson(): List<PestInfo> {
        return try {
            val resId = context.resources.getIdentifier(
                "pest_data", "raw", context.packageName
            )
            val json  = context.resources.openRawResource(resId)
                .bufferedReader().use { it.readText() }
            val type  = object : TypeToken<List<PestInfoJson>>() {}.type
            val raw: List<PestInfoJson> = gson.fromJson(json, type)
            raw.map { it.toDomain() }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}

// ─── JSON intermediate model ──────────────────────────────────────────────────
data class PestInfoJson(
    val label           : String          = "",
    val namaIndonesia   : String          = "",
    val namaIlmiah      : String?         = null,
    val jenis           : String          = "",
    val deskripsi       : String          = "",
    val tingkatBahaya   : String          = "Sedang",
    val waktuKritis     : String?         = null,
    val sumberReferensi : String?         = null,
    val iconEmoji       : String          = "🌱",
    val gejala          : GejalaJson      = GejalaJson(),
    val penanganan      : PenangananJson  = PenangananJson()
) {
    fun toDomain() = PestInfo(
        label           = label,
        namaIndonesia   = namaIndonesia,
        namaIlmiah      = namaIlmiah,
        jenis           = jenis,
        deskripsi       = deskripsi,
        tingkatBahaya   = tingkatBahaya,
        waktuKritis     = waktuKritis,
        sumberReferensi = sumberReferensi,
        iconEmoji       = iconEmoji,
        gejala = Gejala(
            awal   = gejala.awal,
            lanjut = gejala.lanjut,
            parah  = gejala.parah
        ),
        penanganan = Penanganan(
            preventif = penanganan.preventif,
            organik   = penanganan.organik,
            kimia     = penanganan.kimia,
            darurat   = penanganan.darurat
        )
    )
}

data class GejalaJson(
    val awal   : String = "",
    val lanjut : String = "",
    val parah  : String = ""
)

data class PenangananJson(
    val preventif : List<String> = emptyList(),
    val organik   : List<String> = emptyList(),
    val kimia     : List<String> = emptyList(),
    val darurat   : String       = ""
)