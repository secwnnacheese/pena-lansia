package id.ac.its.abdurrauf.pena.ui.riwayat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import id.ac.its.abdurrauf.pena.data.local.Kejadian
import id.ac.its.abdurrauf.pena.data.repository.KejadianRepository
import id.ac.its.abdurrauf.pena.ui.theme.AksenAman
import id.ac.its.abdurrauf.pena.ui.theme.AksenBahaya
import id.ac.its.abdurrauf.pena.ui.theme.AksenWaspada
import id.ac.its.abdurrauf.pena.ui.theme.Permukaan
import id.ac.its.abdurrauf.pena.ui.theme.TeksRedup
import id.ac.its.abdurrauf.pena.ui.theme.TeksUtama
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RiwayatRoute(repo: KejadianRepository, onKembali: () -> Unit) {
    val vm: RiwayatViewModel = viewModel(factory = RiwayatViewModelFactory(repo))
    val daftar by vm.daftar.collectAsState()
    RiwayatScreen(daftar = daftar, onKembali = onKembali, onHapus = vm::hapusSemua)
}

@Composable
fun RiwayatScreen(
    daftar: List<Kejadian>,
    onKembali: () -> Unit,
    onHapus: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Riwayat", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TeksUtama)
                Row {
                    if (daftar.isNotEmpty()) {
                        TextButton(onClick = onHapus) { Text("Hapus") }
                    }
                    TextButton(onClick = onKembali) { Text("Kembali") }
                }
            }

            if (daftar.isEmpty()) {
                Surface(shape = RoundedCornerShape(16.dp), color = Permukaan) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Belum ada kejadian", color = TeksUtama, fontWeight = FontWeight.Medium)
                        Text(
                            "Kejadian JATUH atau ALARM yang terdeteksi akan tercatat di sini, " +
                                "termasuk yang dibatalkan dengan tombol \"Saya aman\".",
                            color = TeksRedup,
                            fontSize = 13.sp,
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(daftar, key = { it.id }) { k -> BarisKejadian(k) }
                }
            }
        }
    }
}

@Composable
private fun BarisKejadian(k: Kejadian) {
    val warna = when {
        k.dibatalkan -> AksenAman
        k.tahap == "ALARM" -> AksenBahaya
        else -> AksenWaspada
    }
    Surface(shape = RoundedCornerShape(12.dp), color = Permukaan) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(waktu(k.waktuMs), color = TeksUtama, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(
                    "%.2f g \u00b7 %.0f\u00b0".format(k.resultanG, k.miringDeg),
                    color = TeksRedup,
                    fontSize = 12.sp,
                )
            }
            Text(
                if (k.dibatalkan) "dibatalkan" else k.tahap.lowercase(),
                color = warna,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

private val formatWaktu = SimpleDateFormat("dd MMM yyyy \u00b7 HH:mm:ss", Locale("id", "ID"))

private fun waktu(ms: Long): String = formatWaktu.format(Date(ms))
