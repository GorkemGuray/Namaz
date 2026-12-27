package co.gorkem.namaz.domain.usecase

import co.gorkem.namaz.data.local.room.QadaHistoryDao
import co.gorkem.namaz.data.local.room.QadaHistoryEntity
import co.gorkem.namaz.data.local.room.QadaPrayerDao
import co.gorkem.namaz.data.local.room.QadaPrayerEntity
import co.gorkem.namaz.data.repository.QadaRepositoryImpl
import co.gorkem.namaz.domain.model.PrayerName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QadaDebtCalculatorTest {

    @Test
    fun perPrayer_computesYearsTimes365() {
        assertEquals(365, QadaDebtCalculator.perPrayer(1))
        assertEquals(4380, QadaDebtCalculator.perPrayer(12))
        assertEquals(80 * 365, QadaDebtCalculator.perPrayer(200))
        assertEquals(365, QadaDebtCalculator.perPrayer(0))
    }

    @Test
    fun total_multipliesByFivePrayers() {
        assertEquals(1825, QadaDebtCalculator.total(1))
        assertEquals(12 * 365 * 5, QadaDebtCalculator.total(12))
    }

    @Test
    fun addDebtToAll_addsDebtForFivePrayers_andLogsHistory() = runTest {
        val prayerDao = InMemoryQadaPrayerDao()
        val historyDao = InMemoryQadaHistoryDao()
        val repository = QadaRepositoryImpl(prayerDao, historyDao)

        repository.addDebtToAll(10)
        val counts = repository.getQadaCounts().first()
        assertEquals(10, counts[PrayerName.IMSAK])
        assertEquals(10, counts[PrayerName.OGLE])
        assertEquals(10, counts[PrayerName.IKINDI])
        assertEquals(10, counts[PrayerName.AKSAM])
        assertEquals(10, counts[PrayerName.YATSI])
        assertEquals(0, counts[PrayerName.GUNES])

        val history = repository.getHistory(50).first()
        assertEquals(5, history.size)
        assertTrue(history.all { it.delta == 10 && it.source == "calculator" })
    }

    @Test
    fun undoDecrement_andUndoIncrement_restoreCounts() = runTest {
        val prayerDao = InMemoryQadaPrayerDao()
        val historyDao = InMemoryQadaHistoryDao()
        val repository = QadaRepositoryImpl(prayerDao, historyDao)

        repository.addQada(PrayerName.AKSAM.name, 2)
        repository.completeQada(PrayerName.AKSAM.name)
        assertEquals(1, repository.getCountByPrayer(PrayerName.AKSAM.name).first())

        assertTrue(repository.undoComplete(PrayerName.AKSAM.name))
        assertEquals(2, repository.getCountByPrayer(PrayerName.AKSAM.name).first())

        assertTrue(repository.undoAdd(PrayerName.AKSAM.name))
        assertEquals(1, repository.getCountByPrayer(PrayerName.AKSAM.name).first())
        assertFalse(repository.undoComplete(PrayerName.YATSI.name))
    }

    private class InMemoryQadaPrayerDao : QadaPrayerDao {
        private val storage = MutableStateFlow<List<QadaPrayerEntity>>(emptyList())
        private var autoId = 1L

        override suspend fun insert(entity: QadaPrayerEntity): Long {
            val id = if (entity.id == 0L) autoId++ else entity.id
            storage.value = storage.value + entity.copy(id = id)
            return id
        }

        override suspend fun insertAll(entities: List<QadaPrayerEntity>) {
            entities.forEach { insert(it) }
        }

        override suspend fun update(entity: QadaPrayerEntity) {
            storage.value = storage.value.map { if (it.id == entity.id) entity else it }
        }

        override suspend fun delete(entity: QadaPrayerEntity) {
            storage.value = storage.value.filterNot { it.id == entity.id }
        }

        override suspend fun getById(id: Long): QadaPrayerEntity? = storage.value.find { it.id == id }

        override fun getAll(): Flow<List<QadaPrayerEntity>> =
            storage.map { list -> list.sortedByDescending { it.id } }

        override fun getByPrayer(prayerName: String): Flow<List<QadaPrayerEntity>> =
            storage.map { list -> list.filter { it.prayerName == prayerName }.sortedByDescending { it.id } }

        override fun countByPrayer(prayerName: String): Flow<Int> =
            storage.map { list -> list.count { it.prayerName == prayerName && !it.isDone } }

        override suspend fun getCountByPrayer(prayerName: String): Int =
            storage.value.count { it.prayerName == prayerName && !it.isDone }

        override suspend fun getOldestUndone(prayerName: String): QadaPrayerEntity? =
            storage.value.filter { it.prayerName == prayerName && !it.isDone }
                .minWithOrNull(compareBy<QadaPrayerEntity> { it.dateMillis }.thenBy { it.id })

        override suspend fun getLatestUndone(prayerName: String): QadaPrayerEntity? =
            storage.value.filter { it.prayerName == prayerName && !it.isDone }
                .maxWithOrNull(compareBy<QadaPrayerEntity> { it.dateMillis }.thenBy { it.id })

        override suspend fun getLatestDone(prayerName: String): QadaPrayerEntity? =
            storage.value.filter { it.prayerName == prayerName && it.isDone }
                .maxWithOrNull(compareBy<QadaPrayerEntity> { it.dateMillis }.thenBy { it.id })

        override suspend fun deleteAllByPrayer(prayerName: String) {
            storage.value = storage.value.filterNot { it.prayerName == prayerName }
        }

        override suspend fun deleteAll() {
            storage.value = emptyList()
        }
    }

    private class InMemoryQadaHistoryDao : QadaHistoryDao {
        private val storage = MutableStateFlow<List<QadaHistoryEntity>>(emptyList())
        private var autoId = 1L

        override suspend fun insert(entity: QadaHistoryEntity): Long {
            val id = if (entity.id == 0L) autoId++ else entity.id
            storage.value = storage.value + entity.copy(id = id)
            return id
        }

        override fun getRecent(limit: Int): Flow<List<QadaHistoryEntity>> =
            storage.map { list -> list.sortedByDescending { it.timestampMillis }.take(limit) }

        override suspend fun deleteAll() {
            storage.value = emptyList()
        }
    }
}
