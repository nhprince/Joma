package com.drdisagree.teledrive.desktop.mount

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.mount.MountConfig
import com.drdisagree.teledrive.core.mount.MountResult
import com.drdisagree.teledrive.core.mount.MountService
import com.drdisagree.teledrive.core.mount.MountState
import java.io.Closeable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Coordinates the authenticated [MountBridgeServer] with the platform WinFsp backend (`FS-04`).
 *
 * When WinFsp is not installed, [mount] returns [MountResult.BackendUnavailable] cleanly without
 * throwing or mutating local files. On [unmount] or [close], the loopback bridge is torn down so
 * no dangling listener or bearer token survives app exit.
 */
class DesktopMountService(
    private val bridgeServer: MountBridgeServer,
    private val detector: WinFspDetector = WinFspDetector(),
    private val driveLetterPicker: DriveLetterPicker = DriveLetterPicker(),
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
            _state.value = MountState.Failed("WinFsp is not installed")
            return@withLock MountResult.BackendUnavailable
        }

        val target = DriveLetterPicker.normalizeDriveLetter(config.mountPoint)
            ?: config.mountPoint.trim()
        if (!driveLetterPicker.isValidMountPoint(target)) {
            val message = "Drive letter $target is invalid or already in use"
            _state.value = MountState.Failed(message)
            return@withLock MountResult.Error(message)
        }

        _state.value = MountState.Mounting(target)
        val session = try {
            bridgeServer.start()
        } catch (t: Throwable) {
            val message = "Failed to start mount bridge: ${t.message ?: t::class.simpleName}"
            SafeLog.w(TAG, message)
            _state.value = MountState.Failed(message)
            return@withLock MountResult.Error(message)
        }

        val started = runCatching { onStartAdapter(config.copy(mountPoint = target), session) }
            .getOrDefault(false)
        if (!started) {
            bridgeServer.stop()
            val message = "Mount adapter failed to attach $target"
            _state.value = MountState.Failed(message)
            return@withLock MountResult.Error(message)
        }

        activeSession = session
        _state.value = MountState.Mounted(mountPoint = target, readOnly = config.readOnly)
        SafeLog.d(TAG, "Mounted $target (readOnly=${config.readOnly})")
        MountResult.Success(target)
    }

    override suspend fun unmount() = mutex.withLock {
        runCatching { onStopAdapter() }
        bridgeServer.stop()
        activeSession = null
        _state.value = MountState.Unmounted
        SafeLog.d(TAG, "Mount stopped")
    }

    override fun close() {
        runCatching { onStopAdapter() }
        bridgeServer.stop()
        activeSession = null
        _state.value = MountState.Unmounted
    }

    companion object {
        private const val TAG = "DesktopMountService"
    }
}
