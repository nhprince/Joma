package com.drdisagree.teledrive.desktop.mount

import com.drdisagree.teledrive.core.mount.FilesystemOperations
import com.drdisagree.teledrive.core.mount.MountConfig
import com.drdisagree.teledrive.core.mount.MountResult
import com.drdisagree.teledrive.core.mount.MountState
import com.drdisagree.teledrive.core.mount.VirtualEntry
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopMountServiceTest {

    private val noopOps = object : FilesystemOperations {
        override suspend fun stat(virtualPath: String): VirtualEntry? = null
        override suspend fun listDirectory(virtualPath: String): List<VirtualEntry> = emptyList()
        override suspend fun readRange(virtualPath: String, offset: Long, length: Int): ByteArray = ByteArray(0)
        override suspend fun moveToTrash(virtualPath: String): Boolean = false
        override suspend fun rename(sourcePath: String, targetPath: String): Boolean = false
        override suspend fun createDirectory(virtualPath: String): Boolean = false
    }

    @Test
    fun `drive letter picker skips used letters and prefers M`() {
        val picker = DriveLetterPicker { setOf('C', 'D', 'M') }
        assertFalse("M:" in picker.availableLetters())
        assertTrue("N:" in picker.availableLetters())
        assertEquals("D:", DriveLetterPicker.normalizeDriveLetter("d:\\"))
        assertEquals("Z:", DriveLetterPicker.normalizeDriveLetter("z"))
        assertNull(DriveLetterPicker.normalizeDriveLetter("12:"))
        assertEquals("E:", picker.preferredDefault("M:"))
        assertFalse(picker.isValidMountPoint("M:"))
        assertTrue(picker.isValidMountPoint("N:"))
    }

    @Test
    fun `returns BackendUnavailable when WinFsp is missing`() = runBlocking {
        val bridge = MountBridgeServer(noopOps)
        val detector = WinFspDetector(isWindows = true, candidateDllPaths = listOf(File("nonexistent-winfsp.dll")))
        val service = DesktopMountService(bridge, detector, DriveLetterPicker { setOf('C') })
        try {
            assertFalse(service.isBackendAvailable())
            val result = service.mount(MountConfig(mountPoint = "M:", readOnly = true))
            assertTrue(result is MountResult.BackendUnavailable)
            assertTrue(service.state.value is MountState.Failed)
            assertNull(service.activeSession)
        } finally {
            service.close()
        }
    }

    @Test
    fun `mounts and unmounts cleanly when backend is available`() = runBlocking {
        val fakeDll = Files.createTempFile("winfsp-fake", ".dll").toFile()
        val bridge = MountBridgeServer(noopOps)
        var adapterStarted = false
        var adapterStopped = false
        val detector = WinFspDetector(isWindows = true, candidateDllPaths = listOf(fakeDll))
        val service = DesktopMountService(
            bridgeServer = bridge,
            detector = detector,
            driveLetterPicker = DriveLetterPicker { setOf('C') },
            onStartAdapter = { _, session ->
                adapterStarted = session.token.length == 64
                adapterStarted
            },
            onStopAdapter = { adapterStopped = true }
        )
        try {
            assertTrue(service.isBackendAvailable())
            val result = service.mount(MountConfig(mountPoint = "m:\\", readOnly = true))
            assertEquals(MountResult.Success("M:"), result)
            assertTrue(adapterStarted)
            assertNotNull(service.activeSession)
            assertEquals(MountState.Mounted("M:", readOnly = true), service.state.value)

            service.unmount()
            assertTrue(adapterStopped)
            assertNull(service.activeSession)
            assertNull(bridge.sessionToken)
            assertEquals(MountState.Unmounted, service.state.value)
        } finally {
            service.close()
            fakeDll.delete()
        }
    }

    @Test
    fun `rejects occupied drive letter without starting bridge`() = runBlocking {
        val fakeDll = Files.createTempFile("winfsp-fake", ".dll").toFile()
        val bridge = MountBridgeServer(noopOps)
        val service = DesktopMountService(
            bridgeServer = bridge,
            detector = WinFspDetector(isWindows = true, candidateDllPaths = listOf(fakeDll)),
            driveLetterPicker = DriveLetterPicker { setOf('C', 'M') }
        )
        try {
            val result = service.mount(MountConfig(mountPoint = "M:", readOnly = true))
            assertTrue(result is MountResult.Error)
            assertNull(bridge.sessionToken)
            assertNull(service.activeSession)
        } finally {
            service.close()
            fakeDll.delete()
        }
    }

    @Test
    fun `attribution notice documents WinFsp license and source`() {
        assertTrue(WinFspDetector.ATTRIBUTION_NOTICE.contains("WinFsp"))
        assertTrue(WinFspDetector.ATTRIBUTION_NOTICE.contains("winfsp.dev"))
        assertTrue(WinFspDetector.ATTRIBUTION_NOTICE.contains("GPLv3"))
    }
}
