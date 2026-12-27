package co.gorkem.namaz.wear.data

data class PendingQadaAction(
    val id: String,
    val prayerName: String,
    val delta: Int
)

object QadaPendingQueue {

    fun add(
        current: List<PendingQadaAction>,
        prayerName: String,
        delta: Int,
        id: String
    ): List<PendingQadaAction> {
        if (prayerName.isBlank() || delta == 0 || id.isBlank()) return current
        return current + PendingQadaAction(id = id, prayerName = prayerName, delta = delta)
    }

    fun applyPending(counts: Map<String, Int>, pending: List<PendingQadaAction>): Map<String, Int> {
        val merged = counts.toMutableMap()
        pending.forEach { action ->
            merged[action.prayerName] = ((merged[action.prayerName] ?: 0) + action.delta).coerceAtLeast(0)
        }
        return merged
    }

    fun encode(actions: List<PendingQadaAction>): String {
        return actions
            .filter { it.id.isNotBlank() && it.prayerName.isNotBlank() && it.delta != 0 }
            .joinToString(";") { "${it.id},${it.prayerName},${it.delta}" }
    }

    fun decode(raw: String?): List<PendingQadaAction> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            raw.split(";").mapNotNull { part ->
                val pieces = part.split(",")
                if (pieces.size != 3) return@mapNotNull null
                val id = pieces[0].trim()
                val prayer = pieces[1].trim()
                val delta = pieces[2].trim().toIntOrNull() ?: return@mapNotNull null
                if (id.isBlank() || prayer.isBlank() || delta == 0) null
                else PendingQadaAction(id, prayer, delta)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun removeSent(current: List<PendingQadaAction>, sent: List<PendingQadaAction>): List<PendingQadaAction> {
        val sentIds = sent.map { it.id }.toSet()
        return current.filterNot { it.id in sentIds }
    }
}
