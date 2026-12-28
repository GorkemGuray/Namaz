package co.gorkem.namaz.data.local.room

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ZikirDao {
    @Query("SELECT * FROM zikirs ORDER BY id ASC")
    fun getAllZikirs(): Flow<List<ZikirEntity>>

    @Query("SELECT * FROM zikirs WHERE isNamazTesbihati = 1 LIMIT 1")
    fun getNamazTesbihati(): Flow<ZikirEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZikir(zikir: ZikirEntity): Long

    @Update
    suspend fun updateZikir(zikir: ZikirEntity)

    @Delete
    suspend fun deleteZikir(zikir: ZikirEntity)

    @Query("UPDATE zikirs SET currentCount = :count, currentPhase = :phase WHERE id = :id")
    suspend fun updateCountAndPhase(id: Int, count: Int, phase: Int)

    @Query("UPDATE zikirs SET currentCount = currentCount + 1 WHERE id = :id")
    suspend fun incrementCount(id: Int)

    @Query("UPDATE zikirs SET currentCount = MAX(0, currentCount - 1) WHERE id = :id")
    suspend fun decrementCount(id: Int)

    @Query("UPDATE zikirs SET title = :title, targetCount = :targetCount WHERE id = :id")
    suspend fun updateZikirDetails(id: Int, title: String, targetCount: Int)
}
