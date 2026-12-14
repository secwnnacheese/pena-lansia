package id.ac.its.abdurrauf.pena.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.dataStore by preferencesDataStore(name = "pena_setelan")

/**
 * Setelan yang bisa diubah tanpa build ulang: alamat perangkat.
 * Bawaan 192.168.4.1 = access point perangkat, jadi aplikasi langsung jalan
 * begitu ponsel tersambung ke WiFi PENA-Lansia. Di emulator ganti ke
 * 10.0.2.2:8080 supaya mock server di laptop yang dipakai.
 */
class Settings(private val context: Context) {

    private val kunciBaseUrl = stringPreferencesKey("base_url")

    suspend fun baseUrl(): String =
        context.dataStore.data.first()[kunciBaseUrl] ?: BAWAAN

    suspend fun setBaseUrl(nilai: String) {
        context.dataStore.edit { it[kunciBaseUrl] = nilai.trimEnd('/') }
    }

    companion object {
        const val BAWAAN = "http://192.168.4.1"
    }
}
