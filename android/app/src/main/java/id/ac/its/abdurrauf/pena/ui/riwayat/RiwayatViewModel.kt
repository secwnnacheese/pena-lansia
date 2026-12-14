package id.ac.its.abdurrauf.pena.ui.riwayat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.ac.its.abdurrauf.pena.data.local.Kejadian
import id.ac.its.abdurrauf.pena.data.repository.KejadianRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RiwayatViewModel(private val repo: KejadianRepository) : ViewModel() {

    val daftar: StateFlow<List<Kejadian>> = repo.terbaru()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun hapusSemua() {
        viewModelScope.launch { repo.hapusSemua() }
    }
}

class RiwayatViewModelFactory(
    private val repo: KejadianRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = RiwayatViewModel(repo) as T
}
