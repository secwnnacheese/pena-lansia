package id.ac.its.abdurrauf.pena.ui.beranda

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import id.ac.its.abdurrauf.pena.data.repository.KejadianRepository
import id.ac.its.abdurrauf.pena.data.repository.StatusRepository
import id.ac.its.abdurrauf.pena.domain.model.Tahap
import id.ac.its.abdurrauf.pena.ui.theme.AksenAman
import id.ac.its.abdurrauf.pena.ui.theme.AksenBahaya
import id.ac.its.abdurrauf.pena.ui.theme.AksenWaspada
import id.ac.its.abdurrauf.pena.ui.theme.Permukaan
import id.ac.its.abdurrauf.pena.ui.theme.TeksRedup
import id.ac.its.abdurrauf.pena.ui.theme.TeksUtama

@Composable
fun BerandaRoute(
    repository: StatusRepository,
    repositoryKejadian: KejadianRepository? = null,
) {
    val vm: BerandaViewModel =
        viewModel(factory = BerandaViewModelFactory(repository, repositoryKejadian))
    val keadaan by vm.keadaan.collectAsState()
    BerandaScreen(
        keadaan = keadaan,
        onMuatUlang = vm::muat,
        onBatalkan = vm::batalkanAlarm,
    )
}

@Composable
fun BerandaScreen(
    keadaan: BerandaUiState,
    onMuatUlang: () -> Unit,
    onBatalkan: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            // targetSdk 35 memaksa edge-to-edge: tanpa padding ini, judul
            // tertimpa jam status bar dan tombol kena gesture bar.
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("PENA", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TeksUtama)
            }
            Text("Ibu Sri \u00b7 dapur", fontSize = 14.sp, color = TeksRedup)

            when (keadaan) {
                is BerandaUiState.Memuat -> Row(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) { CircularProgressIndicator(color = AksenAman) }

                is BerandaUiState.Galat -> Kartu {
                    Text("Tidak tersambung", fontWeight = FontWeight.Bold, color = AksenBahaya)
                    Spacer(Modifier.height(6.dp))
                    Text(keadaan.pesan, color = TeksRedup, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onMuatUlang) { Text("Coba lagi") }
                }

                is BerandaUiState.Siap -> {
                    val s = keadaan.status
                    Kartu(warna = if (s.tahap.bahaya) AksenBahaya.copy(alpha = 0.16f) else Permukaan) {
                        Text(
                            teksTahap(s.tahap),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = warnaTahap(s.tahap),
                        )
                        Spacer(Modifier.height(8.dp))
                        Baris("Resultan", "%.2f g".format(s.resultanG))
                        Baris("Kemiringan", "%.0f\u00b0".format(s.miringDeg))
                        Baris("Sisa konfirmasi", if (s.tahap == Tahap.JATUH) "${s.sisaKonfirmasiS} s" else "\u2014")
                        Baris("Sensor", if (s.sensorSiap) "siap" else "tidak menjawab")
                        Baris("Jaringan", s.modeJaringan)
                        Baris("Jatuh / alarm / batal", "${s.jumlahJatuh} / ${s.jumlahAlarm} / ${s.jumlahBatal}")
                    }

                    if (s.tahap.bahaya) {
                        Button(onClick = onBatalkan, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                            Text("Saya aman", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(onClick = onMuatUlang, modifier = Modifier.fillMaxWidth()) {
                            Text("Perbarui status")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Kartu(warna: Color = Permukaan, isi: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = warna,
    ) {
        Column(Modifier.padding(16.dp)) { isi() }
    }
}

@Composable
private fun Baris(label: String, nilai: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = TeksRedup, fontSize = 13.sp)
        Text(nilai, color = TeksUtama, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

private fun teksTahap(t: Tahap): String = when (t) {
    Tahap.AMAN -> "Aman"
    Tahap.CURIGA -> "Curiga"
    Tahap.TUMBUKAN -> "Tumbukan"
    Tahap.JATUH -> "Jatuh terdeteksi"
    Tahap.ALARM -> "ALARM"
    Tahap.BATAL -> "Dibatalkan"
    Tahap.TIDAK_DIKENAL -> "Tahap tidak dikenal"
}

private fun warnaTahap(t: Tahap): Color = when (t) {
    Tahap.AMAN, Tahap.BATAL -> AksenAman
    Tahap.CURIGA, Tahap.TUMBUKAN -> AksenWaspada
    else -> AksenBahaya
}
