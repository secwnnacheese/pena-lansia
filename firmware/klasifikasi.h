/*
 * klasifikasi.h — mesin keadaan empat tahap PENA Lansia.
 *
 * Header ini sengaja tidak menyentuh Arduino, Wire, atau WiFi supaya bisa
 * dikompilasi dua kali: sekali oleh firmware ESP32, sekali oleh uji host
 * (test_klasifikasi.cpp) dengan g++. Satu sumber logika, dua pembuktian.
 *
 * Ambang di sini adalah parameter desain, bukan hasil pengukuran alat.
 */

#pragma once

#include <stdint.h>

namespace pena {

struct Parameter {
  float    ambangCurigaG      = 0.60f;    // resultan di bawah ini = kehilangan tumpuan
  uint32_t curigaMinMs        = 80;       // harus bertahan selama ini
  float    ambangTumbukanG    = 2.20f;    // puncak percepatan saat membentur
  uint32_t tumbukanJendelaMs  = 500;      // batas waktu dari curiga ke tumbukan
  float    ambangMiringDeg    = 55.0f;    // kemiringan tubuh yang dianggap terjatuh
  uint32_t miringTetapMs      = 2000;     // kemiringan setelah benturan harus menetap selama ini
  uint32_t miringLangsungMs   = 3000;     // miring saja, tanpa benturan, sudah cukup lama ini
  float    ambangLajuSudut    = 60.0f;    // derajat per detik: jatuh berputar cepat, berbaring tidak
  float    ambangTegakDeg     = 30.0f;    // di bawah sudut ini kandidat jatuh dilepas lagi
  uint32_t jendelaKonfirmasiMs = 15000;   // waktu bagi lansia menekan tombol
  uint32_t kembaliAmanMs      = 3000;     // lama tahap BATAL sebelum kembali AMAN
};

enum Tahap : uint8_t {
  TAHAP_AMAN = 0,
  TAHAP_CURIGA,
  TAHAP_TUMBUKAN,
  TAHAP_JATUH,
  TAHAP_ALARM,
  TAHAP_BATAL
};

struct Kejadian {
  bool masukJatuh  = false;
  bool masukAlarm  = false;
  bool masukBatal  = false;
};

class Klasifikasi {
 public:
  Klasifikasi() {}
  explicit Klasifikasi(const Parameter &p) : prm_(p) {}

  // Satu langkah waktu. Sebut tiap 10 ms dari sisi pemanggil.
  Kejadian langkah(float resultanG, float miringDeg, bool tombolDitekan, uint32_t sekarang);

  Tahap    tahap() const { return tahap_; }
  uint32_t waktuJatuh() const { return tJatuh_; }
  uint32_t waktuKejadian() const { return tKejadian_; }
  long     sisaKonfirmasiS(uint32_t sekarang) const;

 private:
  void keBatal(uint32_t sekarang);

  Parameter prm_{};
  Tahap     tahap_ = TAHAP_AMAN;
  uint32_t  tMulaiCuriga_ = 0;
  uint32_t  tTumbukan_ = 0;
  uint32_t  tMulaiMiring_ = 0;
  uint32_t  tMulaiMiringLangsung_ = 0;
  float     sudutLalu_ = 0.0f;
  uint32_t  tSudutLalu_ = 0;
  bool      kandidatJatuh_ = false;
  uint32_t  tJatuh_ = 0;
  uint32_t  tKejadian_ = 0;
};

inline void Klasifikasi::keBatal(uint32_t sekarang) {
  tahap_ = TAHAP_BATAL;
  tKejadian_ = sekarang;
  tMulaiCuriga_ = 0;
  tMulaiMiring_ = 0;
  tMulaiMiringLangsung_ = 0;
}

inline long Klasifikasi::sisaKonfirmasiS(uint32_t sekarang) const {
  if (tahap_ != TAHAP_JATUH) return 0;
  const uint32_t lewat = sekarang - tJatuh_;
  if (lewat >= prm_.jendelaKonfirmasiMs) return 0;
  return (long)((prm_.jendelaKonfirmasiMs - lewat) / 1000);
}

inline Kejadian Klasifikasi::langkah(float resultanG, float miringDeg,
                                     bool tombolDitekan, uint32_t sekarang) {
  Kejadian k;

  // Tombol "Saya aman" menang atas semua tahap.
  if (tombolDitekan) {
    if (tahap_ == TAHAP_JATUH || tahap_ == TAHAP_TUMBUKAN || tahap_ == TAHAP_CURIGA ||
        tahap_ == TAHAP_ALARM) {
      k.masukBatal = true;
      keBatal(sekarang);
      return k;
    }
    tahap_ = TAHAP_AMAN;
    return k;
  }

  // Laju perubahan sudut dipakai membedakan jatuh (berputar cepat) dari berbaring (pelan).
  if (tSudutLalu_ != 0 && sekarang > tSudutLalu_) {
    const float laju = (miringDeg - sudutLalu_) * 1000.0f / (float)(sekarang - tSudutLalu_);
    if (laju >= prm_.ambangLajuSudut) kandidatJatuh_ = true;
  }
  sudutLalu_ = miringDeg;
  tSudutLalu_ = sekarang;
  // Kandidat dilepas hanya kalau tubuh benar-benar kembali tegak; berbaring pelan
  // tidak pernah menyalakannya, jadi tidak ada alarm palsu.
  if (miringDeg < prm_.ambangTegakDeg) kandidatJatuh_ = false;

  switch (tahap_) {
    case TAHAP_AMAN:
    case TAHAP_BATAL:
      if (tahap_ == TAHAP_BATAL && sekarang - tKejadian_ >= prm_.kembaliAmanMs) {
        tahap_ = TAHAP_AMAN;
      }
      // Jalur tanpa benturan: tubuh yang sudah miring lama berarti sudah jatuh.
      // Ini menangkap lansia yang melorot dari kursi atau roboh pelan, yang tidak
      // pernah memicu free-fall maupun puncak percepatan.
      if (miringDeg > prm_.ambangMiringDeg && kandidatJatuh_) {
        if (tMulaiMiringLangsung_ == 0) tMulaiMiringLangsung_ = sekarang;
        if (sekarang - tMulaiMiringLangsung_ >= prm_.miringLangsungMs) {
          tahap_ = TAHAP_JATUH;
          tJatuh_ = sekarang;
          tKejadian_ = sekarang;
          k.masukJatuh = true;
          break;
        }
      } else {
        tMulaiMiringLangsung_ = 0;
      }

      if (resultanG < prm_.ambangCurigaG) {
        if (tMulaiCuriga_ == 0) tMulaiCuriga_ = sekarang;
        if (sekarang - tMulaiCuriga_ >= prm_.curigaMinMs) tahap_ = TAHAP_CURIGA;
      } else {
        tMulaiCuriga_ = 0;
        tahap_ = TAHAP_AMAN;
      }
      break;

    case TAHAP_CURIGA:
      if (resultanG > prm_.ambangTumbukanG) {
        tTumbukan_ = sekarang;
        tahap_ = TAHAP_TUMBUKAN;
      } else if (sekarang - tMulaiCuriga_ > prm_.tumbukanJendelaMs) {
        tMulaiCuriga_ = 0;
        tahap_ = TAHAP_AMAN;
      }
      break;

    case TAHAP_TUMBUKAN:
      if (miringDeg > prm_.ambangMiringDeg) {
        if (tMulaiMiring_ == 0) tMulaiMiring_ = sekarang;
        if (sekarang - tMulaiMiring_ >= prm_.miringTetapMs) {
          tahap_ = TAHAP_JATUH;
          tJatuh_ = sekarang;
          tKejadian_ = sekarang;
          k.masukJatuh = true;
        }
      } else {
        tMulaiMiring_ = 0;
        if (sekarang - tTumbukan_ > prm_.tumbukanJendelaMs) {
          tMulaiCuriga_ = 0;
          tahap_ = TAHAP_AMAN;
        }
      }
      break;

    case TAHAP_JATUH:
      if (sekarang - tJatuh_ >= prm_.jendelaKonfirmasiMs) {
        tahap_ = TAHAP_ALARM;
        tKejadian_ = sekarang;
        k.masukAlarm = true;
      }
      break;

    case TAHAP_ALARM:
      break;
  }

  return k;
}

}  // namespace pena
