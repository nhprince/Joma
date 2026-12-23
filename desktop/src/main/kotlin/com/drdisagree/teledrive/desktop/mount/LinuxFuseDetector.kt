package com.drdisagree.teledrive.desktop.mount

import java.io.File

/**
 * Checks whether FUSE userspace utilities (`fusermount3` or `fusermount`) are installed on Linux
 * (`FUT-04`).
 */
class LinuxFuseDetector(
    private val isLinux: Boolean = System.getProperty("os.name").orEmpty().lowercase().contains("linux"),
    private val candidateBinaries: List<File> = defaultCandidateBinaries()
) {

    fun isAvailable(): Boolean = isLinux && candidateBinaries.any { it.isFile && it.canExecute() }

    fun detectedBinary(): File? =
        if (!isLinux) null else candidateBinaries.firstOrNull { it.isFile && it.canExecute() }

    companion object {
        fun defaultCandidateBinaries(): List<File> = listOf(
            File("/usr/bin/fusermount3"),
            File("/bin/fusermount3"),
            File("/usr/bin/fusermount"),
            File("/bin/fusermount")
        )
    }
}
