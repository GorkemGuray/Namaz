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
        val parts = payload.split("|")
        if (parts.size != 2) return
        val prayerName = parts[0]
        val delta = parts[1].toIntOrNull() ?: return
        serviceScope.launch {
            if (delta < 0) {
                repeat(-delta.coerceAtMost(10)) { qadaRepository.completeQada(prayerName) }
            } else if (delta > 0) {
                qadaRepository.addQada(prayerName, delta.coerceAtMost(10))
            }
            val counts = qadaRepository.getQadaCounts().first()
            wearSyncManager.syncQadaCounts(counts.mapKeys { it.key.name })
        }
    }

    companion object {
        const val QADA_ACTION_PATH = "/namaz_qada_action"
    }
}
