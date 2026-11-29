package com.example.habittracker

import com.example.habittracker.data.PasswordCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordCryptoTest {

    @Test
    fun `encrypt then decrypt round trips`() {
        val plain = """{"habits":[{"name":"Reading"}],"entries":{}}""".toByteArray()
        val blob = PasswordCrypto.encrypt(plain, "hunter2")
        assertFalse(blob.contentEquals(plain))
        assertEquals(String(plain), String(PasswordCrypto.decrypt(blob, "hunter2")))
    }

    @Test
    fun `wrong password fails to decrypt`() {
        val blob = PasswordCrypto.encrypt("secret".toByteArray(), "right")
        var threw = false
        try {
            PasswordCrypto.decrypt(blob, "wrong")
        } catch (_: Exception) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun `two encryptions of the same data differ (random salt and iv)`() {
        val a = PasswordCrypto.encrypt("data".toByteArray(), "pw")
        val b = PasswordCrypto.encrypt("data".toByteArray(), "pw")
        assertFalse(a.contentEquals(b))
        assertEquals("data", String(PasswordCrypto.decrypt(a, "pw")))
        assertEquals("data", String(PasswordCrypto.decrypt(b, "pw")))
    }

    @Test
    fun `tampered ciphertext fails`() {
        val blob = PasswordCrypto.encrypt("data".toByteArray(), "pw")
        blob[blob.size - 1] = (blob[blob.size - 1] + 1).toByte()
        var threw = false
        try {
            PasswordCrypto.decrypt(blob, "pw")
        } catch (_: Exception) {
            threw = true
        }
        assertTrue(threw)
    }
}
