package co.gorkem.namaz.domain.calculator

data class CalculationMethod(
    val fajrAngle: Double = -18.0,
    val ishaAngle: Double = -17.0,
    val asrShadowFactor: Double = 1.0,
    val sunriseOffsetMinutes: Int = -7,
    val dhuhrOffsetMinutes: Int = 5,
    val asrOffsetMinutes: Int = 4,
    val maghribOffsetMinutes: Int = 7,
    val imsakOffsetMinutes: Int = 0,
    val ishaIntervalMinutes: Int? = null
) {
    companion object {
        val DIYANET = CalculationMethod()
        val MWL = CalculationMethod(fajrAngle = -18.0, ishaAngle = -17.0)
        val ISNA = CalculationMethod(fajrAngle = -15.0, ishaAngle = -15.0)
        val UMM_AL_QURA = CalculationMethod(
            fajrAngle = -18.5,
            ishaAngle = -17.0,
            ishaIntervalMinutes = 90
        )

        fun fromMethodCode(code: Int): CalculationMethod = when (code) {
            2 -> ISNA
            3 -> MWL
            4 -> UMM_AL_QURA
            else -> DIYANET
        }
    }
}

data class CalculatedPrayerTimes(
    val imsak: Int,
    val gunes: Int,
    val ogle: Int,
    val ikindi: Int,
    val aksam: Int,
    val yatsi: Int
)
