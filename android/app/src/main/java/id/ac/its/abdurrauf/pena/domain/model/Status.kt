package id.ac.its.abdurrauf.pena.domain.model

/** Tahap perangkat, sama persis dengan enum di firmware (klasifikasi.h). */
enum class Tahap {
    AMAN, CURIGA, TUMBUKAN, JATUH, ALARM, BATAL, TIDAK_DIKENAL;

    val bahaya: Boolean get() = this == JATUH || this == ALARM

    companion object {
        fun dari(teks: String): Tahap =
            entries.firstOrNull { it.name.equals(teks.trim(), ignoreCase = true) } ?: TIDAK_DIKENAL
    }
}

/** Model domain: tidak tahu apa pun soal JSON, nama field, atau HTTP. */
data class Status(
    val tahap: Tahap,
    val resultanG: Double,
    val miringDeg: Double,
    val sisaKonfirmasiS: Long,
    val jumlahJatuh: Int,
    val jumlahAlarm: Int,
    val jumlahBatal: Int,
    val sensorSiap: Boolean,
    val modeJaringan: String,
    val ip: String,
    val uptimeMs: Long,
)
