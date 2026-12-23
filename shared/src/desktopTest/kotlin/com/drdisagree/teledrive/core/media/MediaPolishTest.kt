package com.drdisagree.teledrive.core.media

import java.nio.ByteBuffer
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaPolishTest {

    @Test
    fun `audio queue handles next previous repeat and shuffle`() {
        val ids = listOf("a", "b", "c", "d")
        var state = AudioQueueController.setQueue(ids, startIndex = 0)
        assertEquals("a", state.currentId)
        assertFalse(state.hasPrevious)
        assertTrue(state.hasNext)

        state = AudioQueueController.next(state)
        assertEquals("b", state.currentId)

        state = AudioQueueController.toggleShuffle(state, Random(42))
        assertTrue(state.shuffle)
        assertEquals("b", state.currentId) // keeps current track playing
        assertEquals(ids.toSet(), state.order.map { state.originalIds[it] }.toSet())

        state = AudioQueueController.toggleShuffle(state, Random(42))
        assertFalse(state.shuffle)
        assertEquals("b", state.currentId)
        assertEquals(1, state.position)

        // Repeat ALL wraps around
        state = AudioQueueController.cycleRepeatMode(state)
        assertEquals(RepeatMode.ALL, state.repeatMode)
        state = state.copy(position = ids.lastIndex)
        assertEquals("a", AudioQueueController.next(state).currentId)
        state = state.copy(position = 0)
        assertEquals("d", AudioQueueController.previous(state).currentId)

        // Repeat ONE stays on current track
        state = AudioQueueController.cycleRepeatMode(state)
        assertEquals(RepeatMode.ONE, state.repeatMode)
        assertEquals("a", AudioQueueController.next(state).currentId)
        assertEquals("a", AudioQueueController.previous(state).currentId)

        // Remove current item
        val removed = AudioQueueController.removeAt(state, 0)
        assertEquals(listOf("b", "c", "d"), removed.originalIds)

        // Empty queue
        val empty = AudioQueueController.setQueue(emptyList())
        assertTrue(empty.isEmpty)
        assertNull(empty.currentId)
    }

    @Test
    fun `heic validator accepts valid ftyp brands and rejects bogus headers`() {
        val heicHeader = ftyp("heic", listOf("mif1", "heic"))
        assertTrue(HeicValidator.isValidHeader(heicHeader))

        val compatOnly = ftyp("isom", listOf("heix"))
        assertTrue(HeicValidator.isValidHeader(compatOnly))

        val avifHeader = ftyp("avif", emptyList())
        assertTrue(HeicValidator.isValidHeader(avifHeader))

        val mp4Header = ftyp("mp42", listOf("isom", "mp41"))
        assertFalse(HeicValidator.isValidHeader(mp4Header))

        assertFalse(HeicValidator.isValidHeader(byteArrayOf(1, 2, 3)))
        assertFalse(HeicValidator.isValidHeader(ByteArray(32) { 0x41 }))
    }

    private fun ftyp(major: String, compatible: List<String>): ByteArray {
        val size = 16 + compatible.size * 4
        val buf = ByteBuffer.allocate(size)
        buf.putInt(size)
        buf.put("ftyp".toByteArray(Charsets.US_ASCII))
        buf.put(major.toByteArray(Charsets.US_ASCII))
        buf.putInt(0)
        compatible.forEach { buf.put(it.toByteArray(Charsets.US_ASCII)) }
        return buf.array()
    }
}
