package com.drdisagree.teledrive.desktop.tray

import com.drdisagree.teledrive.core.media.LocalStreamServer
import com.drdisagree.teledrive.core.mount.MountService
import com.drdisagree.teledrive.core.mount.MountState
import com.drdisagree.teledrive.desktop.media.MediaStreamServer
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class DesktopBackgroundPolicy(
    settingsRepository: SettingsRepository,
    transferRepository: TransferRepository,
    private val streamServer: LocalStreamServer,
    private val mediaStreamServer: MediaStreamServer,
    mountService: MountService? = null
) {

    val keepRunning: Flow<Boolean> = combine(
        settingsRepository.preferences.map { it.onboardingComplete && it.autoBackupEnabled },
        transferRepository.observeActiveCount().map { it > 0 },
        streaming(),
        mountService?.state?.map { it is MountState.Mounted } ?: flowOf(false)
    ) { backup, transfers, streams, mounted -> backup || transfers || streams || mounted }
        .distinctUntilChanged()

    private fun streaming(): Flow<Boolean> = flow {
        while (true) {
            emit(streamActive())
            delay(STREAM_CHECK_SECONDS.seconds)
        }
    }.distinctUntilChanged()

    private fun streamActive(): Boolean {
        val now = System.currentTimeMillis()
        val localActive = streamServer.isServing &&
            (streamServer.isBusy || (now - streamServer.lastActivityAt) < STREAM_IDLE_MS)
        val mediaActive = mediaStreamServer.isServing &&
            (now - mediaStreamServer.lastActivityAt) < STREAM_IDLE_MS
        return localActive || mediaActive
    }

    private companion object {
        const val STREAM_CHECK_SECONDS = 5
        const val STREAM_IDLE_MS = 5 * 60_000L
    }
}
