package id.ac.its.abdurrauf.pena.ui.perangkat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.ac.its.abdurrauf.pena.data.Settings
import id.ac.its.abdurrauf.pena.data.repository.StatusRepository
import id.ac.its.abdurrauf.pena.domain.pesanGalat
import id.ac.its.abdurrauf.pena.domain.model.Status
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PerangkatUiState(
    val alamat: String = "",
    val status: Status? = null,
    val memuat: Boolean = true,
    val pesanGalat: String? = null,
)

class PerangkatViewModel(
    private val settings: Settings,
    private val repo: StatusRepository,
) : ViewModel() {

    private val _keadaan = MutableStateFlow(PerangkatUiState())
    val keadaan: StateFlow<PerangkatUiState> = _keadaan.asStateFlow()

    init {
        muat()
    }

    fun muat() {
        viewModelScope.launch {
            _keadaan.value = _keadaan.value.copy(memuat = true, pesanGalat = null)
            val alamat = settings.baseUrl()
            repo.status()
                .onSuccess { _keadaan.value = PerangkatUiState(alamat, it, memuat = false, null) }
                .onFailure {
                    _keadaan.value = PerangkatUiState(
                        alamat = alamat,
                        status = null,
                        memuat = false,
                        pesanGalat = pesanGalat(it),
                    )
                }
        }
    }
}

class PerangkatViewModelFactory(
    private val settings: Settings,
    private val repo: StatusRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        PerangkatViewModel(settings, repo) as T
}
