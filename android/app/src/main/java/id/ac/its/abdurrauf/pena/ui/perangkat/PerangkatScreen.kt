package id.ac.its.abdurrauf.pena.ui.perangkat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import id.ac.its.abdurrauf.pena.data.Settings
import id.ac.its.abdurrauf.pena.data.repository.StatusRepository
import id.ac.its.abdurrauf.pena.ui.theme.AksenAman
import id.ac.its.abdurrauf.pena.ui.theme.AksenBahaya
import id.ac.its.abdurrauf.pena.ui.theme.Permukaan
import id.ac.its.abdurrauf.pena.ui.theme.TeksRedup
import id.ac.its.abdurrauf.pena.ui.theme.TeksUtama

@Composable
fun PerangkatRoute(settings: Settings, repository: StatusRepository) {
    val vm: PerangkatViewModel = viewModel(factory = PerangkatViewModelFactory(settings, repository))
    val keadaan by vm.keadaan.collectAsState()
    PerangkatScreen(keadaan, vm::muat)
}

@Composable
fun PerangkatScreen(keadaan: PerangkatUiState, onMuatUlang: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Perangkat", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TeksUtama)

            Surface(shape = RoundedCornerShape(16.dp), color = Permukaan) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Alamat", color = TeksRedup, fontSize = 13.sp)
                        Text(keadaan.alamat, color = TeksUtama, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }

                    if (keadaan.memuat) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(60.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) { CircularProgressIndicator(color = AksenAman) }
                    } else {
                        val s = keadaan.status
                        if (s == null) {
                            Text(
                                keadaan.pesanGalat ?: "Perangkat tidak menjawab.",
                                color = AksenBahaya,
                                fontSize = 13.sp,
                            )
                        } else {
                            Baris("Status sambungan", "terhubung")
                            Baris("IP perangkat", if (s.ip.isBlank()) "\u2014" else s.ip)
                            Baris("Mode jaringan", s.modeJaringan)
                            Baris("Sensor", if (s.sensorSiap) "siap" else "tidak menjawab")
                            Baris("Tahap saat ini", s.tahap.name.lowercase())
                            Baris("Uptime perangkat", uptime(s.uptimeMs))
                            Baris("Jatuh / alarm / batal", "${s.jumlahJatuh} / ${s.jumlahAlarm} / ${s.jumlahBatal}")
                        }
                    }
                }
            }

            OutlinedButton(onClick = onMuatUlang, modifier = Modifier.fillMaxWidth()) {
                Text("Sambung ulang")
            }

            Text(
                "Alamat diambil dari Setelan; IP perangkat dikirim langsung oleh firmware pada /api/status.",
                color = TeksRedup,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun Baris(label: String, nilai: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = TeksRedup, fontSize = 13.sp)
        Text(nilai, color = TeksUtama, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

/** Uptime dari firmware dalam milidetik; ditampilkan sebagai jam:menit:detik. */
private fun uptime(ms: Long): String {
    val detik = ms / 1000
    val j = detik / 3600
    val m = (detik % 3600) / 60
    val d = detik % 60
    return if (j > 0) "%d j %d m %d s".format(j, m, d) else "%d m %d s".format(m, d)
}
