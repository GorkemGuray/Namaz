package co.gorkem.namaz.wear.data

object QadaPendingQueue {

    fun merge(current: Map<String, Int>, prayerName: String, delta: Int): Map<String, Int> {
        if (prayerName.isBlank() || delta == 0) return current
        val updated = (current[prayerName] ?: 0) + delta
        return if (updated == 0) {
            current - prayerName
        } else {
            current + (prayerName to updated)
        }
    }

    fun encode(counts: Map<String, Int>): String {
        return counts.entries
            .filter { it.key.isNotBlank() && it.value != 0 }
            .joinToString(",") { "${it.key}:${it.value}" }
    }

    fun decode(json: String?): Map<String, Int> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            buildMap {
                json.split(",").forEach { part ->
                    val pieces = part.split(":")
                    if (pieces.size == 2) {
                        val value = pieces[1].trim().toIntOrNull() ?: 0
                        if (pieces[0].isNotBlank() && value != 0) put(pieces[0].trim(), value)
                    }
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
