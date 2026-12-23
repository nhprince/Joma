package com.drdisagree.teledrive.desktop.mount

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.mount.MountConfig
import com.drdisagree.teledrive.core.mount.MountResult
import com.drdisagree.teledrive.core.mount.MountService
import com.drdisagree.teledrive.core.mount.MountState
import java.io.Closeable
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Linux FUSE mount service reusing [MountBridgeServer] (`FUT-04`).
 *
 * Uses the same authenticated loopback bridge (`127.0.0.1:0`, CSPRNG bearer token) as Windows so
 * FUSE adapters share identical security and path-validation invariants.
 */
class LinuxFuseMountService(
    private val bridgeServer: MountBridgeServer,
    private val detector: LinuxFuseDetector = LinuxFuseDetector(),
    private val onStartAdapter: (MountConfig, MountBridgeServer.BridgeSession) -> Boolean = { _, _ -> true },
    private val onStopAdapter: () -> Unit = {}
) : MountService, Closeable {

    private val mutex = Mutex()
    private val _state = MutableStateFlow<MountState>(MountState.Unmounted)
    override val state: StateFlow<MountState> = _state.asStateFlow()

    @Volatile
    var activeSession: MountBridgeServer.BridgeSession? = null
        private set

    override suspend fun isBackendAvailable(): Boolean = detector.isAvailable()

    override suspend fun mount(config: MountConfig): MountResult = mutex.withLock {
        if (!detector.isAvailable()) {
            _state.value = MountState.Failed("FUSE (fusermount3/fusermount) is not installed")
            return@withLock MountResult.BackendUnavailable
        }

        val mountPath = config.mountPoint.trim()
        if (!isValidMountPath(mountPath)) {
            val message = "Invalid Linux mount point: $mountPath"
            _state.value = MountState.Failed(message)
            return@withLock MountResult.Error(message)
        }

        _state.value = MountState.Mounting(mountPath)
        val session = try {
            bridgeServer.start()
        } catch (t: Throwable) {
            val message = "Failed to start mount bridge: ${t.message ?: t::class.simpleName}"
            SafeLog.w(TAG, message)
            _state.value = MountState.Failed(message)
            return@withLock MountResult.Error(message)
        }

        val started = runCatching { onStartAdapter(config.copy(mountPoint = mountPath), session) }
            .getOrDefault(false)
        if (!started) {
            bridgeServer.stop()
            val message = "FUSE adapter failed to mount $mountPath"
            _state.value = MountState.Failed(message)
            return@withLock MountResult.Error(message)
        }

        activeSession = session
        _state.value = MountState.Mounted(mountPoint = mountPath, readOnly = config.readOnly)
        SafeLog.d(TAG, "Mounted FUSE drive at $mountPath (readOnly=${config.readOnly})")
        MountResult.Success(mountPath)
    }

    override suspend fun unmount() = mutex.withLock {
        runCatching { onStopAdapter() }
        bridgeServer.stop()
        activeSession = null
        _state.value = MountState.Unmounted
        SafeLog.d(TAG, "FUSE mount stopped")
    }

    override fun close() {
        runCatching { onStopAdapter() }
        bridgeServer.stop()
        activeSession = null
        _state.value = MountState.Unmounted
    }

    companion object {
        private const val TAG = "LinuxFuseMountService"

        fun isValidMountPath(path: String): Boolean {
            if (path.isBlank() || '\u0000' in path) return false
            if (!path.startsWith("/")) return false
            val segments = path.split('/').filter(String::isNotEmpty)
            if (segments.isEmpty() || segments.any { it == "." || it == ".." }) return false
            return File(path).isDirectory
        }
    }
}
