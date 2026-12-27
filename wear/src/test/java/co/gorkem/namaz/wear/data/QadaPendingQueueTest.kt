package co.gorkem.namaz.wear.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QadaPendingQueueTest {

    @Test
    fun merge_accumulatesDeltasPerPrayer() {
        var pending = QadaPendingQueue.merge(emptyMap(), "IMSAK", 1)
        pending = QadaPendingQueue.merge(pending, "IMSAK", 1)
        pending = QadaPendingQueue.merge(pending, "AKSAM", -1)
        assertEquals(2, pending["IMSAK"])
        assertEquals(-1, pending["AKSAM"])
    }

    @Test
    fun merge_removesEntryWhenNetDeltaIsZero() {
        val pending = QadaPendingQueue.merge(mapOf("OGLE" to 1), "OGLE", -1)
        assertTrue(pending.isEmpty())
    }

    @Test
    fun merge_ignoresBlankPrayerAndZeroDelta() {
        val original = mapOf("YATSI" to 2)
        assertEquals(original, QadaPendingQueue.merge(original, "", 3))
        assertEquals(original, QadaPendingQueue.merge(original, "YATSI", 0))
    }

    @Test
    fun encodeDecode_roundTripDropsZeroValues() {
        val encoded = QadaPendingQueue.encode(mapOf("IMSAK" to 3, "AKSAM" to -2, "OGLE" to 0))
        val decoded = QadaPendingQueue.decode(encoded)
        assertEquals(mapOf("IMSAK" to 3, "AKSAM" to -2), decoded)
    }

    @Test
    fun decode_handlesNullBlankAndCorruptInput() {
        assertTrue(QadaPendingQueue.decode(null).isEmpty())
        assertTrue(QadaPendingQueue.decode("").isEmpty())
        assertTrue(QadaPendingQueue.decode("{broken").isEmpty())
    }
}
