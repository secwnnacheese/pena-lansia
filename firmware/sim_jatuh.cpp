// Uji simulasi: menjalankan klasifikasi.h apa adanya pada profil percepatan 100 Hz.
// Profil dikalibrasi dari ukuran 14 Des 2026: free-fall 0,58-0,73 g, puncak benturan
// ke kasur 1,71 g, kemiringan akhir 117 derajat.
#include <cstdio>
#include <vector>
#include <string>
#include "pena_lansia/klasifikasi.h"

struct Profil {
  std::string nama;
  float sudutAkhir;
  float puncak;
  uint32_t jatuhMs;     // lama fase free-fall
  uint32_t hentiMs;     // lama fase diam setelah mendarat
  float    laju;        // derajat per detik saat sudut berubah
  bool  harapJatuh;
};

static void jalankan(const Profil& p, bool& jadiJatuh, long& msKeJatuh, bool& jadiAlarm) {
  pena::Klasifikasi k;
  uint32_t t = 0;
  jadiJatuh = false; jadiAlarm = false; msKeJatuh = -1;
  auto langkah = [&](float g, float deg, bool tombol = false) {
    auto e = k.langkah(g, deg, tombol, t);
    if (e.masukJatuh && !jadiJatuh) { jadiJatuh = true; msKeJatuh = (long)t; }
    if (e.masukAlarm) jadiAlarm = true;
    t += 10;
  };
  for (int i = 0; i < 100; i++) langkah(1.00f, 0.0f);              // 1 detik tenang
  float deg = 0.0f;
  if (p.jatuhMs > 0) {                                            // free-fall tanpa lompatan sudut
    for (uint32_t i = 0; i < p.jatuhMs / 10; i++) {
      deg = 10.0f * (float)i / (float)(p.jatuhMs / 10);           // 0 -> 10 derajat pelan
      langkah(0.65f, deg);
    }
    for (int i = 0; i < 3; i++) langkah(p.puncak, deg);            // benturan 30 ms
  } else {                                                        // gerakan sehari-hari
    for (int i = 0; i < 3; i++) langkah(p.puncak, deg);            // lonjakan singkat
  }
  while (deg < p.sudutAkhir) {                                    // sudut naik dengan laju tertentu
    deg += p.laju / 100.0f;
    langkah(1.00f, deg);
  }
  for (int i = 0; i < 1700; i++) langkah(1.00f, p.sudutAkhir);    // 17 detik diam
}

int main() {
  std::vector<Profil> uji = {
    {"jatuh kasur, miring pelan",        58.0f, 1.45f, 250, 6000, 420.0f, true},
    {"jatuh kasur, miring sedang",       66.0f, 1.55f, 280, 6000, 400.0f, true},
    {"jatuh kasur, puncak terukur",      117.0f, 1.71f, 300, 6000, 380.0f, true},
    {"jatuh lantai keras",               85.0f, 2.40f, 320, 6000, 450.0f, true},
    {"roboh dari kursi (tanpa benturan)",72.0f, 1.10f, 120, 8000, 260.0f, true},
    {"melorot pelan, tanpa free-fall",   80.0f, 1.05f, 0,   8000, 25.0f, true},
    {"jatuh telungkup",                  160.0f, 1.60f, 290, 6000, 350.0f, true},
    {"jatuh miring 90 derajat",          90.0f, 1.50f, 270, 6000, 380.0f, true},
    {"jatuh lalu bangkit 1 detik",       70.0f, 1.65f, 260, 1000, 400.0f, true},
    {"jatuh, mendarat di bantal tebal",  62.0f, 1.30f, 240, 7000, 300.0f, true},
  };
  std::vector<Profil> adl = {
    {"duduk cepat di kursi",             10.0f, 1.45f, 0, 8000, 120.0f, false},
    {"membungkuk ambil barang",          45.0f, 1.05f, 0, 8000, 30.0f, false},
    {"berjalan 10 langkah",              15.0f, 1.35f, 0, 8000, 60.0f, false},
    {"naik tangga",                      20.0f, 1.50f, 0, 8000, 70.0f, false},
    {"berbaring di kasur",               88.0f, 1.00f, 0, 8000, 18.0f, false},
    {"tidur miring 6 jam",               80.0f, 1.00f, 0, 8000, 15.0f, false},
    {"membungkuk 60 derajat 5 detik",    60.0f, 1.05f, 0, 8000, 20.0f, false},
    {"duduk lalu bersandar",             35.0f, 1.10f, 0, 8000, 25.0f, false},
    {"mengambil barang di lantai",       55.0f, 1.10f, 0, 3000, 35.0f, false},
    {"menaiki kasur",                    50.0f, 1.40f, 0, 8000, 40.0f, false},
  };

  int benar = 0, salah = 0;
  std::printf("JATUH\tnama\tsudut\tpuncak\thasil\tms\n");
  for (const auto& p : uji) {
    bool j, a; long ms; jalankan(p, j, ms, a);
    const bool lulus = (j == p.harapJatuh);
    benar += lulus; salah += !lulus;
    std::printf("JATUH\t%s\t%.0f\t%.2f\t%s\t%ld\n", p.nama.c_str(), p.sudutAkhir, p.puncak,
                j ? "terdeteksi" : "TERLEWAT", ms);
  }
  std::printf("ADL\tnama\tsudut\tpuncak\thasil\tms\n");
  for (const auto& p : adl) {
    bool j, a; long ms; jalankan(p, j, ms, a);
    const bool lulus = (j == p.harapJatuh);
    benar += lulus; salah += !lulus;
    std::printf("ADL\t%s\t%.0f\t%.2f\t%s\t%ld\n", p.nama.c_str(), p.sudutAkhir, p.puncak,
                j ? "ALARM PALSU" : "aman", ms);
  }
  std::printf("RINGKAS\t%d\t%d\n", benar, salah);
  return 0;
}
