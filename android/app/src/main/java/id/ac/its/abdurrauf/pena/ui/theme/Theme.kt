package id.ac.its.abdurrauf.pena.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Palet diambil dari desain yang sudah dibekukan (mockup final-0N).
val Latar = Color(0xFF0B0F14)
val Permukaan = Color(0xFF141B23)
val PermukaanTinggi = Color(0xFF1C2530)
val TeksUtama = Color(0xFFF2F5F8)
val TeksRedup = Color(0xFF9AA7B4)
val AksenAman = Color(0xFF35C56B)
val AksenWaspada = Color(0xFFE8A317)
val AksenBahaya = Color(0xFFE5484D)

private val SkemaGelap = darkColorScheme(
    primary = AksenAman,
    onPrimary = Latar,
    secondary = AksenWaspada,
    error = AksenBahaya,
    background = Latar,
    onBackground = TeksUtama,
    surface = Permukaan,
    onSurface = TeksUtama,
    surfaceVariant = PermukaanTinggi,
    onSurfaceVariant = TeksRedup,
)

@Composable
fun PenaTheme(
    @Suppress("UNUSED_PARAMETER") gelap: Boolean = isSystemInDarkTheme(),
    konten: @Composable () -> Unit,
) {
    // Aplikasi keluarga lansia sengaja selalu gelap: satu tema, tidak ada kejutan
    // warna saat malam, dan kontras merah "JATUH" tetap paling menonjol.
    MaterialTheme(colorScheme = SkemaGelap, content = konten)
}
