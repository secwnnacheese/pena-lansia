package id.ac.its.abdurrauf.pena.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Satu kejadian yang dicatat aplikasi. Disimpan lokal supaya riwayat tetap ada
 * walau perangkat mati atau ponsel kehilangan sambungan.
 */
@Entity(tableName = "kejadian")
data class Kejadian(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val waktuMs: Long,
    val tahap: String,
    val resultanG: Double,
    val miringDeg: Double,
    val dibatalkan: Boolean,
    val catatan: String = "",
)

@Dao
interface KejadianDao {
    @Query("SELECT * FROM kejadian ORDER BY waktuMs DESC LIMIT 100")
    fun terbaru(): Flow<List<Kejadian>>

    @Insert
    suspend fun sisipkan(kejadian: Kejadian): Long

    @Query("DELETE FROM kejadian")
    suspend fun hapusSemua()
}

@Database(entities = [Kejadian::class], version = 1, exportSchema = false)
abstract class PenaDatabase : RoomDatabase() {
    abstract fun kejadianDao(): KejadianDao
}
