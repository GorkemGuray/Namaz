package co.gorkem.namaz.data.local.room

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import co.gorkem.namaz.domain.model.QadaHistoryEntry
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "qada_history")
data class QadaHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val prayerName: String,
    val delta: Int,
    val timestampMillis: Long,
    val source: String
)

fun QadaHistoryEntity.toDomain(): QadaHistoryEntry = QadaHistoryEntry(
    id = id,
    prayerName = prayerName,
    delta = delta,
    timestampMillis = timestampMillis,
    source = source
)

fun QadaHistoryEntry.toEntity(): QadaHistoryEntity = QadaHistoryEntity(
    id = id,
    prayerName = prayerName,
    delta = delta,
    timestampMillis = timestampMillis,
    source = source
)

@Dao
interface QadaHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: QadaHistoryEntity): Long

    @Query("SELECT * FROM qada_history ORDER BY timestampMillis DESC, id DESC LIMIT :limit")
    fun getRecent(limit: Int = 50): Flow<List<QadaHistoryEntity>>

    @Query("DELETE FROM qada_history")
    suspend fun deleteAll()
}
