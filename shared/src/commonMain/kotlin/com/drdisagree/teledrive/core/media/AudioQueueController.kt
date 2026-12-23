package com.drdisagree.teledrive.core.media

import kotlin.random.Random

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

data class AudioQueueState(
    val originalIds: List<String> = emptyList(),
    val order: List<Int> = emptyList(),
    val position: Int = -1,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF
) {
    val currentId: String?
        get() = order.getOrNull(position)?.let { originalIds.getOrNull(it) }

    val isEmpty: Boolean get() = originalIds.isEmpty()

    val hasNext: Boolean
        get() = when {
            isEmpty -> false
            repeatMode == RepeatMode.ONE || repeatMode == RepeatMode.ALL -> true
            else -> position + 1 < order.size
        }

    val hasPrevious: Boolean
        get() = when {
            isEmpty -> false
            repeatMode == RepeatMode.ONE || repeatMode == RepeatMode.ALL -> true
            else -> position > 0
        }
}

/**
 * Pure, immutable audio playback queue with shuffle and repeat-mode support (`CORE-06`).
 */
object AudioQueueController {

    fun setQueue(
        ids: List<String>,
        startIndex: Int = 0,
        shuffle: Boolean = false,
        repeatMode: RepeatMode = RepeatMode.OFF,
        random: Random = Random.Default
    ): AudioQueueState {
        if (ids.isEmpty()) return AudioQueueState(shuffle = shuffle, repeatMode = repeatMode)
        val clampedStart = startIndex.coerceIn(0, ids.lastIndex)
        val order = if (shuffle) {
            val rest = ids.indices.filter { it != clampedStart }.shuffled(random)
            listOf(clampedStart) + rest
        } else {
            ids.indices.toList()
        }
        val position = if (shuffle) 0 else clampedStart
        return AudioQueueState(
            originalIds = ids,
            order = order,
            position = position,
            shuffle = shuffle,
            repeatMode = repeatMode
        )
    }

    fun next(state: AudioQueueState): AudioQueueState {
        if (state.isEmpty) return state
        return when {
            state.repeatMode == RepeatMode.ONE -> state
            state.position + 1 < state.order.size -> state.copy(position = state.position + 1)
            state.repeatMode == RepeatMode.ALL -> state.copy(position = 0)
            else -> state
        }
    }

    fun previous(state: AudioQueueState): AudioQueueState {
        if (state.isEmpty) return state
        return when {
            state.repeatMode == RepeatMode.ONE -> state
            state.position > 0 -> state.copy(position = state.position - 1)
            state.repeatMode == RepeatMode.ALL -> state.copy(position = state.order.lastIndex)
            else -> state
        }
    }

    fun toggleShuffle(state: AudioQueueState, random: Random = Random.Default): AudioQueueState {
        if (state.isEmpty) return state.copy(shuffle = !state.shuffle)
        val currentOriginalIndex = state.order.getOrNull(state.position) ?: 0
        return if (!state.shuffle) {
            val rest = state.originalIds.indices.filter { it != currentOriginalIndex }.shuffled(random)
            state.copy(
                order = listOf(currentOriginalIndex) + rest,
                position = 0,
                shuffle = true
            )
        } else {
            state.copy(
                order = state.originalIds.indices.toList(),
                position = currentOriginalIndex,
                shuffle = false
            )
        }
    }

    fun cycleRepeatMode(state: AudioQueueState): AudioQueueState = state.copy(
        repeatMode = when (state.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
    )

    fun removeAt(state: AudioQueueState, originalIndex: Int): AudioQueueState {
        if (originalIndex !in state.originalIds.indices) return state
        val updatedIds = state.originalIds.toMutableList().apply { removeAt(originalIndex) }
        if (updatedIds.isEmpty()) return AudioQueueState(shuffle = state.shuffle, repeatMode = state.repeatMode)
        val updatedOrder = state.order
            .filter { it != originalIndex }
            .map { if (it > originalIndex) it - 1 else it }
        val newPos = state.position.coerceIn(0, updatedOrder.lastIndex)
        return state.copy(
            originalIds = updatedIds,
            order = updatedOrder,
            position = newPos
        )
    }
}
