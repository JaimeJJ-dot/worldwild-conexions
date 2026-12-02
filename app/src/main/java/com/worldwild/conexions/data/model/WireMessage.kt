package com.worldwild.conexions.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
sealed interface WireMessage {
    val v: Int

    @Serializable
    @SerialName("hello")
    data class Hello(
        override val v: Int = 1,
        val displayName: String,
        val nativeLanguage: String
    ) : WireMessage

    @Serializable
    @SerialName("chat")
    data class Chat(
        override val v: Int = 1,
        val id: String,
        val text: String,
        val sourceLanguage: String,
        val sentAtMillis: Long
    ) : WireMessage

    @Serializable
    @SerialName("ack")
    data class Ack(
        override val v: Int = 1,
        val id: String
    ) : WireMessage

    @Serializable
    @SerialName("bye")
    data class Bye(
        override val v: Int = 1
    ) : WireMessage

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            classDiscriminator = "type"
        }

        fun encode(msg: WireMessage): ByteArray {
            return json.encodeToString(serializer(), msg).toByteArray(Charsets.UTF_8)
        }

        fun decode(bytes: ByteArray): WireMessage? {
            return try {
                val str = bytes.toString(Charsets.UTF_8)
                json.decodeFromString(serializer(), str)
            } catch (e: Exception) {
                null
            }
        }
    }
}
