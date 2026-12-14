package id.ac.its.abdurrauf.pena

import id.ac.its.abdurrauf.pena.data.remote.PenaApi
import id.ac.its.abdurrauf.pena.domain.model.Tahap
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * JSON di bawah ini disalin dari keluaran snprintf di firmware
 * (_firmware/pena_lansia/pena_lansia.ino, fungsi kirimStatus).
 * Kalau firmware mengubah nama field, uji ini yang harus gagal lebih dulu.
 */
class PenaApiTest {

    private lateinit var server: MockWebServer
    private val api = PenaApi()

    private val jsonAman = """
        {"tahap":"AMAN","resultan_g":1.02,"miring_deg":4,"sisa_konfirmasi_s":0,
         "jumlah_jatuh":0,"jumlah_alarm":0,"jumlah_batal":0,"ms_sejak_kejadian":1200,
         "sensor_siap":false,"mode_jaringan":"access_point","ip":"192.168.4.1","uptime_ms":54321}
    """.trimIndent()

    private val jsonJatuh = """
        {"tahap":"JATUH","resultan_g":1.00,"miring_deg":71,"sisa_konfirmasi_s":12,
         "jumlah_jatuh":1,"jumlah_alarm":0,"jumlah_batal":0,"ms_sejak_kejadian":300,
         "sensor_siap":true,"mode_jaringan":"station","ip":"192.168.1.42","uptime_ms":90000}
    """.trimIndent()

    private fun base(): String = server.url("/").toString().trimEnd('/')

    @Before
    fun siapkan() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tutup() = server.shutdown()

    @Test
    fun `status aman terbaca lengkap`() = runTest {
        server.enqueue(MockResponse().setBody(jsonAman))
        val dto = api.status(base())

        assertEquals("AMAN", dto.tahap)
        assertEquals(Tahap.AMAN, Tahap.dari(dto.tahap))
        assertEquals(1.02, dto.resultanG, 0.001)
        assertEquals(4.0, dto.miringDeg, 0.001)
        assertEquals(false, dto.sensorSiap)
        assertEquals("access_point", dto.modeJaringan)
        assertEquals("192.168.4.1", dto.ip)
        assertEquals(54321L, dto.uptimeMs)
    }

    @Test
    fun `status jatuh membawa sisa konfirmasi`() = runTest {
        server.enqueue(MockResponse().setBody(jsonJatuh))
        val dto = api.status(base())

        assertEquals(Tahap.JATUH, Tahap.dari(dto.tahap))
        assertEquals(12L, dto.sisaKonfirmasiS)
        assertEquals(1, dto.jumlahJatuh)
        assertTrue(Tahap.JATUH.bahaya)
    }

    @Test
    fun `tahap tak dikenal tidak dianggap aman`() {
        assertEquals(Tahap.TIDAK_DIKENAL, Tahap.dari("GEMPA"))
        assertEquals(Tahap.CURIGA, Tahap.dari(" curiga "))
    }

    @Test
    fun `ack mengirim POST ke jalur yang benar`() = runTest {
        server.enqueue(MockResponse().setBody("""{"ok":true}"""))
        api.ack(base())

        val rekaman = server.takeRequest()
        assertEquals("POST", rekaman.method)
        assertEquals("/api/ack", rekaman.path)
    }

    @Test
    fun `jawaban lama tanpa field ip tetap terbaca`() = runTest {
        val lama = """
            {"tahap":"AMAN","resultan_g":1.00,"miring_deg":3,"sisa_konfirmasi_s":0,
             "jumlah_jatuh":0,"jumlah_alarm":0,"jumlah_batal":0,"ms_sejak_kejadian":10,
             "sensor_siap":false,"mode_jaringan":"station","uptime_ms":6000}
        """.trimIndent()
        server.enqueue(MockResponse().setBody(lama))

        val dto = api.status(base())

        assertEquals("", dto.ip)
        assertEquals(Tahap.AMAN, Tahap.dari(dto.tahap))
    }

    @Test
    fun `jawaban galat dilaporkan sebagai exception`() = runTest {
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"ok":false}"""))
        val hasil = runCatching { api.status(base()) }
        assertTrue(hasil.isFailure)
        assertTrue(hasil.exceptionOrNull()!!.message!!.contains("404"))
    }
}
