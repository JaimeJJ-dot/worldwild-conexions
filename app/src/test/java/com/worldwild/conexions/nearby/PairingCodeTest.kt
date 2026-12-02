package com.worldwild.conexions.nearby

import org.junit.Assert.*
import org.junit.Test

class PairingCodeTest {

    private val allowedChars = "23456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz"

    @Test
    fun testGenerateFormat() {
        val code = PairingCode.generate()
        assertEquals(8, code.length)
        assertTrue(code.all { it in allowedChars })
        // Ensure no ambiguous characters (0, O, 1, I, l)
        assertFalse(code.any { it in "0O1Il" })
    }

    @Test
    fun testUniquenessIn1000Generations() {
        val codes = mutableSetOf<String>()
        for (i in 0 until 1000) {
            codes.add(PairingCode.generate())
        }
        assertEquals(1000, codes.size)
    }

    @Test
    fun testBuildAndParsePayloadValid() {
        val code = "A3b7K9x2"
        val hostName = "Alice's Phone"
        val payloadUri = PairingCode.buildPayload(code, hostName)

        assertTrue(payloadUri.startsWith("worldwild://join?v=1&c=A3b7K9x2&n="))

        val parsed = PairingCode.parse(payloadUri)
        assertNotNull(parsed)
        assertEquals(1, parsed?.version)
        assertEquals(code, parsed?.code)
        assertEquals(hostName, parsed?.hostName)
    }

    @Test
    fun testParsePayloadInvalidScheme() {
        val invalidUri = "http://join?v=1&c=A3b7K9x2&n=Alice"
        assertNull(PairingCode.parse(invalidUri))
    }

    @Test
    fun testParsePayloadUnknownVersion() {
        val invalidUri = "worldwild://join?v=2&c=A3b7K9x2&n=Alice"
        assertNull(PairingCode.parse(invalidUri))
    }

    @Test
    fun testParsePayloadMalformedCode() {
        val invalidUri1 = "worldwild://join?v=1&c=A3b7K9&n=Alice"
        val invalidUri2 = "worldwild://join?v=1&c=A3b7K902&n=Alice"
        assertNull(PairingCode.parse(invalidUri1))
        assertNull(PairingCode.parse(invalidUri2))
    }
}
