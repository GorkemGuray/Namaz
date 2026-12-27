package co.gorkem.namaz.service

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import co.gorkem.namaz.domain.repository.QadaRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class WearActionListenerService : WearableListenerService() {

    @Inject
    lateinit var qadaRepository: QadaRepository

    @Inject
    lateinit var wearSyncManager: WearSyncManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(event: MessageEvent) {
        if (event.path != QADA_ACTION_PATH) return
        val payload = String(event.data, Charsets.UTF_8)
        val parsed = parseWearQadaBatch(payload)
        if (parsed.isEmpty()) return
        val prefs = applicationContext.getSharedPreferences(WEAR_QADA_PREFS, android.content.Context.MODE_PRIVATE)
        val seen = parseSeenIds(prefs.getString(KEY_SEEN_ACTION_IDS, null))
        val fresh = parsed.filter { it.id == null || it.id !in seen }
        if (fresh.isEmpty()) return
        val freshIds = fresh.mapNotNull { it.id }
        if (freshIds.isNotEmpty()) {
            prefs.edit().putString(KEY_SEEN_ACTION_IDS, encodeSeenIds(seen + freshIds)).apply()
        }
        serviceScope.launch {
            fresh.forEach { action ->
                val prayerName = action.prayerName
                val delta = action.delta
                if (delta < 0) {
                    repeat(-delta.coerceAtMost(100)) { qadaRepository.completeQada(prayerName) }
                } else if (delta > 0) {
                    qadaRepository.addQada(prayerName, delta.coerceAtMost(100))
                }
            }
            val counts = qadaRepository.getQadaCounts().first()
            wearSyncManager.syncQadaCounts(counts.mapKeys { it.key.name })
        }
    }

    companion object {
        const val QADA_ACTION_PATH = "/namaz_qada_action"
    }
}


data class WearQadaAction(
    val id: String?,
    val prayerName: String,
    val delta: Int
)

fun parseWearQadaBatch(payload: String): List<WearQadaAction> {
    val trimmed = payload.trim()
    if (trimmed.isEmpty()) return emptyList()
    if (trimmed.startsWith("{")) {
        return try {
            val obj = org.json.JSONObject(trimmed)
            obj.keys().asSequence().mapNotNull { key ->
                val delta = obj.optInt(key, 0)
                if (delta == 0) null else WearQadaAction(null, key, delta)
            }.toList()
        } catch (_: Exception) {
            emptyList()
        }
    }
    if (trimmed.contains("|")) {
        val parts = trimmed.split("|")
        if (parts.size != 2) return emptyList()
        val delta = parts[1].toIntOrNull() ?: return emptyList()
        if (delta == 0) return emptyList()
        return listOf(WearQadaAction(null, parts[0], delta))
    }
    val looksLikeIdBatch = trimmed.contains(";") ||
        (trimmed.split(",").size == 3 && !trimmed.contains(":") && !trimmed.contains("|"))
    if (looksLikeIdBatch) {
        return trimmed.split(";").mapNotNull { part ->
            val pieces = part.split(",")
            if (pieces.size != 3) return@mapNotNull null
            val id = pieces[0].trim()
            val prayer = pieces[1].trim()
            val delta = pieces[2].trim().toIntOrNull() ?: return@mapNotNull null
            if (id.isBlank() || prayer.isBlank() || delta == 0) null
            else WearQadaAction(id, prayer, delta)
        }
    }
    val result = mutableListOf<WearQadaAction>()
    trimmed.split(",").forEach { part ->
        val pieces = part.split(":")
        if (pieces.size != 2) return emptyList()
        val delta = pieces[1].trim().toIntOrNull() ?: return emptyList()
        if (pieces[0].isBlank()) return emptyList()
        if (delta != 0) result.add(WearQadaAction(null, pieces[0].trim(), delta))
    }
    return result
}

fun parseWearQadaActions(payload: String): List<Pair<String, Int>> =
    parseWearQadaBatch(payload).map { it.prayerName to it.delta }

fun parseSeenIds(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

fun encodeSeenIds(ids: List<String>): String {
    return ids.distinct().takeLast(MAX_SEEN_IDS).joinToString(",")
}

private const val MAX_SEEN_IDS = 100
private const val WEAR_QADA_PREFS = "wear_qada_dedupe"
private const val KEY_SEEN_ACTION_IDS = "seen_action_ids"
