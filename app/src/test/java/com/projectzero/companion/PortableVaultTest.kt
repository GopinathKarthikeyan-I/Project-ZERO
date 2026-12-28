package com.projectzero.companion

import org.junit.Assert.*
import org.junit.Test

class PortableVaultTest {
    private val pass = "test-only-strong-password".toCharArray()
    @Test fun tamilRoundTrip() {
        val data = "தமிழ் · ZERO fictional records".toByteArray()
        val sealed = PortableVault.seal(data, pass)
        assertTrue(PortableVault.encrypted(sealed))
        assertArrayEquals(data, PortableVault.open(sealed, pass))
    }
    @Test fun freshSaltAndIV() {
        val data = "same".toByteArray()
        assertFalse(PortableVault.seal(data, pass).contentEquals(PortableVault.seal(data, pass)))
    }
    @Test(expected = javax.crypto.AEADBadTagException::class) fun wrongPasswordRejected() {
        PortableVault.open(PortableVault.seal("example".toByteArray(), pass), "wrong-password".toCharArray())
    }
    @Test(expected = javax.crypto.AEADBadTagException::class) fun tamperingRejected() {
        val sealed=PortableVault.seal("example".toByteArray(), pass)
        sealed[sealed.lastIndex]=(sealed.last().toInt() xor 1).toByte()
        PortableVault.open(sealed, pass)
    }
}
