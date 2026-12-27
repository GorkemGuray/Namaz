package co.gorkem.namaz.wear.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QadaPendingQueueTest {

    @Test
    fun add_appendsUniqueActions() {
        var pending = QadaPendingQueue.add(emptyList(), "IMSAK", 1, "id-1")
        pending = QadaPendingQueue.add(pending, "IMSAK", 1, "id-2")
        pending = QadaPendingQueue.add(pending, "AKSAM", -1, "id-3")
        assertEquals(3, pending.size)
        assertEquals(listOf("id-1", "id-2", "id-3"), pending.map { it.id })
    }

    @Test
    fun add_ignoresBlankPrayerZeroDeltaAndBlankId() {
        val original = listOf(PendingQadaAction("id-1", "YATSI", 2))
        assertEquals(original, QadaPendingQueue.add(original, "", 3, "id-2"))
        assertEquals(original, QadaPendingQueue.add(original, "YATSI", 0, "id-2"))
        assertEquals(original, QadaPendingQueue.add(original, "YATSI", 3, ""))
    }

    @Test
    fun applyPending_mergesDeltasClampedToZero() {
        val pending = listOf(
            PendingQadaAction("a", "IMSAK", 2),
            PendingQadaAction("b", "AKSAM", -1)
        )
        val merged = QadaPendingQueue.applyPending(mapOf("IMSAK" to 1), pending)
        assertEquals(3, merged["IMSAK"])
        assertEquals(0, merged["AKSAM"])
    }

    @Test
    fun encodeDecode_roundTripPreservesIdsAndSkipsMalformed() {
        val actions = listOf(
            PendingQadaAction("id-1", "IMSAK", 3),
            PendingQadaAction("id-2", "AKSAM", -2)
        )
        val encoded = QadaPendingQueue.encode(actions) + ";broken"
        assertEquals(actions, QadaPendingQueue.decode(encoded))
    }

    @Test
    fun decode_handlesNullBlankAndCorruptInput() {
        assertTrue(QadaPendingQueue.decode(null).isEmpty())
        assertTrue(QadaPendingQueue.decode("").isEmpty())
        assertTrue(QadaPendingQueue.decode(";;,,").isEmpty())
    }

    @Test
    fun removeSent_keepsActionsAddedWhileSending() {
        val sent = listOf(PendingQadaAction("id-1", "IMSAK", 1))
        val current = sent + PendingQadaAction("id-2", "OGLE", 1)
        val remaining = QadaPendingQueue.removeSent(current, sent)
        assertEquals(listOf("id-2"), remaining.map { it.id })
    }
}
