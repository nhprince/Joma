package com.drdisagree.teledrive.desktop.mount

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.mount.FilesystemOperations
import com.drdisagree.teledrive.core.mount.VirtualEntry
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.Closeable
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlinx.coroutines.runBlocking

/**
 * Authenticated loopback-only bridge (`127.0.0.1:0`) exposing [FilesystemOperations] to an external
 * mount adapter (e.g. WinFsp on Windows, FUSE on Linux).
 *
 * Security invariants (`ADR-007`):
 * - Binds strictly to `127.0.0.1:0` and rejects non-loopback peers.
 * - Uses a fresh 256-bit CSPRNG bearer token per start, compared in constant time.
 * - Never logs the token and never passes it via process `argv`.
 * - Normalizes and validates every virtual path via [MountPathValidator].
 */
class MountBridgeServer(
    private val operations: FilesystemOperations
) : Closeable {

    private val random = SecureRandom()
    private var server: HttpServer? = null
    private var executor: ExecutorService? = null

    @Volatile
    var sessionToken: String? = null
        private set

    val port: Int
        get() = server?.address?.port ?: -1

    val baseUrl: String
        get() = "http://$LOOPBACK:$port"

    @Synchronized
    fun start(): BridgeSession {
        stop()
        val tokenBytes = ByteArray(TOKEN_BYTES).also(random::nextBytes)
        val token = tokenBytes.joinToString("") { "%02x".format(it) }
        tokenBytes.fill(0)

        val pool = Executors.newCachedThreadPool { task ->
            Thread(task, "joma-mount-bridge").apply { isDaemon = true }
        }
        val http = HttpServer.create(InetSocketAddress(LOOPBACK, 0), 0).apply {
            createContext(PREFIX) { exchange -> handle(exchange) }
            executor = pool
            start()
        }
        this.executor = pool
        this.server = http
        this.sessionToken = token
        SafeLog.d(TAG, "Mount bridge started on loopback port ${http.address.port}")
        return BridgeSession(baseUrl = "http://$LOOPBACK:${http.address.port}", token = token)
    }

    @Synchronized
    fun stop() {
        server?.stop(0)
        server = null
        executor?.shutdownNow()
        executor = null
        sessionToken = null
    }

    override fun close() = stop()

    private fun handle(exchange: HttpExchange) {
        try {
            val remote = exchange.remoteAddress?.address
            if (!isLoopbackPeer(remote)) {
                sendEmpty(exchange, 403)
                return
            }
            val expected = sessionToken
            if (expected == null || !isAuthorized(exchange, expected)) {
                sendEmpty(exchange, 401)
                return
            }
            val path = exchange.requestURI.path
            val query = parseQuery(exchange.requestURI.rawQuery)
            when {
                exchange.requestMethod == "GET" && path == "$PREFIX/health" ->
                    sendJson(exchange, 200, """{"ok":true}""")

                exchange.requestMethod == "GET" && path == "$PREFIX/stat" -> {
                    val target = validatedPath(query["path"]) ?: return sendEmpty(exchange, 400)
                    val entry = runBlocking { operations.stat(target) }
                        ?: return sendEmpty(exchange, 404)
                    sendJson(exchange, 200, entry.toJson())
                }

                exchange.requestMethod == "GET" && path == "$PREFIX/list" -> {
                    val target = validatedPath(query["path"]) ?: return sendEmpty(exchange, 400)
                    val entries = runBlocking { operations.listDirectory(target) }
                    sendJson(exchange, 200, entries.joinToString(prefix = "[", postfix = "]") { it.toJson() })
                }

                exchange.requestMethod == "GET" && path == "$PREFIX/read" -> {
                    val target = validatedPath(query["path"]) ?: return sendEmpty(exchange, 400)
                    val offset = query["offset"]?.toLongOrNull()?.takeIf { it >= 0L }
                        ?: return sendEmpty(exchange, 400)
                    val length = query["length"]?.toIntOrNull()?.takeIf { it in 1..MAX_READ_BYTES }
                        ?: return sendEmpty(exchange, 400)
                    val bytes = runBlocking { operations.readRange(target, offset, length) }
                    exchange.responseHeaders.add("Content-Type", "application/octet-stream")
                    exchange.sendResponseHeaders(200, bytes.size.toLong())
                    exchange.responseBody.use { it.write(bytes) }
                }

                exchange.requestMethod == "POST" && path == "$PREFIX/mkdir" -> {
                    val target = validatedPath(query["path"]) ?: return sendEmpty(exchange, 400)
                    val ok = runBlocking { operations.createDirectory(target) }
                    sendJson(exchange, if (ok) 200 else 409, """{"ok":$ok}""")
                }

                exchange.requestMethod == "POST" && path == "$PREFIX/trash" -> {
                    val target = validatedPath(query["path"]) ?: return sendEmpty(exchange, 400)
                    val ok = runBlocking { operations.moveToTrash(target) }
                    sendJson(exchange, if (ok) 200 else 404, """{"ok":$ok}""")
                }

                exchange.requestMethod == "POST" && path == "$PREFIX/rename" -> {
                    val from = validatedPath(query["from"]) ?: return sendEmpty(exchange, 400)
                    val to = validatedPath(query["to"]) ?: return sendEmpty(exchange, 400)
                    val ok = runBlocking { operations.rename(from, to) }
                    sendJson(exchange, if (ok) 200 else 409, """{"ok":$ok}""")
                }

                else -> sendEmpty(exchange, 404)
            }
        } catch (t: Throwable) {
            SafeLog.w(TAG, "Mount bridge request failed: ${t::class.simpleName}")
            runCatching { sendEmpty(exchange, 500) }
        } finally {
            exchange.close()
        }
    }

    private fun validatedPath(raw: String?): String? = raw?.let(MountPathValidator::normalize)

    private fun isAuthorized(exchange: HttpExchange, expectedToken: String): Boolean {
        val header = exchange.requestHeaders.getFirst("Authorization") ?: return false
        if (!header.startsWith(BEARER_PREFIX, ignoreCase = true)) return false
        val presented = header.substring(BEARER_PREFIX.length)
        return MessageDigest.isEqual(
            presented.toByteArray(StandardCharsets.UTF_8),
            expectedToken.toByteArray(StandardCharsets.UTF_8)
        )
    }

    private fun parseQuery(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrEmpty()) return emptyMap()
        return rawQuery.split('&').mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) return@mapNotNull null
            val key = URLDecoder.decode(part.substring(0, idx), StandardCharsets.UTF_8)
            val value = URLDecoder.decode(part.substring(idx + 1), StandardCharsets.UTF_8)
            key to value
        }.toMap()
    }

    private fun sendJson(exchange: HttpExchange, status: Int, payload: String) {
        val bytes = payload.toByteArray(StandardCharsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
        exchange.sendResponseHeaders(status, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    private fun sendEmpty(exchange: HttpExchange, status: Int) {
        exchange.sendResponseHeaders(status, -1)
    }

    private fun VirtualEntry.toJson(): String = buildString {
        append('{')
        append("\"path\":\"").append(escapeJson(path)).append("\",")
        append("\"name\":\"").append(escapeJson(name)).append("\",")
        append("\"isDirectory\":").append(isDirectory).append(',')
        append("\"sizeBytes\":").append(sizeBytes).append(',')
        append("\"modifiedAtMs\":").append(modifiedAtMs).append(',')
        append("\"createdAtMs\":").append(createdAtMs).append(',')
        append("\"isEncrypted\":").append(isEncrypted).append(',')
        append("\"isPendingUpload\":").append(isPendingUpload)
        append('}')
    }

    private fun escapeJson(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
    }

    data class BridgeSession(val baseUrl: String, val token: String)

    companion object {
        private const val TAG = "MountBridgeServer"
        private const val LOOPBACK = "127.0.0.1"
        private const val PREFIX = "/v1"
        private const val BEARER_PREFIX = "Bearer "
        private const val TOKEN_BYTES = 32
        const val MAX_READ_BYTES = 8 * 1024 * 1024

        fun isLoopbackPeer(address: InetAddress?): Boolean = address?.isLoopbackAddress == true
    }
}
