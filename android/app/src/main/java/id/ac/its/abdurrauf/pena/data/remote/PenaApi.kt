package id.ac.its.abdurrauf.pena.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Klien HTTP ke perangkat. Sengaja tanpa Retrofit: hanya empat jalur, dan
 * OkHttp + kotlinx.serialization sudah cukup. Timeout pendek karena perangkat
 * ada di jaringan lokal; kalau lambat, memang sedang bermasalah.
 */
class PenaApi(
    private val klien: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun status(baseUrl: String): StatusDto = withContext(Dispatchers.IO) {
        ambil("$baseUrl/api/status")
    }

    suspend fun riwayat(baseUrl: String): RiwayatDto = withContext(Dispatchers.IO) {
        ambil("$baseUrl/api/history")
    }

    suspend fun ack(baseUrl: String): AckDto = withContext(Dispatchers.IO) {
        val permintaan = Request.Builder()
            .url("$baseUrl/api/ack")
            .post("".toRequestBody("application/json".toMediaType()))
            .build()
        klien.newCall(permintaan).execute().use { jawaban ->
            val badan = jawaban.body?.string().orEmpty()
            if (!jawaban.isSuccessful) throw IOException("HTTP ${jawaban.code}: ${badan.take(120)}")
            json.decodeFromString<AckDto>(badan)
        }
    }

    private inline fun <reified T> ambil(url: String): T {
        val permintaan = Request.Builder().url(url).get().build()
        klien.newCall(permintaan).execute().use { jawaban ->
            val badan = jawaban.body?.string().orEmpty()
            if (!jawaban.isSuccessful) throw IOException("HTTP ${jawaban.code}: ${badan.take(120)}")
            return json.decodeFromString<T>(badan)
        }
    }
}
