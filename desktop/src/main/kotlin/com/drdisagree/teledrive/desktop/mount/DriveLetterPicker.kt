package com.drdisagree.teledrive.desktop.mount

import java.io.File

/**
 * Selects and validates available Windows drive letters (`FS-06`).
 */
class DriveLetterPicker(
    private val usedLettersProvider: () -> Set<Char> = ::systemUsedDriveLetters
) {

    fun availableLetters(): List<String> {
        val used = usedLettersProvider().map { it.uppercaseChar() }.toSet()
        return ('D'..'Z').filter { it !in used }.map { "$it:" }
    }

    fun preferredDefault(preferred: String = DEFAULT_DRIVE): String? {
        val available = availableLetters()
        val normalized = normalizeDriveLetter(preferred)
        return when {
            normalized != null && normalized in available -> normalized
            else -> available.firstOrNull()
        }
    }

    fun isValidMountPoint(mountPoint: String): Boolean {
        val normalized = normalizeDriveLetter(mountPoint) ?: return false
        return normalized in availableLetters()
    }

    companion object {
        const val DEFAULT_DRIVE = "M:"

        fun normalizeDriveLetter(raw: String): String? {
            val trimmed = raw.trim().removeSuffix("\\").removeSuffix("/")
            if (trimmed.length == 2 && trimmed[0].isLetter() && trimmed[1] == ':') {
                return "${trimmed[0].uppercaseChar()}:"
            }
            if (trimmed.length == 1 && trimmed[0].isLetter()) {
                return "${trimmed[0].uppercaseChar()}:"
            }
            return null
        }

        fun systemUsedDriveLetters(): Set<Char> =
            File.listRoots().orEmpty()
                .mapNotNull { root -> root.path.firstOrNull()?.takeIf(Char::isLetter)?.uppercaseChar() }
                .toSet()
    }
}
