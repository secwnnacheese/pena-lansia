package id.ac.its.abdurrauf.pena

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.room.Room
import id.ac.its.abdurrauf.pena.data.Settings
import id.ac.its.abdurrauf.pena.data.local.PenaDatabase
import id.ac.its.abdurrauf.pena.data.remote.PenaApi
import id.ac.its.abdurrauf.pena.data.repository.RemoteStatusRepository
import id.ac.its.abdurrauf.pena.data.repository.RoomKejadianRepository
import id.ac.its.abdurrauf.pena.ui.PenaApp
import id.ac.its.abdurrauf.pena.ui.theme.PenaTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Injeksi manual dulu: empat objek, belum perlu kerangka DI.
        val settings = Settings(applicationContext)
        val api = PenaApi()
        val repository = RemoteStatusRepository(api, settings)
        val db = Room.databaseBuilder(applicationContext, PenaDatabase::class.java, "pena.db")
            .fallbackToDestructiveMigration()
            .build()
        val repositoryKejadian = RoomKejadianRepository(db.kejadianDao())

        setContent {
            PenaTheme {
                PenaApp(
                    settings = settings,
                    repository = repository,
                    repositoryKejadian = repositoryKejadian,
                )
            }
        }
    }
}
