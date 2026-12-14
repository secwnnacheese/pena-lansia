package id.ac.its.abdurrauf.pena.ui.beranda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import id.ac.its.abdurrauf.pena.data.repository.KejadianRepository
import id.ac.its.abdurrauf.pena.data.repository.StatusRepository

class BerandaViewModelFactory(
    private val repository: StatusRepository,
    private val repositoryKejadian: KejadianRepository? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        BerandaViewModel(repository, repositoryKejadian) as T
}
