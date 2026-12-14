package id.ac.its.abdurrauf.pena.data.repository

import id.ac.its.abdurrauf.pena.data.Settings
import id.ac.its.abdurrauf.pena.data.remote.PenaApi
import id.ac.its.abdurrauf.pena.domain.model.Tahap
import id.ac.its.abdurrauf.pena.domain.model.Status

interface StatusRepository {
    suspend fun status(): Result<Status>
    suspend fun kirimAck(): Result<Unit>
}

class RemoteStatusRepository(
    private val api: PenaApi,
    private val settings: Settings,
) : StatusRepository {

    override suspend fun status(): Result<Status> = runCatching {
        val dto = api.status(settings.baseUrl())
        Status(
            tahap = Tahap.dari(dto.tahap),
            resultanG = dto.resultanG,
            miringDeg = dto.miringDeg,
            sisaKonfirmasiS = dto.sisaKonfirmasiS,
            jumlahJatuh = dto.jumlahJatuh,
            jumlahAlarm = dto.jumlahAlarm,
            jumlahBatal = dto.jumlahBatal,
            sensorSiap = dto.sensorSiap,
            modeJaringan = dto.modeJaringan,
            ip = dto.ip,
            uptimeMs = dto.uptimeMs,
        )
    }

    override suspend fun kirimAck(): Result<Unit> = runCatching {
        api.ack(settings.baseUrl())
        Unit
    }
}
