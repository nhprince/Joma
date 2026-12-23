package com.drdisagree.teledrive.desktop.mount

import com.drdisagree.teledrive.core.mount.FilesystemOperations
import com.drdisagree.teledrive.core.mount.VirtualEntry
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MountBridgeServerTest {

    private val payload = "hello joma mount".toByteArray(StandardCharsets.UTF_8)
    private val sampleFile = VirtualEntry(
        path = "/docs/hello.txt",
        name = "hello.txt",
        isDirectory = false,
        sizeBytes = payload.size.toLong(),
        modifiedAtMs = 1000L,
        createdAtMs = 900L,
        isEncrypted = true
    )

    private val fakeOps = object : FilesystemOperations {
        override suspend fun stat(virtualPath: String): VirtualEntry? =
            sampleFile.takeIf { it.path == virtualPath }

        override suspend fun listDirectory(virtualPath: String): List<VirtualEntry> =
            if (virtualPath == "/docs") listOf(sampleFile) else emptyList()

        override suspend fun readRange(virtualPath: String, offset: Long, length: Int): ByteArray {
            if (virtualPath != sampleFile.path) return ByteArray(0)
            val start = offset.toInt().coerceIn(0, payload.size)
            val end = (start + length).coerceAtMost(payload.size)
            return payload.copyOfRange(start, end)
        }

        override suspend fun moveToTrash(virtualPath: String): Boolean = virtualPath == sampleFile.path
        override suspend fun rename(sourcePath: String, targetPath: String): Boolean = true
        override suspend fun createDirectory(virtualPath: String): Boolean = true
    }

    private val bridge = MountBridgeServer(fakeOps)

    @After
    fun tearDown() {
        bridge.stop()
    }

    @Test
    fun `rejects missing and wrong bearer tokens`() {
        val session = bridge.start()
        assertEquals(64, session.token.length)

        assertEquals(401, request("${session.baseUrl}/v1/health", token = null).first)
        assertEquals(401, request("${session.baseUrl}/v1/health", token = "wrong-token").first)
        assertEquals(200, request("${session.baseUrl}/v1/health", token = session.token).first)
    }

    @Test
    fun `restart rotates session token`() {
        val first = bridge.start().token
        val second = bridge.start().token
        assertNotEquals(first, second)
    }

    @Test
    fun `serves stat, list, and ranged read with valid token`() {
        val session = bridge.start()
        val encodedPath = URLEncoder.encode("/docs/hello.txt", StandardCharsets.UTF_8)

        val (statCode, statBody) = request("${session.baseUrl}/v1/stat?path=$encodedPath", session.token)
        assertEquals(200, statCode)
        assertTrue(String(statBody, StandardCharsets.UTF_8).contains("hello.txt"))

        val encodedDir = URLEncoder.encode("/docs", StandardCharsets.UTF_8)
        val (listCode, listBody) = request("${session.baseUrl}/v1/list?path=$encodedDir", session.token)
        assertEquals(200, listCode)
        assertTrue(String(listBody, StandardCharsets.UTF_8).contains("hello.txt"))

        val (readCode, readBody) = request(
            "${session.baseUrl}/v1/read?path=$encodedPath&offset=6&length=4",
            session.token
        )
        assertEquals(200, readCode)
        assertArrayEquals("joma".toByteArray(StandardCharsets.UTF_8), readBody)
    }

    @Test
    fun `rejects traversal, nul bytes, and reserved windows device names`() {
        val session = bridge.start()
        val badPaths = listOf(
            "/docs/../secret.txt",
            "/CON",
            "/docs/nul.txt",
            "/COM1/file",
            "/docs/bad\u0000name.txt",
            "/docs\\file.txt",
            "relative/path.txt"
        )
        for (bad in badPaths) {
            val encoded = URLEncoder.encode(bad, StandardCharsets.UTF_8)
            val (code, _) = request("${session.baseUrl}/v1/stat?path=$encoded", session.token)
            assertEquals("Expected 400 for path: $bad", 400, code)
        }
    }

    @Test
    fun `path validator normalizes clean paths and rejects hazards`() {
        assertEquals("/", MountPathValidator.normalize("/"))
        assertEquals("/docs/report.pdf", MountPathValidator.normalize("/docs/report.pdf"))
        assertNull(MountPathValidator.normalize("/docs/../etc/passwd"))
        assertNull(MountPathValidator.normalize("/docs/LPT9.log"))
        assertNull(MountPathValidator.normalize("/docs/trailing."))
        assertNull(MountPathValidator.normalize("/docs/trailing "))
        assertNull(MountPathValidator.normalize("/docs/bad:name"))
    }

    @Test
    fun `loopback peer guard rejects non-loopback addresses`() {
        assertTrue(MountBridgeServer.isLoopbackPeer(InetAddress.getByName("127.0.0.1")))
        assertTrue(MountBridgeServer.isLoopbackPeer(InetAddress.getByName("::1")))
        assertFalse(MountBridgeServer.isLoopbackPeer(InetAddress.getByName("192.168.1.10")))
        assertFalse(MountBridgeServer.isLoopbackPeer(null))
    }

    private fun request(url: String, token: String?): Pair<Int, ByteArray> {
        val conn = URI(url).toURL().openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        if (token != null) {
            conn.setRequestProperty("Authorization", "Bearer $token")
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.use { it.readBytes() } ?: ByteArray(0)
        return code to body
    }
}
