# _app: Aplikasi Android PENA

Aplikasi keluarga untuk sistem peringatan dini jatuh PENA (ESP32 + MPU-6050).

Penamaan: label aplikasi di launcher dan judul di dalam app = **PENA** (permintaan Bos 12-Des).
Judul proyek, laporan, dan deck tetap **PENA Lansia** — jangan disamakan.
Status per 12-Des-2026: empat layar jalan di emulator dengan tab bawah
(Beranda, Riwayat, Perangkat, Setelan).

## Layar yang sudah ada

| Layar | Isi | Bukti |
|---|---|---|
| Beranda | tahap, resultan, kemiringan, sisa konfirmasi, status sensor, mode jaringan, jumlah kejadian, tombol "Perbarui status" / "Saya aman" | `docs/bukti/beranda-mock.png`, `beranda-galat.png` |
| Riwayat | 100 kejadian terakhir dari Room: waktu, resultan, kemiringan, label `jatuh`/`alarm`/`dibatalkan`, tombol Hapus dan Kembali | `docs/bukti/riwayat.png` |
| Perangkat | IP perangkat dari `/api/status`, alamat dari Setelan, status sambungan, mode jaringan, sensor, tahap, uptime, hitungan kejadian, tombol "Sambung ulang" | `docs/bukti/perangkat.png` |
| Setelan | alamat perangkat (DataStore), validasi skema, tombol Simpan dan Uji sambungan yang memanggil `/api/status` | `docs/bukti/setelan.png`, `setelan-uji.png` |

Diuji juga di ponsel sungguhan 12-Des-2026 malam: APK `dist/PENA-Lansia-0.1.1-debug.apk`,
ponsel tersambung ke AP `PENA-Lansia`, tab Perangkat menampilkan IP 192.168.4.1 dan uptime 25 m 33 s.
Tangkapan layar ponsel: `docs/bukti/hp/hp-beranda-terhubung.jpg`, `hp-perangkat-terhubung.jpg`,
`hp-beranda-galat.jpg`, `hp-perangkat-galat-mentah.jpg` (yang terakhir merekam cacat lama).

Kejadian dicatat otomatis dari Beranda: `KejadianRepository.catatJikaBerubah()` menulis satu
baris hanya ketika tahap berubah menjadi `JATUH` atau `ALARM`, sehingga polling 500 ms tidak
menumpuk baris kembar.

Navigasi: empat tab di `ui/PenaApp.kt` (`rememberSaveable` + `when`), bar bawah digambar
sendiri dengan `Row`. Layar Perangkat menampilkan IP yang dikirim firmware di `/api/status`
(field `ip`, 12-Des-2026) dan alamat yang dipakai dari Setelan. DTO memberi nilai bawaan kosong
supaya jawaban lama tanpa `ip` tidak gagal parse.

## Stack

| Bagian | Pilihan | Alasan |
|---|---|---|
| Bahasa/UI | Kotlin 2.1.0 + Jetpack Compose (BOM 2024.12.01) | satu bahasa, tanpa XML layout |
| Build | AGP 8.7.3, Gradle 8.11.1 (wrapper), compileSdk 35, minSdk 26 | minSdk 26 karena perangkat keluarga masih campuran |
| HTTP | OkHttp 4.12 + kotlinx.serialization 1.7.3 | empat endpoint saja, Retrofit berlebihan |
| Setelan | DataStore Preferences | simpan base URL tanpa build ulang |
| Riwayat | Room 2.6.1 + KSP 2.1.0-1.0.29 | daftar kejadian harus tetap ada saat perangkat mati atau ponsel kehilangan sambungan |
| DI | manual di `MainActivity` | empat objek, Hilt baru masuk kalau dependensi > 5 |
| Tema | Compose Material3, selalu gelap | mengikuti mockup final-0N yang sudah dibekukan |

Paket: `id.ac.its.abdurrauf.pena`.

## Toolchain di mesin ini

- SDK: `~/Data/APP/opt/android-sdk` (cmdline-tools latest, platform 35, build-tools 35.0.0)
- Gradle: `~/Data/APP/opt/gradle/gradle-8.11.1/bin/gradle` (dan `./gradlew` di proyek)
- **JDK wajib 21 yang punya `javac`: `~/Data/APP/opt/jdk-21` (Temurin 21.0.13).**
  `/usr/lib/jvm/java-21-openjdk-amd64` di mesin ini **JRE saja**,
  Gradle gagal dengan `Toolchain ... does not provide the required capabilities: [JAVA_COMPILER]`.
  JDK 25 bawaan sistem juga tidak didukung AGP 8.7. `gradle.properties` sudah memaku
  `org.gradle.java.home` ke JDK Temurin, jadi `./gradlew` jalan tanpa export.
- Emulator: system image `system-images;android-35;google_apis;x86_64`, AVD `pena35`, KVM ada.

`local.properties` berisi `sdk.dir=$HOME/Data/APP/opt/android-sdk`. Berkas ini tidak
di-commit.

## Perintah

```bash
source tools/env.sh                        # set JAVA_HOME (JDK 21), ANDROID_HOME, PATH
./gradlew :app:testDebugUnitTest          # uji JVM (parsing DTO, mapping tahap)
./gradlew :app:assembleDebug              # APK debug
./gradlew :app:installDebug               # pasang ke emulator/ponsel
bash tools/emulator-up.sh                 # AVD pena35 headless + install + screenshot
python3 tools/mock-server.py --port 8080  # kontrak JSON pengganti ESP32
```

Skrip yang ada di `tools/`: `env.sh` (variabel lingkungan), `emulator-up.sh` (buat/jalankan
AVD `pena35`, tunggu `sys.boot_completed`, install, `am start`, `screencap` ke `docs/bukti/`),
dan `mock-server.py`.

Emulator memanggil mock lewat `http://10.0.2.2:8080`; nilai itu disimpan di DataStore saat
pertama diubah, sedangkan bawaan `Settings.BAWAAN` sekarang `http://192.168.4.1` untuk ponsel.
Ponsel sungguhan: ganti base URL ke `http://192.168.4.1` saat tersambung ke AP perangkat.

## Arsitektur

```
data/remote/StatusDto.kt      bentuk JSON firmware (satu sumber kebenaran kontrak)
data/remote/PenaApi.kt        OkHttp + kotlinx.serialization, timeout 3 s
data/Settings.kt              base URL di DataStore
data/repository/StatusRepository.kt   DTO -> model domain, Result<T>
domain/model/Status.kt        model + enum Tahap (sama dengan klasifikasi.h)
ui/beranda/                   ViewModel + StateFlow<UiState> + layar Compose
```

Aturan yang dipegang: DTO tidak pernah bocor ke UI. `Tahap.TIDAK_DIKENAL` tidak pernah
dianggap aman; galat jaringan tampil sebagai pesan yang bisa ditindaklanjuti, bukan diam.

## Pitfall

- **JDK salah = build mati di tahap kompilasi.** Gejalanya `Toolchain ... does not provide the
  required capabilities: [JAVA_COMPILER]` (kalau JAVA_HOME menunjuk JRE 21 sistem) atau
  "Unsupported class file major version" (kalau JDK 25). Pakai `source tools/env.sh`, yang
  mengarah ke `~/Data/APP/opt/jdk-21`. `gradle.properties` juga sudah memakunya.
- ESP32 melayani **HTTP polos**, bukan HTTPS. `network_security_config.xml` hanya
  mengecualikan `192.168.4.1`, `10.0.2.2`, dan `pena-lansia.local`. Jangan ganti ke
  `cleartextTrafficPermitted="true"` global.
- Manifest belum memakai ikon kustom (`android:icon` sengaja dihapus). Jangan menambah
  `@mipmap/ic_launcher` sebelum aset adaptive icon dibuat, build akan gagal.
- `Tahap.dari()` memakai `entries` (Kotlin 1.9+). Jangan kembali ke `values()`.
- Mock server sengaja mengirim `sensor_siap: false` agar jalur "sensor belum ada" ikut teruji
  di UI, bukan hanya jalur senang.

## Verifikasi sebelum bilang selesai

1. `./gradlew :app:testDebugUnitTest` hijau. Hasil 12-Des-2026: `tests="6" failures="0" errors="0"`
   di `app/build/test-results/testDebugUnitTest/`.
2. `./gradlew :app:assembleDebug` sukses, `app/build/outputs/apk/debug/app-debug.apk` 11 MB.
3. Aplikasi jalan di emulator `pena35` (API 35, headless): layar Beranda menampilkan data mock,
   tombol "Perbarui status" bekerja, dan saat mock dimatikan muncul "Tidak tersambung" +
   "Coba lagi". Tangkapan layar: `docs/bukti/beranda-mock.png`, `docs/bukti/beranda-galat.png`.
4. Screenshot diperiksa dengan `vision_analyze` sebelum dianggap bukti. Dua tangkapan di atas
   sudah lolos (tidak ada teks bertumpuk/terpotong).

## Pitfall tampilan (12-Des-2026)

- **targetSdk 35 memaksa edge-to-edge.** Tanpa `Modifier.safeDrawingPadding()`, judul aplikasi
  tertimpa jam status bar dan tombol bawah kena gesture bar. Gejalanya hanya terlihat di
  tangkapan layar, bukan di preview IDE.
- Emulator headless tetap harus `adb shell getprop sys.boot_completed` = 1 sebelum install.
  `adb wait-for-device` saja terlalu cepat.
- `pkill -f mock-server.py` ikut mematikan shell yang menjalankannya (pola cocok dengan cmdline
  sendiri). Matikan lewat port: `fuser -k 8080/tcp`.
- **Pesan galat mentah jangan sampai tampil.** Sebelum 12-Des-2026 tab Perangkat mencetak
  `failed to connect to /192.168.4.1 (port 80) ... after 3000ms` dari OkHttp. Sekarang semua
  kegagalan lewat `domain/PesanGalat.kt`; layar hanya menampilkan kalimat berbahasa Indonesia.
- `NavigationBarItem` dari material3 tidak ter-resolve di setup ini (BOM 2024.12.01 + AGP 8.7.3),
  jadi bar bawah digambar manual dengan `Row` + `clickable`. Jangan import
  `androidx.compose.foundation.layout.weight` — `weight` adalah modifier scope `Column`/`Row`,
  importnya justru memicu error "it is internal in file".
