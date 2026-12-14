# ProGuard/R8 untuk build release.
# Belum ada aturan khusus: aplikasi tidak memakai refleksi selain
# kotlinx.serialization, yang aturannya sudah dibawa oleh library-nya.
# Kalau nanti rilis dengan isMinifyEnabled=true, tambahkan aturan serializer
# untuk kelas DTO di data/remote.
