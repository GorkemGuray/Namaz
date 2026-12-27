package co.gorkem.namaz.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WearQadaPayloadParseTest {

    @Test
    fun parsesLegacySingleAction() {
        assertEquals(listOf("AKSAM" to -1), parseWearQadaActions("AKSAM|-1"))
    }

    @Test
    fun parsesQueuedBatchPayload() {
        val parsed = parseWearQadaActions("IMSAK:2,AKSAM:-1,OGLE:0")
        assertEquals(listOf("IMSAK" to 2, "AKSAM" to -1), parsed)
    }

    @Test
    fun parsesIdBatchPayloadWithSingleAndMultipleActions() {
        val single = parseWearQadaBatch("id-1,IMSAK,2")
        assertEquals(1, single.size)
        assertEquals("id-1", single[0].id)
        assertEquals("IMSAK", single[0].prayerName)
        assertEquals(2, single[0].delta)
        val multi = parseWearQadaBatch("id-1,IMSAK,2;id-2,AKSAM,-1;bad")
        assertEquals(listOf("IMSAK" to 2, "AKSAM" to -1), multi.map { it.prayerName to it.delta })
    }

    @Test
    fun seenIdsDedupeKeepsLastHundred() {
        val ids = (1..120).map { "id-$it" }
        val encoded = encodeSeenIds(ids)
        val decoded = parseSeenIds(encoded)
        assertEquals(100, decoded.size)
        assertEquals("id-21", decoded.first())
        assertEquals("id-120", decoded.last())
        assertTrue(parseSeenIds(null).isEmpty())
    }

    @Test
    fun ignoresMalformedPayloads() {
        assertTrue(parseWearQadaActions("").isEmpty())
        assertTrue(parseWearQadaActions("IMSAK|-").isEmpty())
        assertTrue(parseWearQadaActions("IMSAK").isEmpty())
        assertTrue(parseWearQadaActions("IMSAK:1,bad").isEmpty())
    }
}
