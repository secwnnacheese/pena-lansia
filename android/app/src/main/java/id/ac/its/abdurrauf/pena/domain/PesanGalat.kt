package id.ac.its.abdurrauf.pena.domain

import java.io.IOException

/**
 * Satu tempat menerjemahkan kegagalan jaringan jadi kalimat yang bisa
 * ditindaklanjuti orang tua. Jangan tampilkan pesan mentah OkHttp ke layar:
 * "failed to connect to /192.168.4.1 (port 80) ... after 3000ms" tidak
 * memberi tahu apa yang harus dilakukan.
 */
fun pesanGalat(t: Throwable): String {
    val mentah = t.message.orEmpty()
    return when {
        mentah.contains("HTTP", ignoreCase = true) ->
            "Perangkat menjawab dengan galat. Coba lagi sebentar."
        t is IOException ->
            "Perangkat tidak menjawab. Pastikan ponsel tersambung ke WiFi PENA-Lansia."
        mentah.contains("timeout", ignoreCase = true) ||
            mentah.contains("connect", ignoreCase = true) ||
            mentah.contains("Unable to resolve host", ignoreCase = true) ->
            "Perangkat tidak menjawab. Pastikan ponsel tersambung ke WiFi PENA-Lansia."
        else -> "Perangkat tidak menjawab. Coba lagi."
    }
}
