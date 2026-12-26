package co.gorkem.namaz.domain.model

import androidx.annotation.StringRes
import co.gorkem.namaz.R
import java.util.Locale

enum class PrayerName(@StringRes val nameRes: Int) {
    IMSAK(R.string.prayer_imsak),
    GUNES(R.string.prayer_gunes),
    OGLE(R.string.prayer_ogle),
    IKINDI(R.string.prayer_ikindi),
    AKSAM(R.string.prayer_aksam),
    YATSI(R.string.prayer_yatsi);

    companion object {
        fun fromName(name: String): PrayerName {
            return when (name.trim().lowercase(Locale.forLanguageTag("tr"))) {
                "imsak", "ımsak", "fajr" -> IMSAK
                "gunes", "güneş", "sunrise" -> GUNES
                "ogle", "öğle", "dhuhr" -> OGLE
                "ikindi", "asr" -> IKINDI
                "aksam", "akşam", "maghrib" -> AKSAM
                "yatsi", "yatsı", "isha" -> YATSI
                else -> throw IllegalArgumentException("Unknown prayer name: $name")
            }
        }
    }
}
