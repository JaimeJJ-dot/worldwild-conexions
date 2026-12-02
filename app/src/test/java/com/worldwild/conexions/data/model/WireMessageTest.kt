package com.worldwild.conexions.data.model

import org.junit.Assert.*
import org.junit.Test

class WireMessageTest {

    @Test
    fun testHelloEncodeDecode() {
        val hello = WireMessage.Hello(v = 1, displayName = "Alice", nativeLanguage = "es")
        val bytes = WireMessage.encode(hello)
        val decoded = WireMessage.decode(bytes)

        assertNotNull(decoded)
        assertTrue(decoded is WireMessage.Hello)
        val h = decoded as WireMessage.Hello
        assertEquals(1, h.v)
        assertEquals("Alice", h.displayName)
        assertEquals("es", h.nativeLanguage)
    }

    @Test
    fun testChatEncodeDecode() {
        val chat = WireMessage.Chat(v = 1, id = "123-abc", text = "Hello world", sourceLanguage = "en", sentAtMillis = 1000L)
        val bytes = WireMessage.encode(chat)
        val decoded = WireMessage.decode(bytes)

        assertNotNull(decoded)
        assertTrue(decoded is WireMessage.Chat)
        val c = decoded as WireMessage.Chat
        assertEquals("123-abc", c.id)
        assertEquals("Hello world", c.text)
        assertEquals("en", c.sourceLanguage)
        assertEquals(1000L, c.sentAtMillis)
    }

    @Test
    fun testAckEncodeDecode() {
        val ack = WireMessage.Ack(v = 1, id = "123-abc")
        val bytes = WireMessage.encode(ack)
        val decoded = WireMessage.decode(bytes)

        assertNotNull(decoded)
        assertTrue(decoded is WireMessage.Ack)
        assertEquals("123-abc", (decoded as WireMessage.Ack).id)
    }

    @Test
    fun testByeEncodeDecode() {
        val bye = WireMessage.Bye(v = 1)
        val bytes = WireMessage.encode(bye)
        val decoded = WireMessage.decode(bytes)

        assertNotNull(decoded)
        assertTrue(decoded is WireMessage.Bye)
    }

    @Test
    fun testDecodeGarbageReturnsNull() {
        val garbage = "not a json message".toByteArray(Charsets.UTF_8)
        assertNull(WireMessage.decode(garbage))
    }

    @Test
    fun testDecodeWithUnknownExtraFieldsSucceeds() {
        val jsonWithExtra = "{\"type\":\"bye\",\"v\":1,\"extraField\":\"someValue\"}".toByteArray(Charsets.UTF_8)
        val decoded = WireMessage.decode(jsonWithExtra)
        assertNotNull(decoded)
        assertTrue(decoded is WireMessage.Bye)
    }
}
