package id.ac.its.abdurrauf.pena.ui.beranda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.ac.its.abdurrauf.pena.data.repository.KejadianRepository
import id.ac.its.abdurrauf.pena.domain.pesanGalat
import id.ac.its.abdurrauf.pena.data.repository.StatusRepository
import id.ac.its.abdurrauf.pena.domain.model.Status
import id.ac.its.abdurrauf.pena.domain.model.Tahap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface BerandaUiState {
    data object Memuat : BerandaUiState
    data class Siap(val status: Status, val terakhirDetik: Long) : BerandaUiState
    data class Galat(val pesan: String) : BerandaUiState
}

class BerandaViewModel(
    private val repo: StatusRepository,
    private val repositoryKejadian: KejadianRepository? = null,
) : ViewModel() {

    private val _keadaan = MutableStateFlow<BerandaUiState>(BerandaUiState.Memuat)
    val keadaan: StateFlow<BerandaUiState> = _keadaan.asStateFlow()

    private var tahapSebelum: Tahap? = null

    init {
        muat()
    }

    fun muat() {
        viewModelScope.launch {
            _keadaan.value = BerandaUiState.Memuat
            repo.status()
                .onSuccess {
                    repositoryKejadian?.catatJikaBerubah(tahapSebelum, it)
                    tahapSebelum = it.tahap
                    _keadaan.value = BerandaUiState.Siap(it, System.currentTimeMillis() / 1000)
                }
                .onFailure { _keadaan.value = BerandaUiState.Galat(pesanRamah(it)) }
        }
    }

    fun batalkanAlarm() {
        viewModelScope.launch {
            repo.kirimAck()
            muat()
        }
    }

    private fun pesanRamah(t: Throwable): String = pesanGalat(t)
}
