package com.worldwild.conexions.nearby

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class PairingPayload(
    val version: Int,
    val code: String,
    val hostName: String
)

object PairingCode {
    // 8 characters, excluding ambiguous characters: 0, O, 1, I, l
    private const val ALLOWED_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz"
    private const val CODE_LENGTH = 8
    private val secureRandom = java.security.SecureRandom()

    fun generate(): String {
        val sb = StringBuilder(CODE_LENGTH)
        for (i in 0 until CODE_LENGTH) {
            val index = secureRandom.nextInt(ALLOWED_CHARS.length)
            sb.append(ALLOWED_CHARS[index])
        }
        return sb.toString()
    }

    fun buildPayload(code: String, hostName: String): String {
        val encodedName = URLEncoder.encode(hostName, StandardCharsets.UTF_8.toString())
        return "worldwild://join?v=1&c=$code&n=$encodedName"
    }

    fun parse(raw: String): PairingPayload? {
        return try {
            val uri = URI.create(raw)
            if (uri.scheme != "worldwild" || uri.host != "join") return null

            val query = uri.query ?: return null
            val params = query.split("&").associate {
                val parts = it.split("=", limit = 2)
                if (parts.size == 2) parts[0] to parts[1] else parts[0] to ""
            }

            val version = params["v"]?.toIntOrNull() ?: return null
            if (version != 1) return null

            val code = params["c"] ?: return null
            if (code.length != CODE_LENGTH || !code.all { it in ALLOWED_CHARS }) return null

            val rawName = params["n"] ?: return null
            val hostName = URLDecoder.decode(rawName, StandardCharsets.UTF_8.toString())

            PairingPayload(version = version, code = code, hostName = hostName)
        } catch (e: Exception) {
            null
        }
    }
}
