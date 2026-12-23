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

class LinuxFuseMountServiceTest {

    private val noopOps = object : FilesystemOperations {
        override suspend fun stat(virtualPath: String): VirtualEntry? = null
        override suspend fun listDirectory(virtualPath: String): List<VirtualEntry> = emptyList()
        override suspend fun readRange(virtualPath: String, offset: Long, length: Int): ByteArray = ByteArray(0)
        override suspend fun moveToTrash(virtualPath: String): Boolean = false
        override suspend fun rename(sourcePath: String, targetPath: String): Boolean = false
        override suspend fun createDirectory(virtualPath: String): Boolean = false
    }

    @Test
    fun `returns BackendUnavailable when fusermount is missing`() {
        runBlocking {
            val bridge = MountBridgeServer(noopOps)
            val detector = LinuxFuseDetector(isLinux = true, candidateBinaries = listOf(File("/nonexistent/fusermount3")))
            val service = LinuxFuseMountService(bridge, detector)
            try {
                assertFalse(service.isBackendAvailable())
                val result = service.mount(MountConfig(mountPoint = "/tmp/joma", readOnly = true))
                assertTrue(result is MountResult.BackendUnavailable)
                assertNull(service.activeSession)
            } finally {
                service.close()
            }
        }
    }

    @Test
    fun `mounts and unmounts cleanly over loopback bridge`() {
        runBlocking {
            val fakeBin = Files.createTempFile("fusermount3-fake", "").toFile().apply { setExecutable(true) }
            val mountDir = Files.createTempDirectory("joma-fuse-mount").toFile()
            val bridge = MountBridgeServer(noopOps)
            var started = false
            var stopped = false
            val service = LinuxFuseMountService(
                bridgeServer = bridge,
                detector = LinuxFuseDetector(isLinux = true, candidateBinaries = listOf(fakeBin)),
                onStartAdapter = { _, session ->
                    started = session.token.length == 64
                    started
                },
                onStopAdapter = { stopped = true }
            )
            try {
                val target = mountDir.absolutePath
                if (target.startsWith("/")) {
                    val result = service.mount(MountConfig(mountPoint = target, readOnly = true))
                    assertEquals(MountResult.Success(target), result)
                    assertTrue(started)
                    assertNotNull(service.activeSession)
                    assertEquals(MountState.Mounted(target, readOnly = true), service.state.value)
                    service.unmount()
                    assertTrue(stopped)
                    assertNull(service.activeSession)
                    assertEquals(MountState.Unmounted, service.state.value)
                } else {
                    // On Windows hosts, absolute temp paths don't start with '/' so validation rejects them.
                    assertFalse(LinuxFuseMountService.isValidMountPath(target))
                }
            } finally {
                service.close()
                fakeBin.delete()
                mountDir.deleteRecursively()
            }
        }
    }

    @Test
    fun `rejects traversal and relative mount paths`() {
        assertFalse(LinuxFuseMountService.isValidMountPath("relative/mount"))
        assertFalse(LinuxFuseMountService.isValidMountPath("/mnt/../etc"))
        assertFalse(LinuxFuseMountService.isValidMountPath("/"))
        assertFalse(LinuxFuseMountService.isValidMountPath("/mnt/bad\u0000path"))
    }
}
