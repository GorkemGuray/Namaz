package co.gorkem.namaz.core.offline

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class DistrictRef(
    val province: String,
    val district: String,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double
)

data class OfflinePrayerTimes(
    val imsak: String,
    val gunes: String,
    val ogle: String,
    val ikindi: String,
    val aksam: String,
    val yatsi: String,
    val matchedProvince: String? = null,
    val matchedDistrict: String? = null,
    val usedExactDistrict: Boolean = false
)

private data class DistrictDb(
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val alt: Double = 0.0,
    val har: String? = null,
    val off: List<Int>? = null,
    val tz: String? = null
)

class DiyanetOfflineEngine(
    private val databaseJson: String? = null
) {
    private val db: Map<String, Map<String, DistrictDb>> by lazy {
        val json = databaseJson ?: loadBundledDatabase()
        val type = object : TypeToken<Map<String, Map<String, DistrictDb>>>() {}.type
        Gson().fromJson<Map<String, Map<String, DistrictDb>>>(json, type) ?: emptyMap()
    }

    private val refs: List<DistrictRef> by lazy {
        db.flatMap { (province, districts) ->
            districts.map { (district, data) ->
                DistrictRef(province, district, data.lat, data.lng, data.alt)
            }
        }
    }

    private val normalizedProvinceMap: Map<String, String> by lazy {
        db.keys.associateBy { normalize(it) }
    }

    fun listProvinces(): List<String> = db.keys.sortedWith(turkishCollator)

    fun listDistricts(province: String): List<String> {
        val key = db.keys.firstOrNull { it == province }
            ?: db.keys.firstOrNull { normalize(it) == normalize(province) }
            ?: return emptyList()
        return db[key].orEmpty().keys.sortedWith(turkishCollator)
    }

    fun searchDistricts(query: String, limit: Int = 40): List<DistrictRef> {
        val q = normalize(query)
        if (q.isBlank()) return emptyList()
        val scored = refs.mapNotNull { ref ->
            val province = normalize(ref.province)
            val district = normalize(ref.district)
            val full = "$province $district"
            val score = when {
                district == q -> 0
                province == q -> 1
                district.startsWith(q) -> 2
                province.startsWith(q) -> 3
                district.contains(q) -> 4
                province.contains(q) -> 5
                full.contains(q) -> 6
                else -> return@mapNotNull null
            }
            score to ref
        }
        return scored.sortedWith(compareBy<Pair<Int, DistrictRef>> { it.first }.thenBy { normalize(it.second.province) }.thenBy { normalize(it.second.district) })
            .take(limit)
            .map { it.second }
    }

    fun findDistrict(cityQuery: String?, districtQuery: String?): DistrictRef? {
        val city = normalize(cityQuery.orEmpty())
        val district = normalize(districtQuery.orEmpty())
        val provinceKey = if (city.isBlank()) null else normalizedProvinceMap[city]
        if (provinceKey != null && district.isNotBlank()) {
            val provincesDistricts = db[provinceKey].orEmpty()
            val found = provincesDistricts.entries.firstOrNull { normalize(it.key) == district }?.key
            if (found != null) return refs.firstOrNull { it.province == provinceKey && it.district == found }
        }
        if (district.isNotBlank()) {
            val exact = refs.firstOrNull { normalize(it.district) == district }
            if (exact != null) return exact
        }
        if (provinceKey != null) {
            val districts = db[provinceKey].orEmpty()
            if (districts.size == 1) return refs.firstOrNull { it.province == provinceKey }
        }
        if (city.isNotBlank()) {
            val exactDistrict = refs.firstOrNull { normalize(it.district) == city }
            if (exactDistrict != null) return exactDistrict
        }
        return null
    }

    fun nearestDistrict(latitude: Double, longitude: Double, maxKm: Double = 40.0): DistrictRef? {
        var best: DistrictRef? = null
        var bestKm = Double.MAX_VALUE
        refs.forEach { ref ->
            val d = distanceKm(latitude, longitude, ref.latitude, ref.longitude)
            if (d < bestKm) {
                bestKm = d
                best = ref
            }
        }
        return if (bestKm <= maxKm) best else null
    }

    fun times(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        timezone: ZoneId,
        cityName: String = "",
        districtName: String = ""
    ): OfflinePrayerTimes {
        val named = findDistrict(cityName, districtName)
        val inTurkey = isInTurkey(latitude, longitude)
        val target = named ?: if (inTurkey) nearestDistrict(latitude, longitude, TURKEY_SNAP_KM) else null
        if (target != null) {
            val data = db[target.province]?.get(target.district) ?: return computeAstronomical(date, latitude, longitude, 0.0, timezone)
            return computeWithData(date, data, timezone, target.province, target.district, usedExactDistrict = true)
        }
        return computeAstronomical(date, latitude, longitude, 0.0, timezone)
    }

    fun timesForDistrict(
        date: LocalDate,
        province: String,
        district: String,
        timezone: ZoneId? = null
    ): OfflinePrayerTimes? {
        val key = db.keys.firstOrNull { normalize(it) == normalize(province) } ?: return null
        val districtEntry = db[key]?.entries?.firstOrNull { normalize(it.key) == normalize(district) } ?: return null
        val zone = timezone ?: resolveZone(districtEntry.value.tz) ?: ZoneId.of("Europe/Istanbul")
        return computeWithData(date, districtEntry.value, zone, key, districtEntry.key, usedExactDistrict = true)
    }

    private fun computeAstronomical(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        altitude: Double,
        timezone: ZoneId
    ): OfflinePrayerTimes {
        val data = DistrictDb(
            lat = latitude,
            lng = longitude,
            alt = altitude,
            off = GLOBAL_OFFSETS
        )
        return computeWithData(date, data, timezone, null, null, usedExactDistrict = false)
    }

    private fun computeWithData(
        date: LocalDate,
        data: DistrictDb,
        timezone: ZoneId,
        province: String?,
        district: String?,
        usedExactDistrict: Boolean
    ): OfflinePrayerTimes {
        val zone = timezone
        val tzHours = zoneOffsetHours(date, zone)
        val deltas = resolveDeltas(date, data)
        val j = julianDay(date.year, date.monthValue, date.dayOfMonth)
        val sun = sunPosition(j)
        val transit = 12.0 + tzHours - (data.lng / 15.0) - sun.eqt
        val dip = 0.0347 * sqrt(max(0.0, data.alt))
        val horizonAngle = (50.0 / 60.0) + dip
        val fajrHa = hourAngle(18.0, data.lat, sun.decl)
        val sunriseHa = hourAngle(horizonAngle, data.lat, sun.decl)
        val ishaHa = hourAngle(17.0, data.lat, sun.decl)
        val asrLhs = sinDeg(acotDeg(1.0 + tanDeg(abs(sun.decl - data.lat)))) - sinDeg(data.lat) * sinDeg(sun.decl)
        val asrRatio = (asrLhs / (cosDeg(data.lat) * cosDeg(sun.decl))).coerceIn(-1.0, 1.0)
        val asrHa = Math.toDegrees(acos(asrRatio)) / 15.0
        val raw = doubleArrayOf(
            transit - fajrHa + deltas[0] / 60.0,
            transit - sunriseHa + deltas[1] / 60.0,
            transit + deltas[2] / 60.0,
            transit + asrHa + deltas[3] / 60.0,
            transit + sunriseHa + deltas[4] / 60.0,
            transit + ishaHa + deltas[5] / 60.0
        )
        val formatted = raw.map { formatHour(it) }
        return OfflinePrayerTimes(
            imsak = formatted[0],
            gunes = formatted[1],
            ogle = formatted[2],
            ikindi = formatted[3],
            aksam = formatted[4],
            yatsi = formatted[5],
            matchedProvince = province,
            matchedDistrict = district,
            usedExactDistrict = usedExactDistrict
        )
    }

    private fun resolveDeltas(date: LocalDate, data: DistrictDb): IntArray {
        val har = data.har
        if (har != null) {
            val doy = signatureDayIndex(date)
            val idx = min(har.length - 6, doy * 6)
            if (idx >= 0) {
                return IntArray(6) { k -> har[idx + k].code - 77 }
            }
        }
        val off = data.off
        if (off != null && off.size >= 6) {
            return IntArray(6) { k -> off[k] }
        }
        return IntArray(6)
    }

    private fun signatureDayIndex(date: LocalDate): Int {
        if (date.monthValue == 2 && date.dayOfMonth == 29) return 59
        val leap = java.time.Year.isLeap(date.year.toLong())
        val dayIndex = date.dayOfYear - 1
        val normalized = if (leap && date.monthValue > 2) dayIndex - 1 else dayIndex
        return normalized.coerceIn(0, 364)
    }

    private fun formatHour(h: Double): String {
        val frac = h - floor(h)
        var mins = ((frac * 60.0) - 0.035).roundToInt()
        var hrs = floor(h).toInt()
        if (mins == 60) {
            mins = 0
            hrs += 1
        }
        if (mins < 0) {
            mins = 59
            hrs -= 1
        }
        if (hrs >= 24) hrs -= 24
        if (hrs < 0) hrs += 24
        return "%02d:%02d".format(Locale.US, hrs, mins)
    }

    private fun resolveZone(tz: String?): ZoneId? {
        if (tz.isNullOrBlank()) return null
        return try {
            ZoneId.of(tz)
        } catch (_: Exception) {
            null
        }
    }

    private fun zoneOffsetHours(date: LocalDate, zone: ZoneId): Double {
        val noon = ZonedDateTime.of(date, LocalTime.NOON, zone)
        return noon.offset.totalSeconds / 3600.0
    }

    private fun julianDay(y: Int, m0: Int, d: Int): Double {
        var y0 = y
        var m = m0
        if (m <= 2) {
            y0--
            m += 12
        }
        val a = floor(y0 / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y0 + 4716)) + floor(30.6001 * (m + 1)) + d + b - 1524.5
    }

    private data class SunPosition(val decl: Double, val eqt: Double)

    private fun sunPosition(j: Double): SunPosition {
        val t = (j - 2451545.0) / 36525.0
        val l0 = fxa(280.46646 + 36000.76983 * t + 0.0003032 * t * t)
        val m = fxa(357.52911 + 35999.05029 * t - 0.0001537 * t * t)
        val e = 0.016708634 - 0.000042037 * t - 0.0000001267 * t * t
        val c = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sinDeg(m) +
            (0.019993 - 0.000101 * t) * sinDeg(2 * m) +
            0.000289 * sinDeg(3 * m)
        val om = fxa(125.04 - 1934.136 * t)
        val lam = l0 + c - 0.00569 - 0.00478 * sinDeg(om)
        val eps = 23.0 + (26.0 + (21.448 - 46.815 * t - 0.00059 * t * t + 0.001813 * t * t * t) / 60.0) / 60.0 + 0.00256 * cosDeg(om)
        val decl = asinDeg(sinDeg(eps) * sinDeg(lam))
        val y2 = tanDeg(eps / 2.0) * tanDeg(eps / 2.0)
        val eqt = y2 * sinDeg(2 * l0) - 2 * e * sinDeg(m) + 4 * e * y2 * sinDeg(m) * cosDeg(2 * l0) -
            0.5 * y2 * y2 * sinDeg(4 * l0) - 1.25 * e * e * sinDeg(2 * m)
        return SunPosition(decl, eqt * 180.0 / Math.PI * 4.0 / 60.0)
    }

    private fun hourAngle(altitudeDeg: Double, latDeg: Double, declDeg: Double): Double {
        val numerator = -sinDeg(altitudeDeg) - sinDeg(latDeg) * sinDeg(declDeg)
        val denominator = cosDeg(latDeg) * cosDeg(declDeg)
        val ratio = numerator / denominator
        if (ratio > 1.0 || ratio < -1.0) return 0.0
        return Math.toDegrees(acos(ratio)) / 15.0
    }

    private fun fxa(a: Double): Double = a - 360.0 * floor(a / 360.0)

    private fun sinDeg(a: Double): Double = sin(Math.toRadians(a))

    private fun cosDeg(a: Double): Double = cos(Math.toRadians(a))

    private fun tanDeg(a: Double): Double = tan(Math.toRadians(a))

    private fun asinDeg(x: Double): Double = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))

    private fun acotDeg(x: Double): Double = Math.toDegrees(atan(1.0 / x))

    private fun normalize(text: String): String {
        val lower = text.trim().lowercase(Locale.forLanguageTag("tr"))
        val sb = StringBuilder(lower.length)
        lower.forEach { ch ->
            when (ch) {
                'ı', 'İ', 'i' -> sb.append('i')
                'ş' -> sb.append('s')
                'ğ' -> sb.append('g')
                'ü' -> sb.append('u')
                'ö' -> sb.append('o')
                'ç' -> sb.append('c')
                'â' -> sb.append('a')
                'î' -> sb.append('i')
                'û' -> sb.append('u')
                ' ', '-', '_', '\t' -> sb.append(' ')
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    private fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = Math.PI / 180.0
        val x = (lon2 - lon1) * r * cos((lat1 + lat2) / 2.0 * r)
        val y = (lat2 - lat1) * r
        return 6371.0 * sqrt(x * x + y * y)
    }

    private fun isInTurkey(lat: Double, lon: Double): Boolean =
        lat in 35.5..42.4 && lon in 25.5..44.9

    private fun loadBundledDatabase(): String {
        val stream = DiyanetOfflineEngine::class.java.getResourceAsStream("/diyanet_offline_db.json")
            ?: error("diyanet_offline_db.json resource not found")
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    companion object {
        private const val TURKEY_SNAP_KM = 40.0
        private val GLOBAL_OFFSETS = listOf(1, -5, 5, 5, 5, 1)
        private val turkishCollator = java.text.Collator.getInstance(Locale.forLanguageTag("tr"))
    }
}
