package id.ac.its.abdurrauf.pena.data.repository

import id.ac.its.abdurrauf.pena.data.local.Kejadian
import id.ac.its.abdurrauf.pena.data.local.KejadianDao
import id.ac.its.abdurrauf.pena.domain.model.Status
import id.ac.its.abdurrauf.pena.domain.model.Tahap
import kotlinx.coroutines.flow.Flow

interface KejadianRepository {
    fun terbaru(): Flow<List<Kejadian>>
    suspend fun catat(status: Status, dibatalkan: Boolean, catatan: String = "")
    suspend fun hapusSemua()

    /** Catat hanya saat tahap berubah menjadi kejadian; polling tiap 500 ms tidak boleh menumpuk. */
    suspend fun catatJikaBerubah(sebelum: Tahap?, sekarang: Status)
}

class RoomKejadianRepository(private val dao: KejadianDao) : KejadianRepository {

    override fun terbaru(): Flow<List<Kejadian>> = dao.terbaru()

    override suspend fun catat(status: Status, dibatalkan: Boolean, catatan: String) {
        dao.sisipkan(
            Kejadian(
                waktuMs = System.currentTimeMillis(),
                tahap = status.tahap.name,
                resultanG = status.resultanG,
                miringDeg = status.miringDeg,
                dibatalkan = dibatalkan,
                catatan = catatan,
            ),
        )
    }

    override suspend fun hapusSemua() = dao.hapusSemua()

    override suspend fun catatJikaBerubah(sebelum: Tahap?, sekarang: Status) {
        val kejadian = sekarang.tahap == Tahap.JATUH || sekarang.tahap == Tahap.ALARM
        if (!kejadian) return
        if (sebelum == sekarang.tahap) return
        catat(sekarang, dibatalkan = sekarang.tahap == Tahap.ALARM && sekarang.jumlahBatal > 0)
    }
}
