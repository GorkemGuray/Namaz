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
        val actions = parseWearQadaActions(payload)
        if (actions.isEmpty()) return
        serviceScope.launch {
            actions.forEach { (prayerName, delta) ->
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


fun parseWearQadaActions(payload: String): List<Pair<String, Int>> {
    val trimmed = payload.trim()
    if (trimmed.isEmpty()) return emptyList()
    if (trimmed.startsWith("{")) {
        return try {
            val obj = org.json.JSONObject(trimmed)
            obj.keys().asSequence().mapNotNull { key ->
                val delta = obj.optInt(key, 0)
                if (delta == 0) null else key to delta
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
        return listOf(parts[0] to delta)
    }
    val result = mutableListOf<Pair<String, Int>>()
    trimmed.split(",").forEach { part ->
        val pieces = part.split(":")
        if (pieces.size != 2) return emptyList()
        val delta = pieces[1].trim().toIntOrNull() ?: return emptyList()
        if (pieces[0].isBlank()) return emptyList()
        if (delta != 0) result.add(pieces[0].trim() to delta)
    }
    return result
}
