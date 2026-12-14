package id.ac.its.abdurrauf.pena.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ac.its.abdurrauf.pena.data.Settings
import id.ac.its.abdurrauf.pena.data.repository.KejadianRepository
import id.ac.its.abdurrauf.pena.data.repository.StatusRepository
import id.ac.its.abdurrauf.pena.ui.beranda.BerandaRoute
import id.ac.its.abdurrauf.pena.ui.perangkat.PerangkatRoute
import id.ac.its.abdurrauf.pena.ui.riwayat.RiwayatRoute
import id.ac.its.abdurrauf.pena.ui.setelan.SetelanRoute
import id.ac.its.abdurrauf.pena.ui.theme.AksenAman
import id.ac.its.abdurrauf.pena.ui.theme.Permukaan
import id.ac.its.abdurrauf.pena.ui.theme.TeksRedup

/**
 * Empat tab sesuai mockup: Beranda, Riwayat, Perangkat, Setelan.
 * Bar bawah digambar sendiri (Row + item) supaya tidak bergantung pada
 * NavigationBarItem; state tab disimpan lewat rememberSaveable.
 */
@Composable
fun PenaApp(
    settings: Settings,
    repository: StatusRepository,
    repositoryKejadian: KejadianRepository,
) {
    var tab by rememberSaveable { mutableStateOf(TAB_BERANDA) }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            when (tab) {
                TAB_RIWAYAT -> RiwayatRoute(repo = repositoryKejadian, onKembali = { tab = TAB_BERANDA })
                TAB_PERANGKAT -> PerangkatRoute(settings = settings, repository = repository)
                TAB_SETELAN -> SetelanRoute(
                    settings = settings,
                    repository = repository,
                    onKembali = { tab = TAB_BERANDA },
                )
                else -> BerandaRoute(repository = repository, repositoryKejadian = repositoryKejadian)
            }
        }

        Surface(color = Permukaan, tonalElevation = 3.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TabItem("Beranda", Icons.Filled.Home, tab == TAB_BERANDA) { tab = TAB_BERANDA }
                TabItem("Riwayat", Icons.Filled.List, tab == TAB_RIWAYAT) { tab = TAB_RIWAYAT }
                TabItem("Perangkat", Icons.Filled.Info, tab == TAB_PERANGKAT) { tab = TAB_PERANGKAT }
                TabItem("Setelan", Icons.Filled.Settings, tab == TAB_SETELAN) { tab = TAB_SETELAN }
            }
        }
    }
}

@Composable
private fun TabItem(
    label: String,
    ikon: ImageVector,
    aktif: Boolean,
    onClick: () -> Unit,
) {
    val warna = if (aktif) AksenAman else TeksRedup
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(ikon, contentDescription = label, tint = warna)
        Text(
            label,
            color = warna,
            fontSize = 11.sp,
            fontWeight = if (aktif) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

private const val TAB_BERANDA = "beranda"
private const val TAB_RIWAYAT = "riwayat"
private const val TAB_PERANGKAT = "perangkat"
private const val TAB_SETELAN = "setelan"
