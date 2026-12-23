package com.drdisagree.teledrive.core.share

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareProviderTest {

    @Test
    fun `builds fragment url without exposing key in relay path`() {
        val shareId = "share_abc12345"
        val key = "A1b2C3d4E5f6G7h8I9j0K1l2"
        val full = ShareLinkBuilder.buildFragmentUrl("https://relay.example.com/", shareId, key)
        assertEquals("https://relay.example.com/s/$shareId#$key", full)
        assertEquals("https://relay.example.com/s/$shareId", ShareLinkBuilder.stripFragment(full))
        assertEquals(key, ShareLinkBuilder.extractFragmentKey(full))
        assertNull(ShareLinkBuilder.extractFragmentKey("https://relay.example.com/s/$shareId"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects plaintext remote relay url`() {
        ShareLinkBuilder.buildFragmentUrl("http://relay.example.com", "share_abc12345", "A1b2C3d4E5f6G7h8I9j0")
    }

    @Test
    fun `tracks expiry and revocation state`() {
        val link = ShareLink(
            shareId = "share_abc12345",
            fileId = "file-1",
            relayUrl = "https://relay.example.com/s/share_abc12345",
            fullUrlWithFragment = "https://relay.example.com/s/share_abc12345#A1b2C3d4E5f6G7h8I9j0",
            createdAtMs = 1000L,
            expiresAtMs = 2000L,
            revoked = false
        )
        assertTrue(link.isUsable(1500L))
        assertFalse(link.isUsable(2000L))
        assertFalse(link.copy(revoked = true).isUsable(1500L))
    }
}
