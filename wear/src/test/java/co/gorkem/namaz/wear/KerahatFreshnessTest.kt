package co.gorkem.namaz.wear

import co.gorkem.namaz.wear.data.WearKerahatInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class KerahatFreshnessTest {

    @Test
    fun activeKerahat_remainingMinutesDecreaseWithElapsedTime() {
        val syncAt = 1_700_000_000_000L
        val kerahat = WearKerahatInfo(
            isCurrentlyKerahat = true,
            prayerName = "GUNES",
            remainingMinutes = 20
        )
        val effective = resolveEffectiveKerahat(kerahat, syncAt, syncAt + 5 * 60_000L)
        assertNotNull(effective)
        assertEquals(15L, effective!!.remainingMinutes)
        assertEquals(true, effective.isCurrentlyKerahat)
    }

    @Test
    fun expiredKerahat_isHidden() {
        val syncAt = 1_700_000_000_000L
        val kerahat = WearKerahatInfo(
            isCurrentlyKerahat = true,
            prayerName = "GUNES",
            remainingMinutes = 5
        )
        assertNull(resolveEffectiveKerahat(kerahat, syncAt, syncAt + 6 * 60_000L))
    }

    @Test
    fun nullKerahat_staysNull() {
        assertNull(resolveEffectiveKerahat(null, 0L, 1000L))
    }
}
