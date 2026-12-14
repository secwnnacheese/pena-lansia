package id.ac.its.abdurrauf.pena.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Bentuk JSON yang benar-benar dikirim firmware ESP32 pada GET /api/status.
 * Nama field di sini harus sama dengan yang dibentuk snprintf di
 * _firmware/pena_lansia/pena_lansia.ino; kalau firmware berubah, ubah di sini juga.
 */
@Serializable
data class StatusDto(
    @SerialName("tahap") val tahap: String,
    @SerialName("resultan_g") val resultanG: Double,
    @SerialName("miring_deg") val miringDeg: Double,
    @SerialName("sisa_konfirmasi_s") val sisaKonfirmasiS: Long = 0,
    @SerialName("jumlah_jatuh") val jumlahJatuh: Int = 0,
    @SerialName("jumlah_alarm") val jumlahAlarm: Int = 0,
    @SerialName("jumlah_batal") val jumlahBatal: Int = 0,
    @SerialName("ms_sejak_kejadian") val msSejakKejadian: Long = 0,
    @SerialName("sensor_siap") val sensorSiap: Boolean,
    @SerialName("mode_jaringan") val modeJaringan: String,
    @SerialName("ip") val ip: String = "",
    @SerialName("uptime_ms") val uptimeMs: Long,
)

@Serializable
data class RiwayatDto(
    @SerialName("laju_hz") val lajuHz: Int,
    @SerialName("sampel") val sampel: List<List<Int>>,
)

@Serializable
data class AckDto(val ok: Boolean)

@Serializable
data class GalatDto(
    @SerialName("ok") val ok: Boolean = false,
    @SerialName("pesan") val pesan: String = "",
)
