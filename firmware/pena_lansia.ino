/*
 * PENA Lansia — firmware ESP32 DevKit V1
 * Sistem peringatan dini jatuh untuk lansia yang tinggal sendiri.
 *
 * Papan  : ESP32 DevKit V1 (ESP32-WROOM-32, 4 MB flash)
 * Sensor : MPU-6050 (I2C 0x68, GPIO21 SDA / GPIO22 SCL, 400 kHz, ±4 g = 8192 LSB/g)
 * Tombol : GPIO14, pull-up internal, ditekan = LOW
 * LED    : GPIO26 hijau (AMAN), GPIO27 merah (JATUH/ALARM), GPIO2 bawaan board
 * Buzzer : GPIO25 aktif, digital HIGH = berbunyi
 *
 * Logika empat tahap (CURIGA -> TUMBUKAN -> JATUH -> ALARM) ada di
 * klasifikasi.h, header murni C++ yang juga dipakai uji host test_klasifikasi.cpp.
 *
 * Catatan jujur: kode ini terbukti KOMPILASI untuk esp32:esp32:esp32,
 * belum pernah di-flash ke papan dan belum pernah membaca sensor sungguhan.
 * Ambang adalah parameter desain, bukan hasil pengukuran.
 */

#include <Wire.h>
#include <WiFi.h>
#include <WebServer.h>

#include "klasifikasi.h"

// ---------------------------------------------------------------- konfigurasi
static const uint8_t PIN_LED_HIJAU = 26;
static const uint8_t PIN_LED_MERAH = 27;
static const uint8_t PIN_BUZZER    = 25;
static const uint8_t PIN_TOMBOL    = 14;
static const uint8_t PIN_LED_PAPAN = 2;

static const uint8_t MPU_ADDR       = 0x68;
static const uint8_t REG_PWR_MGMT_1 = 0x6B;
static const uint8_t REG_CONFIG     = 0x1A;
static const uint8_t REG_ACCEL_XOUT = 0x3B;
static const uint8_t REG_WHO_AM_I   = 0x75;
static const uint8_t REG_ACCEL_CFG  = 0x1C;
static const uint8_t REG_GYRO_CFG   = 0x1B;

static const uint32_t PERIODE_SAMPEL_MS = 10;    // 100 Hz
static const uint32_t PERIODE_STATUS_MS = 500;
static const uint32_t RIWAYAT_MS        = 6000;  // riwayat 6 detik
static const uint16_t RIWAYAT_N         = RIWAYAT_MS / PERIODE_SAMPEL_MS;

static const float LSB_PER_G = 8192.0f;  // ACCEL_CONFIG ±4 g

// Ganti sebelum dipakai di lapangan. Ditulis di sini karena perangkat hanya
// berjalan di jaringan rumah, tanpa internet dan tanpa TLS.
static const char *SSID_STA = "ISI_SSID_RUMAH";
static const char *PASS_STA = "ISI_SANDI_RUMAH";
static const char *SSID_AP  = "PENA-Lansia";
static const char *PASS_AP  = "pena12345";  // minimal 8 karakter

// ------------------------------------------------------------------- keadaan
struct Sampel {
  uint16_t resultanMg;  // resultan percepatan, mili-g
  int16_t  miringDeg;   // sudut terhadap posisi tegak, derajat
};

static Sampel   riwayat[RIWAYAT_N];
static uint16_t kepalaRiwayat = 0;
static uint16_t jumlahRiwayat = 0;

static pena::Klasifikasi klasifikasi;

static uint32_t tSampelTerakhir = 0;
static uint32_t tStatusTerakhir = 0;

static float    resultanG = 1.0f;
static float    miringDeg = 0.0f;
static uint16_t jumlahJatuh = 0;
static uint16_t jumlahBatal = 0;
static uint16_t jumlahAlarm = 0;
static uint32_t tKejadianTerakhir = 0;
static bool     sensorSiap = false;
static uint32_t tCobaSensor = 0;
static bool     gunakanAP = false;

static int16_t ax_raw = 0, ay_raw = 0, az_raw = 0;

WebServer server(80);

static const char *namaTahap(pena::Tahap t) {
  switch (t) {
    case pena::TAHAP_AMAN:     return "AMAN";
    case pena::TAHAP_CURIGA:   return "CURIGA";
    case pena::TAHAP_TUMBUKAN: return "TUMBUKAN";
    case pena::TAHAP_JATUH:    return "JATUH";
    case pena::TAHAP_ALARM:    return "ALARM";
    case pena::TAHAP_BATAL:    return "BATAL";
  }
  return "?";
}

// --------------------------------------------------------------- akses sensor
static bool mpuTulis(uint8_t reg, uint8_t nilai) {
  Wire.beginTransmission(MPU_ADDR);
  Wire.write(reg);
  Wire.write(nilai);
  return Wire.endTransmission() == 0;
}

static bool mpuBaca(uint8_t reg, uint8_t *buf, uint8_t n) {
  Wire.beginTransmission(MPU_ADDR);
  Wire.write(reg);
  if (Wire.endTransmission(false) != 0) return false;
  if (Wire.requestFrom((uint8_t)MPU_ADDR, n) != n) return false;
  for (uint8_t i = 0; i < n; i++) buf[i] = Wire.read();
  return true;
}

static bool mpuMulai() {
  uint8_t who = 0;
  const bool whoTerbaca = mpuBaca(REG_WHO_AM_I, &who, 1);

  // Modul GY-521 yang dipakai di rakitan ini membalas WHO_AM_I = 0x75, bukan 0x68 seperti
  // datasheet. Chip tiruan seperti itu tetap memberi data akselerasi yang benar, jadi
  // identitas tidak dijadikan satu-satunya syarat: setelah register dikonfigurasi, data
  // akselerasi diuji dan harus masuk akal (antara 0,5 g dan 1,5 g) baru dianggap siap.
  mpuTulis(REG_PWR_MGMT_1, 0x00);  // bangun dari sleep
  delay(10);
  mpuTulis(REG_CONFIG, 0x03);      // DLPF 44 Hz, memadai untuk gerakan tubuh
  mpuTulis(REG_ACCEL_CFG, 0x08);   // ±4 g: ambang 2,2 g harus muat, bukan mentok di 2 g
  mpuTulis(REG_GYRO_CFG, 0x08);    // ±500 derajat/s, disiapkan untuk pengembangan
  delay(10);

  if (!mpuSampel()) return false;
  const float besar = sqrtf((float)ax_raw * ax_raw + (float)ay_raw * ay_raw + (float)az_raw * az_raw);
  const float besarG = besar / LSB_PER_G;
  Serial.printf("MPU-6050: WHO_AM_I=%s, |a|=%.2f g\n",
                whoTerbaca ? "terbaca" : "tidak terbaca", besarG);
  if (whoTerbaca) Serial.printf("MPU-6050: nilai WHO_AM_I = 0x%02X\n", who);
  return besarG > 0.5f && besarG < 1.5f;
}

static bool mpuSampel() {
  uint8_t raw[6];
  if (!mpuBaca(REG_ACCEL_XOUT, raw, 6)) return false;
  ax_raw = (int16_t)((raw[0] << 8) | raw[1]);
  ay_raw = (int16_t)((raw[2] << 8) | raw[3]);
  az_raw = (int16_t)((raw[4] << 8) | raw[5]);
  return true;
}

// ------------------------------------------------ hitungan vektor dan sudut
static void hitungVektor() {
  const float ax = ax_raw / LSB_PER_G;
  const float ay = ay_raw / LSB_PER_G;
  const float az = az_raw / LSB_PER_G;
  resultanG = sqrtf(ax * ax + ay * ay + az * az);

  // Sabuk dianggap tegak ketika sumbu Z sensor mengarah ke atas.
  float cosTegak = (resultanG > 0.05f) ? (az / resultanG) : 1.0f;
  if (cosTegak > 1.0f)  cosTegak = 1.0f;
  if (cosTegak < -1.0f) cosTegak = -1.0f;
  miringDeg = acosf(cosTegak) * 57.2957795f;
}

static void catatRiwayat() {
  riwayat[kepalaRiwayat].resultanMg = (uint16_t)(resultanG * 1000.0f);
  riwayat[kepalaRiwayat].miringDeg  = (int16_t)miringDeg;
  kepalaRiwayat = (uint16_t)((kepalaRiwayat + 1) % RIWAYAT_N);
  if (jumlahRiwayat < RIWAYAT_N) jumlahRiwayat++;
}

// ---------------------------------------------------------------- aktuator
static void setIndikator() {
  switch (klasifikasi.tahap()) {
    case pena::TAHAP_AMAN:
      digitalWrite(PIN_LED_HIJAU, HIGH);
      digitalWrite(PIN_LED_MERAH, LOW);
      digitalWrite(PIN_BUZZER, LOW);
      break;
    case pena::TAHAP_BATAL:
      digitalWrite(PIN_LED_HIJAU, HIGH);
      digitalWrite(PIN_LED_MERAH, LOW);
      digitalWrite(PIN_BUZZER, LOW);
      break;
    case pena::TAHAP_CURIGA:
      digitalWrite(PIN_LED_HIJAU, LOW);
      digitalWrite(PIN_LED_MERAH, LOW);
      digitalWrite(PIN_BUZZER, LOW);
      break;
    case pena::TAHAP_TUMBUKAN:
    case pena::TAHAP_JATUH:
      digitalWrite(PIN_LED_HIJAU, LOW);
      digitalWrite(PIN_LED_MERAH, HIGH);
      digitalWrite(PIN_BUZZER, LOW);
      break;
    case pena::TAHAP_ALARM:
      digitalWrite(PIN_LED_HIJAU, LOW);
      digitalWrite(PIN_LED_MERAH, HIGH);
      digitalWrite(PIN_BUZZER, HIGH);
      break;
  }
}

// ------------------------------------------------------------- mesin keadaan
static void perbaruiKeadaan(uint32_t sekarang) {
  const bool tombol = digitalRead(PIN_TOMBOL) == LOW;
  const pena::Kejadian e = klasifikasi.langkah(resultanG, miringDeg, tombol, sekarang);

  if (e.masukJatuh) {
    jumlahJatuh++;
    tKejadianTerakhir = sekarang;
    Serial.printf("[%lu ms] JATUH %.0f derajat menetap\n", (unsigned long)sekarang, miringDeg);
  }
  if (e.masukAlarm) {
    jumlahAlarm++;
    tKejadianTerakhir = sekarang;
    Serial.printf("[%lu ms] ALARM: jendela konfirmasi habis\n", (unsigned long)sekarang);
  }
  if (e.masukBatal) {
    jumlahBatal++;
    tKejadianTerakhir = sekarang;
    Serial.printf("[%lu ms] BATAL: tombol saya aman\n", (unsigned long)sekarang);
  }

  setIndikator();
}

// -------------------------------------------------------------------- JSON
static void kirimStatus() {
  char buf[768];
  const uint32_t sekarang = millis();
  const long sisaDetik = klasifikasi.sisaKonfirmasiS(sekarang);
  // Alamat IP dikirim apa adanya supaya aplikasi bisa menampilkannya tanpa menebak
  // dari URL yang dipakai (station: IP lokal, access point: 192.168.4.1).
  const String alamatIp = gunakanAP ? WiFi.softAPIP().toString() : WiFi.localIP().toString();
  snprintf(buf, sizeof(buf),
           "{\"tahap\":\"%s\",\"resultan_g\":%.2f,\"miring_deg\":%.0f,"
           "\"sisa_konfirmasi_s\":%ld,\"jumlah_jatuh\":%u,\"jumlah_alarm\":%u,"
           "\"jumlah_batal\":%u,\"ms_sejak_kejadian\":%lu,\"sensor_siap\":%s,"
           "\"mode_jaringan\":\"%s\",\"ip\":\"%s\",\"uptime_ms\":%lu}",
           namaTahap(klasifikasi.tahap()), resultanG, miringDeg, sisaDetik,
           (unsigned)jumlahJatuh, (unsigned)jumlahAlarm, (unsigned)jumlahBatal,
           (unsigned long)(tKejadianTerakhir ? sekarang - tKejadianTerakhir : 0),
           sensorSiap ? "true" : "false",
           gunakanAP ? "access_point" : "station",
           alamatIp.c_str(),
           (unsigned long)sekarang);
  server.send(200, "application/json", buf);
}

static void kirimRiwayat() {
  // Turunkan ke 20 Hz supaya jawaban tetap kecil: tiap lima sampel diambil satu.
  const uint16_t langkah = 5;
  const uint16_t maks = 120;
  char buf[64];
  server.setContentLength(CONTENT_LENGTH_UNKNOWN);
  server.send(200, "application/json", "");
  server.sendContent("{\"laju_hz\":20,\"sampel\":[");
  uint16_t ditulis = 0;
  for (uint16_t i = 0; i < jumlahRiwayat && ditulis < maks; i += langkah) {
    const uint16_t idx = (uint16_t)((kepalaRiwayat + RIWAYAT_N - jumlahRiwayat + i) % RIWAYAT_N);
    snprintf(buf, sizeof(buf), "%s[%u,%d]", ditulis ? "," : "",
             (unsigned)riwayat[idx].resultanMg, (int)riwayat[idx].miringDeg);
    server.sendContent(buf);
    ditulis++;
  }
  server.sendContent("]}");
}

static void tanganiAck() {
  const uint32_t sekarang = millis();
  const pena::Tahap sebelum = klasifikasi.tahap();
  const pena::Kejadian e = klasifikasi.langkah(resultanG, miringDeg, true, sekarang);
  if (e.masukBatal || sebelum == pena::TAHAP_ALARM) jumlahBatal++;
  tKejadianTerakhir = sekarang;
  setIndikator();
  server.send(200, "application/json", "{\"ok\":true}");
}

static void tanganiTidakDikenal() {
  server.send(404, "application/json", "{\"ok\":false,\"pesan\":\"jalur tidak dikenal\"}");
}

// ------------------------------------------------------------------ jaringan
static void mulaiJaringan() {
  WiFi.mode(WIFI_STA);
  WiFi.begin(SSID_STA, PASS_STA);
  const uint32_t batas = millis() + 8000;
  while (WiFi.status() != WL_CONNECTED && millis() < batas) {
    delay(200);
    digitalWrite(PIN_LED_PAPAN, !digitalRead(PIN_LED_PAPAN));
  }
  if (WiFi.status() == WL_CONNECTED) {
    gunakanAP = false;
    Serial.printf("WiFi tersambung, alamat %s\n", WiFi.localIP().toString().c_str());
  } else {
    WiFi.mode(WIFI_AP);
    WiFi.softAP(SSID_AP, PASS_AP);
    gunakanAP = true;
    Serial.printf("WiFi gagal, mode access point %s\n", WiFi.softAPIP().toString().c_str());
  }
  digitalWrite(PIN_LED_PAPAN, LOW);
}

// ---------------------------------------------------------------- Arduino
void setup() {
  Serial.begin(115200);
  delay(200);

  pinMode(PIN_LED_HIJAU, OUTPUT);
  pinMode(PIN_LED_MERAH, OUTPUT);
  pinMode(PIN_BUZZER, OUTPUT);
  pinMode(PIN_LED_PAPAN, OUTPUT);
  pinMode(PIN_TOMBOL, INPUT_PULLUP);

  digitalWrite(PIN_LED_HIJAU, HIGH);
  digitalWrite(PIN_LED_MERAH, LOW);
  digitalWrite(PIN_BUZZER, LOW);

  Wire.begin(21, 22, 400000);
  Wire.setTimeOut(20);
  sensorSiap = mpuMulai();
  Serial.printf("MPU-6050: %s\n", sensorSiap ? "siap" : "tidak menjawab");

  mulaiJaringan();

  server.on("/api/status", HTTP_GET, kirimStatus);
  server.on("/api/history", HTTP_GET, kirimRiwayat);
  server.on("/api/ack", HTTP_POST, tanganiAck);
  server.onNotFound(tanganiTidakDikenal);
  server.begin();

  tSampelTerakhir = millis();
  tStatusTerakhir = millis();
  Serial.println("PENA Lansia siap");
}

void loop() {
  server.handleClient();
  const uint32_t sekarang = millis();

  if (sekarang - tSampelTerakhir >= PERIODE_SAMPEL_MS) {
    tSampelTerakhir = sekarang;

    if (!sensorSiap && sekarang - tCobaSensor >= 2000) {
      tCobaSensor = sekarang;
      sensorSiap = mpuMulai();          // kabel I2C bisa diperbaiki tanpa perlu reset papan
    }

    if (sensorSiap) {
      if (!mpuSampel()) {
        sensorSiap = false;
        Serial.println("Sensor berhenti menjawab; status dilaporkan sensor_siap=false");
      } else {
        hitungVektor();
        catatRiwayat();
        perbaruiKeadaan(sekarang);
      }
    }

    // Jantung hidup: LED hijau berkedip pelan saat AMAN.
    if (klasifikasi.tahap() == pena::TAHAP_AMAN) {
      digitalWrite(PIN_LED_HIJAU, (sekarang / 1000) % 2 == 0 ? LOW : HIGH);
    }
  }

  if (sekarang - tStatusTerakhir >= PERIODE_STATUS_MS) {
    tStatusTerakhir = sekarang;
    Serial.printf("tahap=%s resultan=%.2fg miring=%.0fdeg klien=%u\n",
                  namaTahap(klasifikasi.tahap()), resultanG, miringDeg,
                  (unsigned)WiFi.softAPgetStationNum());
  }
}
