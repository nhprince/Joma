package com.drdisagree.teledrive.core.mount

import kotlinx.coroutines.flow.StateFlow

/**
 * Pure domain contract for managing a local virtual-drive mount (e.g. WinFsp on Windows, FUSE on
 * Linux). Contains zero native/driver dependencies.
 */
interface MountService {
    val state: StateFlow<MountState>

    /** Returns true if the platform mount backend (e.g. WinFsp) is available on this machine. */
    suspend fun isBackendAvailable(): Boolean

    suspend fun mount(config: MountConfig): MountResult

    suspend fun unmount()
}

data class MountConfig(
    /** Preferred mount point such as `"M:"` on Windows or `"/mnt/joma"` on Linux. */
    val mountPoint: String,
    val readOnly: Boolean = true,
    val volumeLabel: String = "Joma"
)

sealed interface MountState {
    data object Unmounted : MountState
    data class Mounting(val mountPoint: String) : MountState
    data class Mounted(val mountPoint: String, val readOnly: Boolean) : MountState
    data class Failed(val reason: String) : MountState
}

sealed interface MountResult {
    data class Success(val mountPoint: String) : MountResult
    data object BackendUnavailable : MountResult
    data class Error(val message: String) : MountResult
}
