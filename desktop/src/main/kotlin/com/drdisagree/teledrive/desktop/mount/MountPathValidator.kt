package com.drdisagree.teledrive.desktop.mount

/**
 * Validates and normalizes virtual mount paths before dispatching to [com.drdisagree.teledrive.core.mount.FilesystemOperations].
 * Follows `ADR-007`: rejects traversal (`..`), NUL/control bytes, backslashes, and Windows reserved device names.
 */
object MountPathValidator {

    private val WINDOWS_RESERVED = setOf(
        "CON", "PRN", "AUX", "NUL",
        "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
        "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9"
    )
    private val FORBIDDEN_CHARS = charArrayOf('<', '>', ':', '"', '|', '?', '*')

    /** Returns normalized absolute path starting with `/` (e.g. `/docs/report.pdf`), or `null` if invalid. */
    fun normalize(raw: String): String? {
        if (raw.isEmpty() || !raw.startsWith('/')) return null
        if (raw.indexOf('\u0000') >= 0 || raw.indexOf('\\') >= 0) return null
        if (raw == "/") return "/"

        val trimmed = raw.trimEnd('/')
        if (trimmed.isEmpty()) return "/"
        val segments = trimmed.substring(1).split('/')
        for (segment in segments) {
            if (!isValidSegment(segment)) return null
        }
        return "/" + segments.joinToString("/")
    }

    private fun isValidSegment(segment: String): Boolean {
        if (segment.isEmpty() || segment == "." || segment == "..") return false
        if (segment.endsWith('.') || segment.endsWith(' ')) return false
        if (segment.any { it.code < 0x20 || it in FORBIDDEN_CHARS }) return false
        val baseName = segment.substringBefore('.').uppercase()
        if (baseName in WINDOWS_RESERVED) return false
        return true
    }
}
