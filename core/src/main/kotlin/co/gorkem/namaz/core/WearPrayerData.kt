package co.gorkem.namaz.core

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class WearPrayerData(
    val cityName: String,
    val prayers: List<WearPrayerItem>,
    val nextPrayer: WearNextPrayer?,
    val kerahat: WearKerahatInfo?,
    val themeId: Int = 0,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis(),
    val districtId: String = "",
    val dataSource: Int = 0,
    val date: String = "",
    val timezone: String = "Europe/Istanbul",
    val method: Int = 13,
    val school: Int = 0,
    val isStandalone: Boolean = false,
    val qadaCounts: Map<String, Int> = emptyMap()
) {
    companion object {
        private val gson = Gson()
        fun toJson(data: WearPrayerData): String = gson.toJson(data)
        fun fromJson(json: String): WearPrayerData {
            val root = com.google.gson.JsonParser.parseString(json).asJsonObject
            fun string(key: String, default: String = ""): String {
                val value = root.get(key) ?: return default
                return if (value.isJsonNull) default else value.asString
            }
            fun int(key: String, default: Int): Int {
                val value = root.get(key) ?: return default
                return if (value.isJsonNull) default else value.asInt
            }
            fun long(key: String, default: Long): Long {
                val value = root.get(key) ?: return default
                return if (value.isJsonNull) default else value.asLong
            }
            fun double(key: String, default: Double): Double {
                val value = root.get(key) ?: return default
                return if (value.isJsonNull) default else value.asDouble
            }
            fun bool(key: String, default: Boolean): Boolean {
                val value = root.get(key) ?: return default
                return if (value.isJsonNull) default else value.asBoolean
            }
            val prayers = root.get("prayers")?.takeIf { it.isJsonArray }?.let {
                gson.fromJson(it, Array<WearPrayerItem>::class.java)?.toList()
            } ?: emptyList()
            val nextPrayer = root.get("nextPrayer")?.takeIf { it.isJsonObject }?.let {
                gson.fromJson(it, WearNextPrayer::class.java)
            }
            val kerahat = root.get("kerahat")?.takeIf { it.isJsonObject }?.let {
                gson.fromJson(it, WearKerahatInfo::class.java)
            }
            val qadaCounts: Map<String, Int> = root.get("qadaCounts")?.takeIf { it.isJsonObject }?.let { element ->
                val type = object : TypeToken<Map<String, Int>>() {}.type
                gson.fromJson<Map<String, Int>>(element, type)
            } ?: emptyMap()
            val timezone = string("timezone").takeIf { it.isNotBlank() } ?: "Europe/Istanbul"
            val method = int("method", 13).let { if (it > 0) it else 13 }
            val timestamp = long("timestamp", 0L).let { if (it > 0) it else System.currentTimeMillis() }
            return WearPrayerData(
                cityName = string("cityName"),
                prayers = prayers,
                nextPrayer = nextPrayer,
                kerahat = kerahat,
                themeId = int("themeId", 0),
                latitude = double("latitude", 0.0),
                longitude = double("longitude", 0.0),
                timestamp = timestamp,
                districtId = string("districtId"),
                dataSource = int("dataSource", 0),
                date = string("date"),
                timezone = timezone,
                method = method,
                school = int("school", 0),
                isStandalone = bool("isStandalone", false),
                qadaCounts = qadaCounts
            )
        }
    }
}

data class WearPrayerItem(
    val name: String,
    val time: String
)

data class WearNextPrayer(
    val name: String,
    val time: String,
    val remainingMinutes: Long,
    val targetTimeMillis: Long = 0L
)

data class WearKerahatInfo(
    val isCurrentlyKerahat: Boolean,
    val prayerName: String,
    val remainingMinutes: Long
)
