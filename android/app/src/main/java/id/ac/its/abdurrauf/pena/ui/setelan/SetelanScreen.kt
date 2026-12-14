package id.ac.its.abdurrauf.pena.ui.setelan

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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import id.ac.its.abdurrauf.pena.data.Settings
import id.ac.its.abdurrauf.pena.data.repository.StatusRepository
import id.ac.its.abdurrauf.pena.ui.theme.AksenAman
import id.ac.its.abdurrauf.pena.ui.theme.AksenBahaya
import id.ac.its.abdurrauf.pena.ui.theme.Permukaan
import id.ac.its.abdurrauf.pena.ui.theme.TeksRedup
import id.ac.its.abdurrauf.pena.ui.theme.TeksUtama

@Composable
fun SetelanRoute(
    settings: Settings,
    repository: StatusRepository,
    onKembali: () -> Unit,
) {
    val vm: SetelanViewModel = viewModel(factory = SetelanViewModelFactory(settings, repository))
    val keadaan by vm.keadaan.collectAsState()
    SetelanScreen(keadaan, vm::ubahAlamat, vm::simpan, vm::ujiSambungan, onKembali)
}

@Composable
fun SetelanScreen(
    keadaan: SetelanUiState,
    onUbah: (String) -> Unit,
    onSimpan: () -> Unit,
    onUji: () -> Unit,
    onKembali: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Setelan", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TeksUtama)
                TextButton(onClick = onKembali) { Text("Kembali") }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = Permukaan) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Alamat perangkat", color = TeksRedup, fontSize = 13.sp)
                    OutlinedTextField(
                        value = keadaan.alamat,
                        onValueChange = onUbah,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("http://192.168.4.1", fontSize = 14.sp) },
                    )
                    Text(
                        "Access point perangkat: http://192.168.4.1  \u00b7  emulator + mock: http://10.0.2.2:8080",
                        color = TeksRedup,
                        fontSize = 12.sp,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = onSimpan) { Text("Simpan") }
                        OutlinedButton(onClick = onUji, enabled = !keadaan.sedangUji) { Text("Uji sambungan") }
                    }

                    if (keadaan.sedangUji) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.height(18.dp), color = AksenAman)
                            Spacer(Modifier.height(4.dp))
                            Text("  Menguji\u2026", color = TeksRedup, fontSize = 13.sp)
                        }
                    }

                    keadaan.pesan?.let { pesan ->
                        val warna = when (keadaan.berhasilUji) {
                            true -> AksenAman
                            false -> AksenBahaya
                            null -> TeksRedup
                        }
                        Text(pesan, color = warna, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
