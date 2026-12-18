package com.ahsan.cyberlab.core

import java.io.InputStream
import java.security.MessageDigest

/**
 * Cryptographic hashing via java.security.MessageDigest.
 * Pure JVM — no Android dependency, fully unit-testable.
 */
object HashUtils {

    fun sha256(bytes: ByteArray): String = digest("SHA-256", bytes)

    fun sha512(bytes: ByteArray): String = digest("SHA-512", bytes)

    fun sha256(text: String): String = sha256(text.toByteArray(Charsets.UTF_8))

    fun sha512(text: String): String = sha512(text.toByteArray(Charsets.UTF_8))

    fun sha256(stream: InputStream): String = digestStream("SHA-256", stream)

    fun sha512(stream: InputStream): String = digestStream("SHA-512", stream)

    private fun digest(algorithm: String, bytes: ByteArray): String {
        return MessageDigest.getInstance(algorithm).digest(bytes).toHex()
    }

    private fun digestStream(algorithm: String, stream: InputStream): String {
        val md = MessageDigest.getInstance(algorithm)
        val buffer = ByteArray(8192)
        var read: Int
        while (stream.read(buffer).also { read = it } != -1) {
            md.update(buffer, 0, read)
        }
        return md.digest().toHex()
    }

    fun ByteArray.toHex(): String {
        val sb = StringBuilder(size * 2)
        for (b in this) sb.append(String.format("%02x", b.toInt() and 0xFF))
        return sb.toString()
    }

    /** Returns true when [candidate] equals the hash of [bytes] (case-insensitive, trimmed). */
    fun verify(algorithm: String, bytes: ByteArray, candidate: String): Boolean {
        val clean = candidate.trim().lowercase()
        if (clean.length != 64 && algorithm == "SHA-256") return false
        if (clean.length != 128 && algorithm == "SHA-512") return false
        val actual = MessageDigest.getInstance(algorithm).digest(bytes).toHex()
        return actual.equals(clean, ignoreCase = true)
    }
}
