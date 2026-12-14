package id.ac.its.abdurrauf.pena.ui.setelan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.ac.its.abdurrauf.pena.data.Settings
import id.ac.its.abdurrauf.pena.data.repository.StatusRepository
import id.ac.its.abdurrauf.pena.domain.pesanGalat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SetelanUiState(
    val alamat: String = "",
    val pesan: String? = null,
    val sedangUji: Boolean = false,
    val berhasilUji: Boolean? = null,
)

class SetelanViewModel(
    private val settings: Settings,
    private val repo: StatusRepository,
) : ViewModel() {

    private val _keadaan = MutableStateFlow(SetelanUiState())
    val keadaan: StateFlow<SetelanUiState> = _keadaan.asStateFlow()

    init {
        viewModelScope.launch {
            _keadaan.value = _keadaan.value.copy(alamat = settings.baseUrl())
        }
    }

    fun ubahAlamat(nilai: String) {
        _keadaan.value = _keadaan.value.copy(alamat = nilai, pesan = null, berhasilUji = null)
    }

    fun simpan() {
        viewModelScope.launch {
            val bersih = _keadaan.value.alamat.trim().trimEnd('/')
            if (!bersih.startsWith("http://") && !bersih.startsWith("https://")) {
                _keadaan.value = _keadaan.value.copy(pesan = "Alamat harus dimulai dengan http:// atau https://")
                return@launch
            }
            settings.setBaseUrl(bersih)
            _keadaan.value = _keadaan.value.copy(alamat = bersih, pesan = "Alamat disimpan")
        }
    }

    fun ujiSambungan() {
        viewModelScope.launch {
            _keadaan.value = _keadaan.value.copy(sedangUji = true, pesan = null, berhasilUji = null)
            simpan()
            repo.status()
                .onSuccess {
                    _keadaan.value = _keadaan.value.copy(
                        sedangUji = false,
                        berhasilUji = true,
                        pesan = "Tersambung. Tahap perangkat: ${it.tahap.name}",
                    )
                }
                .onFailure {
                    _keadaan.value = _keadaan.value.copy(
                        sedangUji = false,
                        berhasilUji = false,
                        pesan = "Gagal menyambung. ${pesanGalat(it)}",
                    )
                }
        }
    }
}

class SetelanViewModelFactory(
    private val settings: Settings,
    private val repo: StatusRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        SetelanViewModel(settings, repo) as T
}
