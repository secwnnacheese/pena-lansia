# PENA Lansia

Sistem peringatan dini jatuh untuk lansia yang tinggal sendiri. ESP32 membaca akselerometer di
sabuk pinggang, memutuskan sendiri apakah kejadiannya jatuh, lalu keluarga melihat status dan
riwayatnya dari aplikasi Android lewat jaringan lokal. Tidak ada cloud, tidak ada akun, tidak ada
data yang keluar dari rumah.

Proyek EAS mata kuliah Teknologi IoT, semester 5.
Abdurrauf Almutawakkil, 2042241115, D4 Teknik Instrumentasi, Fakultas Vokasi ITS.

## Keadaan

Perangkat sudah dirakit dan diuji pada 14 Desember 2026, bukan hanya dirancang. Bus I2C menjawab,
sensor memberi data akselerasi, mesin keadaan mencatat jatuh sungguhan (kemiringan 117 derajat
menetap, disusul alarm), dan aplikasi menampilkan status langsung dari alat.

| Bagian | Keadaan |
|---|---|
| Rangkaian ESP32 + MPU-6050 | jalan, terukur |
| Firmware deteksi dua jalur | jalan, 16/16 unit test lulus |
| Aplikasi Android | 6 layar, 4 tab diuji di ponsel |
| Indikator LED & buzzer | terkabel, belum menyala |
| Arus | masih perhitungan datasheet, belum diukur |

Tangkapan layar dari aplikasi yang tersambung ke alat:

| Beranda (aman) | Beranda (jatuh) | Riwayat |
|---|---|---|
| ![](docs/figures/01-beranda-aman.jpg) | ![](docs/figures/02-beranda-jatuh.jpg) | ![](docs/figures/03-riwayat.jpg) |

## Empat lapis

```
Lapis 1  Persepsi    MPU-6050 di sabuk pinggang (I2C 0x68), tombol "Saya aman" di GPIO14
Lapis 3  Pemrosesan  ESP32 DevKit V1, mesin keadaan, riwayat 6 detik, di dalam alat
Lapis 2  Jaringan    WiFi 2,4 GHz, access point lokal 192.168.4.1, HTTP JSON
Lapis 4  Aplikasi    aplikasi Android keluarga: status, riwayat, tombol konfirmasi
```

Lapis pemrosesan sengaja berada di dalam ESP32. Kalau alat harus menunggu server untuk memutuskan
jatuh, jaringan putus berarti alarm tidak pernah berbunyi.

## Deteksi jatuh

Ada dua jalan menuju keadaan JATUH. Jalur pertama lewat benturan: resultan di atas 2,2 g, lalu
kemiringan di atas 55 derajat menetap 2 detik. Jalur kedua lewat kemiringan saja: sudut berubah
minimal 60 derajat per detik, lalu kemiringan di atas 55 derajat bertahan 3 detik.

Jalur kedua ada karena hasil ukur. Jatuh ke kasur hanya menghasilkan puncak 1,71 g, sementara
ambang benturan menuntut 2,2 g, sehingga rantai lama putus dan kejadian tidak pernah tercatat.

Syarat laju sudut wajib. Tanpa syarat itu, orang yang berbaring (88 derajat) dan tidur miring
(80 derajat) memicu alarm palsu, karena kemiringan saja tidak membedakan tubuh yang jatuh dari
tubuh yang berbaring.

Setelah JATUH, jendela konfirmasi 15 detik terbuka. Lansia menekan tombol di dada, kejadian
ditandai dibatalkan. Kalau jendela habis, alarm lokal menyala dan aplikasi keluarga menampilkan
kejadian.

| Parameter | Nilai | Berkas |
|---|---|---|
| Ambang curiga | 0,60 g | `firmware/klasifikasi.h` |
| Ambang benturan | 2,20 g | `firmware/klasifikasi.h` |
| Ambang miring | 55 derajat | `firmware/klasifikasi.h` |
| Miring menetap (jalur benturan) | 2 detik | `firmware/klasifikasi.h` |
| Miring menetap (tanpa benturan) | 3 detik | `firmware/klasifikasi.h` |
| Laju sudut minimum | 60 derajat/detik | `firmware/klasifikasi.h` |
| Jendela konfirmasi | 15 detik | `firmware/klasifikasi.h` |
| Laju sampel | 100 Hz | `firmware/pena_lansia.ino` |
| Riwayat di memori | 6 detik, 20 Hz | `firmware/pena_lansia.ino` |

## Tabel pin

| Pin ESP32 | Sambungan | Catatan |
|---|---|---|
| GPIO21 | SDA MPU-6050 | `Wire.begin(21, 22, 400000)` |
| GPIO22 | SCL MPU-6050 | 400 kHz terbukti jalan |
| 3V3 | VCC MPU-6050 | sensor dicatu 3,3 V, bukan 5 V |
| GND | GND MPU-6050 | |
| GPIO14 | tombol "Saya aman" | pull-up internal, aktif rendah |
| GPIO25 | buzzer aktif | digerakkan langsung, tanpa transistor |
| GPIO26 | LED hijau | terkabel, belum menyala |
| GPIO27 | LED merah | terkabel, belum menyala |
| VIN | 5 V dari USB | |

Modul yang dipakai tiruan: `WHO_AM_I` menjawab 0x75, bukan 0x68 seperti datasheet. Firmware tidak
lagi menolak modul seperti itu. Inisialisasi menguji data akselerasi harus antara 0,5 g dan 1,5 g,
dan diulang tiap dua detik selama sensor belum siap, jadi kabel yang dibetulkan saat papan hidup
langsung terbaca.

## Kontrak API

Alat membuka access point `PENA-Lansia` (sandi `pena12345`, IP `192.168.4.1`).

```
GET  /api/status   JSON satu objek, dipanggil aplikasi tiap 500 ms
POST /api/ack      konfirmasi "Saya aman" dari aplikasi
GET  /api/history  120 sampel terakhir: [resultan x1000, kemiringan derajat]
```

Contoh `/api/status`:

```json
{"tahap":"AMAN","resultan_g":1.03,"miring_deg":8,"sensor_siap":true,
 "klien":1,"uptime_ms":33415,"mode_jaringan":"access_point","ip":"192.168.4.1"}
```

## Hasil uji

Uji pada alat terpasang, 14 Desember 2026:

| Yang diuji | Hasil |
|---|---|
| Bus I2C | menjawab di 0x68 pada 100 kHz dan 400 kHz |
| Data akselerasi saat diam | resultan 1,02 g |
| Sensor dibalik | 166 derajat |
| Kemiringan menetap | JATUH pada 117 derajat, 59,3 detik sejak boot |
| Jendela konfirmasi habis | ALARM, tercatat di riwayat aplikasi |
| Tombol konfirmasi | kejadian ditandai dibatalkan |

Uji lewat simulasi (`firmware/sim_jatuh.cpp`, menjalankan `klasifikasi.h` yang sama pada 100 Hz
dengan profil berkalibrasi angka ukur): 9 dari 10 skenario jatuh terdeteksi dalam 4,3 sampai 5,0
detik, dan 10 gerakan sehari-hari tidak memicu satu pun alarm palsu. Satu skenario terlewat:
melorot pelan tanpa fase jatuh bebas, yang memang di luar jangkauan satu akselerometer.

Angka simulasi dilaporkan sebagai simulasi, bukan sebagai uji lapangan.

## Struktur repo

```
android/     aplikasi Android (Kotlin, Jetpack Compose)
firmware/    sketch ESP32, mesin keadaan, unit test, simulator
hardware/    skematik perkabelan dan skrip pembuatnya
docs/        laporan 1-4 dan laporan final (PDF)
```

## Build

Aplikasi:

```bash
cd android
echo "sdk.dir=$HOME/Data/APP/opt/android-sdk" > local.properties
./gradlew assembleDebug
# hasil: app/build/outputs/apk/debug/app-debug.apk
```

Firmware (butuh `arduino-cli` dengan core ESP32):

```bash
cd firmware
arduino-cli compile --fqbn "esp32:esp32:esp32" .
arduino-cli upload --fqbn "esp32:esp32:esp32:UploadSpeed=115200" -p /dev/ttyUSB0 .
```

Jangan membuka port serial saat upload berjalan. Dua akses ke `/dev/ttyUSB0` membuat upload gagal
dengan `exit status 1`.

Unit test mesin keadaan (tanpa papan):

```bash
cd firmware
g++ -std=c++17 test_klasifikasi.cpp -o /tmp/test_klasifikasi && /tmp/test_klasifikasi
```

## Yang belum selesai

Arus belum diukur dengan multimeter, jadi tabel anggaran arus di laporan masih perhitungan
datasheet. Indikator LED dan buzzer sudah terkabel tetapi belum menyala pada rakitan, sehingga
keduanya tidak dipakai di uji mana pun. Kalibrasi sudut dengan busur derajat belum dilakukan.
Foto perangkat terpasang menyusul.

## Lisensi

MIT, lihat `LICENSE`.
