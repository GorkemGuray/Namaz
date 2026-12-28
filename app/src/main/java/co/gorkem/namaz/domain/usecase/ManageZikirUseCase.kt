package co.gorkem.namaz.domain.usecase

import co.gorkem.namaz.domain.model.Zikir
import co.gorkem.namaz.domain.repository.ZikirRepository
import javax.inject.Inject

class ManageZikirUseCase @Inject constructor(
    private val repository: ZikirRepository
) {
    suspend fun addZikir(title: String, targetCount: Int, isNamazTesbihati: Boolean = false): Long {
        return repository.insertZikir(
            Zikir(
                title = title,
                targetCount = targetCount,
                currentCount = 0,
                isNamazTesbihati = isNamazTesbihati,
                currentPhase = 0
            )
        )
    }

    suspend fun deleteZikir(zikir: Zikir) {
        repository.deleteZikir(zikir)
    }

    suspend fun updateCount(id: Int, count: Int, phase: Int) {
        repository.updateCountAndPhase(id, count, phase)
    }

    suspend fun updateZikirDetails(id: Int, title: String, targetCount: Int) {
        repository.updateZikirDetails(id, title, targetCount)
    }

    suspend fun resetZikir(id: Int) {
        repository.updateCountAndPhase(id, 0, 0)
    }

    suspend fun incrementZikir(id: Int) {
        repository.incrementCount(id)
    }

    suspend fun decrementZikir(id: Int) {
        repository.decrementCount(id)
    }
}
