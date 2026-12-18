package com.ahsan.cyberlab

import com.ahsan.cyberlab.core.HashUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** SHA-256 / SHA-512 against published known vectors. */
class HashUtilsTest {

    @Test
    fun sha256_ofAbc_matchesKnownVector() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            HashUtils.sha256("abc")
        )
    }

    @Test
    fun sha256_ofEmpty_matchesKnownVector() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            HashUtils.sha256("")
        )
    }

    @Test
    fun sha512_ofAbc_matchesKnownVector() {
        assertEquals(
            "ddaf35a193617abacc417349ae20413112e6fa4e89a97ea20a9eeee64b55d39a2192992a274fc1a836ba3c23a3feebbd454d4423643ce80e2a9ac94fa54ca49f",
            HashUtils.sha512("abc")
        )
    }

    @Test
    fun sha512_ofEmpty_matchesKnownVector() {
        assertEquals(
            "cf83e1357eefb8bdf1542850d66d8007d620e4050b5715dc83f4a921d36ce9ce47d0d13c5d85f2b0ff8318d2877eec2f63b931bd47417a81a538327af927da3e",
            HashUtils.sha512("")
        )
    }

    @Test
    fun sha256_stream_matchesStringVersion() {
        val bytes = "AH Cyber Lab test".toByteArray(Charsets.UTF_8)
        assertEquals(HashUtils.sha256(bytes), HashUtils.sha256(bytes.inputStream()))
    }

    @Test
    fun verify_acceptsCorrectHash_rejectsWrongHash() {
        val bytes = "verify me".toByteArray(Charsets.UTF_8)
        val correct = HashUtils.sha256(bytes)
        assertTrue(HashUtils.verify("SHA-256", bytes, correct))
        assertTrue(HashUtils.verify("SHA-256", bytes, correct.uppercase()))
        assertFalse(HashUtils.verify("SHA-256", bytes, "00".repeat(32)))
        assertFalse(HashUtils.verify("SHA-256", bytes, "not-a-hash"))
    }
}
