package co.gorkem.namaz.data.repository

import co.gorkem.namaz.data.local.room.QadaHistoryDao
import co.gorkem.namaz.data.local.room.QadaHistoryEntity
import co.gorkem.namaz.data.local.room.QadaPrayerDao
import co.gorkem.namaz.data.local.room.QadaPrayerEntity
import co.gorkem.namaz.data.local.room.toDomain
import co.gorkem.namaz.data.local.room.toEntity
import co.gorkem.namaz.domain.model.PrayerName
import co.gorkem.namaz.domain.model.QadaHistoryEntry
import co.gorkem.namaz.domain.model.QadaPrayer
import co.gorkem.namaz.domain.repository.QadaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QadaRepositoryImpl @Inject constructor(
    private val qadaPrayerDao: QadaPrayerDao,
    private val qadaHistoryDao: QadaHistoryDao? = null
) : QadaRepository {

    private val qadaPrayers = listOf(
        PrayerName.IMSAK,
        PrayerName.OGLE,
        PrayerName.IKINDI,
        PrayerName.AKSAM,
        PrayerName.YATSI
    )

    private suspend fun recordHistory(prayerName: String, delta: Int, source: String) {
        qadaHistoryDao?.insert(
            QadaHistoryEntity(
                prayerName = prayerName,
                delta = delta,
                timestampMillis = System.currentTimeMillis(),
                source = source
            )
        )
    }

    override fun getAll(): Flow<List<QadaPrayer>> = qadaPrayerDao.getAll().map { list ->
        list.map { it.toDomain() }
    }

    override fun getByPrayer(prayerName: String): Flow<List<QadaPrayer>> =
        qadaPrayerDao.getByPrayer(prayerName).map { list ->
            list.map { it.toDomain() }
        }

    override fun getCountByPrayer(prayerName: String): Flow<Int> =
        qadaPrayerDao.countByPrayer(prayerName)

    override fun getQadaCounts(): Flow<Map<PrayerName, Int>> {
        val prayerFlows = PrayerName.values().map { prayer ->
            qadaPrayerDao.countByPrayer(prayer.name).map { count -> prayer to count }
        }
        return combine(prayerFlows) { pairs ->
            pairs.toMap()
        }
    }

    override suspend fun getById(id: Long): QadaPrayer? =
        qadaPrayerDao.getById(id)?.toDomain()

    override suspend fun insert(qada: QadaPrayer): Long =
        qadaPrayerDao.insert(qada.toEntity())

    override suspend fun update(qada: QadaPrayer) =
        qadaPrayerDao.update(qada.toEntity())

    override suspend fun delete(qada: QadaPrayer) =
        qadaPrayerDao.delete(qada.toEntity())

    override suspend fun toggleQada(id: Long) {
        val existing = qadaPrayerDao.getById(id) ?: return
        qadaPrayerDao.update(existing.copy(isDone = !existing.isDone))
    }

    override suspend fun addQada(prayerName: String, count: Int) {
        val safeCount = count.coerceAtLeast(1)
        val now = System.currentTimeMillis()
        qadaPrayerDao.insertAll((1..safeCount).map {
            QadaPrayerEntity(
                prayerName = prayerName,
                dateMillis = now,
                isDone = false
            )
        })
        recordHistory(prayerName, safeCount, "phone")
    }

    override suspend fun completeQada(prayerName: String) {
        val oldestUndone = qadaPrayerDao.getOldestUndone(prayerName) ?: return
        qadaPrayerDao.update(oldestUndone.copy(isDone = true, dateMillis = System.currentTimeMillis()))
        recordHistory(prayerName, -1, "phone")
    }

    override suspend fun deleteAll() {
        qadaPrayerDao.deleteAll()
    }

    override fun getHistory(limit: Int): Flow<List<QadaHistoryEntry>> {
        val dao = qadaHistoryDao ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        return dao.getRecent(limit).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun undoComplete(prayerName: String): Boolean {
        val latestDone = qadaPrayerDao.getLatestDone(prayerName) ?: return false
        qadaPrayerDao.update(latestDone.copy(isDone = false))
        recordHistory(prayerName, 1, "undo")
        return true
    }

    override suspend fun undoAdd(prayerName: String): Boolean {
        val latestUndone = qadaPrayerDao.getAll().first()
            .filter { it.prayerName == prayerName && !it.isDone }
            .maxWithOrNull(compareBy<QadaPrayerEntity> { it.dateMillis }.thenBy { it.id })
            ?: return false
        qadaPrayerDao.delete(latestUndone)
        recordHistory(prayerName, -1, "undo")
        return true
    }

    override suspend fun clearHistory() {
        qadaHistoryDao?.deleteAll()
    }

    override suspend fun addDebtToAll(count: Int): Map<PrayerName, Int> {
        val safeCount = count.coerceAtLeast(1)
        val now = System.currentTimeMillis()
        qadaPrayers.forEach { prayer ->
            qadaPrayerDao.insertAll((1..safeCount).map {
                QadaPrayerEntity(
                    prayerName = prayer.name,
                    dateMillis = now,
                    isDone = false
                )
            })
            recordHistory(prayer.name, safeCount, "calculator")
        }
        return qadaPrayers.associateWith { safeCount }
    }
}
