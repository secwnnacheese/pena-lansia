/*
 * test_klasifikasi.cpp — uji host untuk mesin keadaan PENA Lansia.
 *
 * Menguji klasifikasi.h yang sama persis dengan yang dipakai firmware.
 * Data masukan SINTETIS: deret resultan percepatan dan sudut dibuat tangan
 * untuk mewakili skenario, bukan rekaman sensor. Semua lulus berarti logika
 * konsisten dengan ambang desain, bukan bahwa alat bekerja di lapangan.
 *
 * Bangun dan jalankan:
 *   g++ -std=c++17 -O2 -o /tmp/test_klasifikasi test_klasifikasi.cpp -lm
 *   /tmp/test_klasifikasi
 */

#include <cstdio>
#include <string>

#include "klasifikasi.h"

static int gagal = 0;
static int total = 0;

static void cek(const char *nama, bool lulus, const std::string &catatan) {
  total++;
  if (!lulus) gagal++;
  std::printf("%-52s %s  %s\n", nama, lulus ? "LULUS" : "GAGAL", catatan.c_str());
}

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

int main() {
  const uint32_t dt = 10;   // 100 Hz, sama dengan periode sampel firmware
  pena::Klasifikasi k;
  uint32_t t = 0;
  pena::Kejadian e{};

  auto langkah = [&](float g, float deg, bool tombol = false) {
    e = k.langkah(g, deg, tombol, t);
    t += dt;
    return e;
  };
  auto ulang = [&](uint32_t lamaMs, float g, float deg) {
    for (uint32_t i = 0; i < lamaMs / dt; i++) langkah(g, deg);
  };

  // 1. Diam tegak: harus tetap AMAN.
  ulang(1000, 1.0f, 5.0f);
  cek("1. diam tegak 1 s", k.tahap() == pena::TAHAP_AMAN, namaTahap(k.tahap()));

  // 2. Jatuh bebas 0,3 g selama 70 ms: belum CURIGA (ambang 80 ms).
  ulang(70, 0.3f, 10.0f);
  cek("2. 0,3 g selama 70 ms", k.tahap() == pena::TAHAP_AMAN, namaTahap(k.tahap()));

  // 3. Lanjut sampai 120 ms: naik ke CURIGA.
  ulang(60, 0.3f, 10.0f);
  cek("3. 0,3 g total 130 ms", k.tahap() == pena::TAHAP_CURIGA, namaTahap(k.tahap()));

  // 4. Tumbukan 3,1 g: naik ke TUMBUKAN.
  langkah(3.1f, 20.0f);
  cek("4. tumbukan 3,1 g", k.tahap() == pena::TAHAP_TUMBUKAN, namaTahap(k.tahap()));

  // 5. Miring 70 derajat selama 1,5 s: belum JATUH (butuh 2 s menetap).
  ulang(1500, 1.0f, 70.0f);
  cek("5. miring 70 deg 1,5 s", k.tahap() == pena::TAHAP_TUMBUKAN, namaTahap(k.tahap()));

  // 6. Genap 2,2 s: jadi JATUH.
  ulang(800, 1.0f, 70.0f);
  cek("6. miring menetap 2,3 s", k.tahap() == pena::TAHAP_JATUH, namaTahap(k.tahap()));

  // 7. Sisa konfirmasi terbaca dan menyusut (pembagian bulat ke bawah).
  const long sisaAwal = k.sisaKonfirmasiS(t);
  ulang(5000, 1.0f, 70.0f);
  const long sisaAkhir = k.sisaKonfirmasiS(t);
  cek("7. sisa konfirmasi menyusut", sisaAwal == 14 && sisaAkhir == 9,
      "awal " + std::to_string(sisaAwal) + " s, sesudah 5 s: " + std::to_string(sisaAkhir) + " s");

  // 8. Tombol ditekan sebelum jendela habis: BATAL.
  langkah(1.0f, 70.0f, true);
  cek("8. tombol saat JATUH", k.tahap() == pena::TAHAP_BATAL && e.masukBatal,
      namaTahap(k.tahap()));

  // 9. Tiga detik sesudah BATAL: kembali AMAN.
  ulang(3100, 1.0f, 5.0f);
  cek("9. BATAL kembali AMAN", k.tahap() == pena::TAHAP_AMAN, namaTahap(k.tahap()));

  // 10. Kejadian lengkap tanpa tombol: JATUH lalu ALARM.
  pena::Klasifikasi k2;
  t = 0;
  uint32_t dipakai = 0;
  auto langkah2 = [&](float g, float deg, bool tombol = false) {
    e = k2.langkah(g, deg, tombol, t);
    t += dt;
    dipakai++;
    return e;
  };
  bool jadiJatuh = false;
  for (uint32_t i = 0; i < 100; i++) langkah2(0.3f, 10.0f);
  langkah2(3.1f, 20.0f);
  for (uint32_t i = 0; i < 250; i++) {
    if (langkah2(1.0f, 70.0f).masukJatuh) jadiJatuh = true;
  }
  bool jadiAlarm = false;
  for (uint32_t i = 0; i < 1600; i++) {
    langkah2(1.0f, 70.0f);
    if (e.masukAlarm) { jadiAlarm = true; break; }
  }
  cek("10. JATUH lalu ALARM tanpa tombol",
      jadiJatuh && jadiAlarm && k2.tahap() == pena::TAHAP_ALARM,
      std::string("jatuh=") + (jadiJatuh ? "ya" : "tidak") + " alarm=" +
          (jadiAlarm ? "ya" : "tidak") + " tahap=" + namaTahap(k2.tahap()));

  // 11. ALARM lalu tombol: BATAL dan dihitung sebagai pembatalan.
  langkah2(1.0f, 70.0f, true);
  cek("11. tombol saat ALARM", k2.tahap() == pena::TAHAP_BATAL && e.masukBatal,
      namaTahap(k2.tahap()));

  // 12. Gerakan biasa: curiga singkat lalu tubuh normal, tanpa tumbukan.
  pena::Klasifikasi k3;
  t = 0;
  auto langkah3 = [&](float g, float deg, bool tombol = false) {
    e = k3.langkah(g, deg, tombol, t);
    t += dt;
    return e;
  };
  for (uint32_t i = 0; i < 10; i++) langkah3(0.4f, 10.0f);
  for (uint32_t i = 0; i < 200; i++) langkah3(1.0f, 15.0f);
  cek("12. duduk cepat tanpa tumbukan", k3.tahap() == pena::TAHAP_AMAN, namaTahap(k3.tahap()));

  // 13. Tumbukan lalu tubuh tegak lagi: tidak boleh jadi JATUH.
  pena::Klasifikasi k4;
  t = 0;
  auto langkah4 = [&](float g, float deg, bool tombol = false) {
    e = k4.langkah(g, deg, tombol, t);
    t += dt;
    return e;
  };
  for (uint32_t i = 0; i < 10; i++) langkah4(0.4f, 10.0f);
  langkah4(2.6f, 30.0f);
  for (uint32_t i = 0; i < 300; i++) langkah4(1.0f, 20.0f);
  cek("13. tumbukan lalu tegak lagi", k4.tahap() == pena::TAHAP_AMAN, namaTahap(k4.tahap()));

  // 14. Miring 50 derajat, di bawah ambang, tak boleh JATUH.
  pena::Klasifikasi k5;
  t = 0;
  auto langkah5 = [&](float g, float deg, bool tombol = false) {
    e = k5.langkah(g, deg, tombol, t);
    t += dt;
    return e;
  };
  for (uint32_t i = 0; i < 10; i++) langkah5(0.4f, 10.0f);
  langkah5(2.6f, 30.0f);
  for (uint32_t i = 0; i < 500; i++) langkah5(1.0f, 50.0f);
  cek("14. miring 50 deg tak memicu JATUH", k5.tahap() != pena::TAHAP_JATUH,
      namaTahap(k5.tahap()));

  // 15. Miring menetap tanpa benturan sama sekali: roboh pelan harus jadi JATUH.
  pena::Klasifikasi k6;
  t = 0;
  auto langkah6 = [&](float g, float deg, bool tombol = false) {
    e = k6.langkah(g, deg, tombol, t);
    t += dt;
    return e;
  };
  for (uint32_t i = 0; i < 10; i++) langkah6(1.0f, 0.0f);
  bool adaJatuh6 = false;
  for (uint32_t i = 0; i < 400; i++) adaJatuh6 |= langkah6(1.0f, 70.0f).masukJatuh;
  cek("15. miring 70 deg menetap 4 s tanpa benturan",
      adaJatuh6 && k6.tahap() == pena::TAHAP_JATUH, namaTahap(k6.tahap()));

  // 16. Miring lalu ditegakkan lagi sebelum 3 detik: tidak boleh JATUH.
  pena::Klasifikasi k7;
  t = 0;
  auto langkah7 = [&](float g, float deg, bool tombol = false) {
    e = k7.langkah(g, deg, tombol, t);
    t += dt;
    return e;
  };
  for (uint32_t i = 0; i < 10; i++) langkah7(1.0f, 0.0f);
  for (uint32_t i = 0; i < 200; i++) langkah7(1.0f, 70.0f);
  for (uint32_t i = 0; i < 300; i++) langkah7(1.0f, 5.0f);
  cek("16. miring 2 s lalu ditegakkan", k7.tahap() == pena::TAHAP_AMAN, namaTahap(k7.tahap()));

  std::printf("\n%d/%d skenario lulus, %d gagal\n", total - gagal, total, gagal);
  return gagal == 0 ? 0 : 1;
}
