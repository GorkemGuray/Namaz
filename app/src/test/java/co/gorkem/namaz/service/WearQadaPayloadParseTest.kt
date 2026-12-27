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
    fun ignoresMalformedPayloads() {
        assertTrue(parseWearQadaActions("").isEmpty())
        assertTrue(parseWearQadaActions("IMSAK|-").isEmpty())
        assertTrue(parseWearQadaActions("IMSAK").isEmpty())
        assertTrue(parseWearQadaActions("IMSAK:1,bad").isEmpty())
    }
}
