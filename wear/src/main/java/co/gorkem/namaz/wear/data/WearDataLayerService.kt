package co.gorkem.namaz.wear.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.Wearable
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume
import javax.inject.Inject
import javax.inject.Singleton

val Context.wearPrayerDataStore: DataStore<Preferences> by preferencesDataStore(name = "wear_prayer_prefs")

@Singleton
class WearDataLayerService @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val prayerRepository: WearPrayerRepository
) {
    private val dataClient: DataClient = Wearable.getDataClient(context)
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val PRAYER_DATA_KEY = stringPreferencesKey("prayer_data_json")
    private val QADA_DATA_KEY = stringPreferencesKey("qada_counts_json")
    private val PENDING_QADA_KEY = stringPreferencesKey("pending_qada_actions")

    private val _prayerData = MutableStateFlow<WearPrayerData?>(null)
    val prayerData: StateFlow<WearPrayerData?> = _prayerData.asStateFlow()

    private val _isPhoneConnected = MutableStateFlow(false)
    val isPhoneConnected: StateFlow<Boolean> = _isPhoneConnected.asStateFlow()

    private val _qadaCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val qadaCounts: StateFlow<Map<String, Int>> = _qadaCounts.asStateFlow()

    private val lock = Any()
    private val qadaFlushMutex = kotlinx.coroutines.sync.Mutex()
    @Volatile
    private var pendingQada: List<PendingQadaAction> = emptyList()

    private val dataListener = DataClient.OnDataChangedListener { events ->
        updateFromDataItems(events)
    }

    companion object {
        private const val PHONE_CAPABILITY = "namaz_phone_app"

        fun parsePrayerData(json: String): WearPrayerData? {
            return try {
                WearPrayerData.fromJson(json)
            } catch (e: Exception) {
                null
            }
        }
    }

    private var isListening = false

    fun startListening() {
        if (isListening) return
        isListening = true
        dataClient.addListener(dataListener)
        runCatching {
            val capabilityClient = Wearable.getCapabilityClient(context)
            capabilityClient.addListener({ capability ->
                if (capability.nodes.isNotEmpty()) {
                    scope.launch { flushPendingQada() }
                }
            }, PHONE_CAPABILITY)
            capabilityClient.getCapability(PHONE_CAPABILITY, com.google.android.gms.wearable.CapabilityClient.FILTER_REACHABLE)
                .addOnSuccessListener { capability ->
                    if (capability.nodes.isNotEmpty()) scope.launch { flushPendingQada() }
                }
        }
        
        scope.launch {
            try {
                context.wearPrayerDataStore.data.first().let { prefs ->
                    val cachedJson = prefs[PRAYER_DATA_KEY]
                    if (cachedJson != null) {
                        val data = parsePrayerData(cachedJson)
                        if (data != null) {
                            _prayerData.value = data
                        }
                    }
                    val cachedQada = prefs[QADA_DATA_KEY]
                    if (cachedQada != null) {
                        parseQadaJson(cachedQada)?.let { _qadaCounts.value = it }
                    }
                    pendingQada = QadaPendingQueue.decode(prefs[PENDING_QADA_KEY])
                }
            } catch (e: Exception) {
            }
            scope.launch { flushPendingQada() }
        }

        dataClient.dataItems.addOnSuccessListener { items ->
            for (item in items) {
                if (item.uri.path == "/namaz_qada_data") {
                    val dataMap = com.google.android.gms.wearable.DataMapItem.fromDataItem(item).dataMap
                    val qadaJson = dataMap.getString("qada_json") ?: continue
                    parseQadaJson(qadaJson)?.let { applyQadaCounts(it) }
                    _isPhoneConnected.value = true
                    continue
                }
                if (item.uri.path == "/namaz_prayer_data") {
                    val dataMap = com.google.android.gms.wearable.DataMapItem.fromDataItem(item).dataMap
                    val json = dataMap.getString("prayer_json") ?: continue
                    val data = parsePrayerData(json)
                    if (data != null) {
                        _prayerData.value = data
                        _isPhoneConnected.value = true
                        savePrayerDataToDisk(json)
                        requestComplicationUpdate()
                    }
                }
            }
            scope.launch { flushPendingQada() }
        }
    }

    fun stopListening() {
        dataClient.removeListener(dataListener)
        isListening = false
    }

    private fun updateFromDataItems(events: DataEventBuffer) {
        for (event in events) {
            if (event.type == DataEvent.TYPE_CHANGED) {
                val dataItem = event.dataItem
                if (dataItem.uri.path == "/namaz_prayer_data" || dataItem.uri.path == "/namaz_qada_data") {
                    val dataMap = com.google.android.gms.wearable.DataMapItem.fromDataItem(dataItem).dataMap
                    if (dataItem.uri.path == "/namaz_qada_data") {
                        val qadaJson = dataMap.getString("qada_json") ?: continue
                        parseQadaJson(qadaJson)?.let { applyQadaCounts(it) }
                        continue
                    }
                    val json = dataMap.getString("prayer_json") ?: continue
                    val data = parsePrayerData(json)
                    if (data != null) {
                        _prayerData.value = data
                        _isPhoneConnected.value = true
                        savePrayerDataToDisk(json)
                        requestComplicationUpdate()
                    }
                }
            }
        }
        events.release()
        scope.launch { flushPendingQada() }
    }

    private fun savePrayerDataToDisk(json: String) {
        scope.launch {
            try {
                context.wearPrayerDataStore.edit { prefs ->
                    prefs[PRAYER_DATA_KEY] = json
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    private fun requestComplicationUpdate() {
        val services = listOf(
            co.gorkem.namaz.wear.complication.PrayerComplicationService::class.java,
            co.gorkem.namaz.wear.complication.PrayerCountdownComplicationService::class.java,
            co.gorkem.namaz.wear.complication.PrayerProgressComplicationService::class.java,
            co.gorkem.namaz.wear.complication.PrayerNextDetailComplicationService::class.java,
            co.gorkem.namaz.wear.complication.PrayerQadaComplicationService::class.java
        )
        for (service in services) {
            try {
                val requester = androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester.create(
                    context = context,
                    complicationDataSourceComponent = android.content.ComponentName(context, service)
                )
                requester.requestUpdateAll()
            } catch (_: Exception) {
            }
        }
        try {
            androidx.wear.tiles.TileService.getUpdater(context)
                .requestUpdate(co.gorkem.namaz.wear.tile.PrayerTileService::class.java)
        } catch (_: Exception) {
        }
    }

    private fun isFresh(data: WearPrayerData, nowMillis: Long): Boolean {
        val today = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy"))
        if (data.date.isNotEmpty() && data.date == today) return true
        return nowMillis - data.timestamp < co.gorkem.namaz.wear.tile.STALE_CACHE_MILLIS
    }

    private fun parseQadaJson(json: String): Map<String, Int>? {
        return try {
            val obj = org.json.JSONObject(json)
            val result = mutableMapOf<String, Int>()
            obj.keys().forEach { key -> result[key] = obj.optInt(key, 0) }
            result
        } catch (_: Exception) {
            null
        }
    }

    private fun qadaToJson(counts: Map<String, Int>): String {
        val obj = org.json.JSONObject()
        counts.forEach { (key, value) -> obj.put(key, value) }
        return obj.toString()
    }

    private fun applyQadaCounts(counts: Map<String, Int>) {
        val merged = QadaPendingQueue.applyPending(counts, pendingQada)
        _qadaCounts.value = merged
        scope.launch {
            runCatching {
                context.wearPrayerDataStore.edit { prefs -> prefs[QADA_DATA_KEY] = qadaToJson(merged) }
            }
        }
        requestComplicationUpdate()
    }

    fun sendQadaAction(prayerName: String, delta: Int) {
        val current = _qadaCounts.value
        val updatedValue = ((current[prayerName] ?: 0) + delta).coerceAtLeast(0)
        val updatedCounts = current + (prayerName to updatedValue)
        _qadaCounts.value = updatedCounts
        val pendingSnapshot = synchronized(lock) {
            pendingQada = QadaPendingQueue.add(
                pendingQada,
                prayerName,
                delta,
                java.util.UUID.randomUUID().toString()
            )
            pendingQada
        }
        scope.launch {
            runCatching {
                context.wearPrayerDataStore.edit { prefs ->
                    prefs[QADA_DATA_KEY] = qadaToJson(updatedCounts)
                    prefs[PENDING_QADA_KEY] = QadaPendingQueue.encode(pendingSnapshot)
                }
            }
            requestComplicationUpdate()
            flushPendingQada()
        }
    }

    private suspend fun flushPendingQada() {
        qadaFlushMutex.withLock {
            val snapshot = synchronized(lock) { pendingQada }
            if (snapshot.isEmpty()) return@withLock
            val node = try {
                com.google.android.gms.tasks.Tasks.await(
                    Wearable.getNodeClient(context).connectedNodes,
                    5,
                    java.util.concurrent.TimeUnit.SECONDS
                ).firstOrNull()
            } catch (_: Exception) {
                null
            } ?: return@withLock
            val payload = QadaPendingQueue.encode(snapshot).toByteArray(Charsets.UTF_8)
            val sent = runCatching {
                com.google.android.gms.tasks.Tasks.await(
                    Wearable.getMessageClient(context).sendMessage(node.id, "/namaz_qada_action", payload),
                    5,
                    java.util.concurrent.TimeUnit.SECONDS
                )
                true
            }.getOrDefault(false)
            if (!sent) return@withLock
            val remaining = synchronized(lock) {
                val rem = QadaPendingQueue.removeSent(pendingQada, snapshot)
                pendingQada = rem
                rem
            }
            try {
                context.wearPrayerDataStore.edit { prefs ->
                    prefs[PENDING_QADA_KEY] = QadaPendingQueue.encode(remaining)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun saveStandalonePrayerData(data: WearPrayerData) {
        val standalone = data.copy(isStandalone = true)
        _prayerData.value = standalone
        savePrayerDataToDisk(WearPrayerData.toJson(standalone))
        requestComplicationUpdate()
    }

    @Volatile
    private var lastStandaloneAttemptMs: Long = 0L

    private fun scheduleBackgroundStandaloneRefresh(cached: WearPrayerData?) {
        val now = System.currentTimeMillis()
        if (now - lastStandaloneAttemptMs < 15 * 60 * 1000L) return
        lastStandaloneAttemptMs = now
        val base = cached ?: _prayerData.value
        scope.launch {
            try {
                val lat = base?.latitude?.takeIf { it != 0.0 } ?: WearPrayerRepository.DEFAULT_LATITUDE
                val lon = base?.longitude?.takeIf { it != 0.0 } ?: WearPrayerRepository.DEFAULT_LONGITUDE
                val district = base?.districtId?.takeIf { it.isNotBlank() } ?: WearPrayerRepository.DEFAULT_DISTRICT_ID
                val dataSource = base?.dataSource ?: 0
                val method = base?.method ?: 13
                val school = base?.school ?: 0
                val timezone = base?.timezone?.takeIf { it.isNotBlank() } ?: java.time.ZoneId.systemDefault().id
                prayerRepository.loadStandalone(
                    latitude = lat,
                    longitude = lon,
                    districtId = district,
                    method = method,
                    school = school,
                    dataSource = dataSource,
                    timezone = timezone
                ).collect { result ->
                    result.onSuccess { prayers ->
                        val zone = runCatching { java.time.ZoneId.of(timezone) }
                            .getOrDefault(java.time.ZoneId.systemDefault())
                        val saved = WearPrayerData(
                            cityName = base?.cityName?.takeIf { it.isNotBlank() }
                                ?: context.getString(co.gorkem.namaz.wear.R.string.wear_unknown_location),
                            prayers = prayers,
                            nextPrayer = null,
                            kerahat = null,
                            themeId = base?.themeId ?: 0,
                            latitude = lat,
                            longitude = lon,
                            timestamp = System.currentTimeMillis(),
                            districtId = district,
                            dataSource = dataSource,
                            date = java.time.LocalDate.now(zone).format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy")),
                            timezone = timezone,
                            method = method,
                            school = school,
                            isStandalone = true
                        )
                        saveStandalonePrayerData(saved)
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    suspend fun getLatestPrayerData(): WearPrayerData? {
        val now = System.currentTimeMillis()
        val current = _prayerData.value
        if (current != null && isFresh(current, now)) return current

        var fallback: WearPrayerData? = current
        try {
            val prefs = context.wearPrayerDataStore.data.first()
            val cachedJson = prefs[PRAYER_DATA_KEY]
            if (cachedJson != null) {
                val data = parsePrayerData(cachedJson)
                if (data != null) {
                    _prayerData.value = data
                    fallback = data
                    if (isFresh(data, now)) return data
                }
            }
        } catch (_: Exception) {
        }

        val live = fetchLatestFromDataLayer()
        if (live != null) return live
        scheduleBackgroundStandaloneRefresh(fallback)
        return fallback
    }

    private suspend fun fetchLatestFromDataLayer(): WearPrayerData? {
        return suspendCancellableCoroutine { cont ->
            dataClient.dataItems.addOnSuccessListener { items ->
                if (!cont.isActive) return@addOnSuccessListener
                var resolved: WearPrayerData? = null
                var resolvedJson: String? = null
                for (item in items) {
                    if (item.uri.path == "/namaz_prayer_data") {
                        val dataMap = com.google.android.gms.wearable.DataMapItem.fromDataItem(item).dataMap
                        val json = dataMap.getString("prayer_json") ?: continue
                        val data = parsePrayerData(json)
                        if (data != null) {
                            resolved = data
                            resolvedJson = json
                            break
                        }
                    }
                }
                val safeResolved = resolved
                if (safeResolved != null) {
                    _prayerData.value = safeResolved
                    _isPhoneConnected.value = true
                    resolvedJson?.let { savePrayerDataToDisk(it) }
                }
                if (cont.isActive) cont.resume(resolved)
            }.addOnFailureListener {
                if (cont.isActive) cont.resume(null)
            }
        }
    }
}
