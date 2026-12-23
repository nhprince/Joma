package com.drdisagree.teledrive.desktop.mount

import java.io.File

/**
 * Checks whether WinFsp is installed on Windows without loading native DLLs (`FS-04`, `ADR-005`).
 */
class WinFspDetector(
    private val isWindows: Boolean = System.getProperty("os.name").orEmpty().lowercase().contains("win"),
    private val candidateDllPaths: List<File> = defaultCandidatePaths()
) {

    fun isAvailable(): Boolean = isWindows && candidateDllPaths.any { it.isFile }

    fun detectedDllPath(): File? =
        if (!isWindows) null else candidateDllPaths.firstOrNull { it.isFile }

    companion object {
        const val ATTRIBUTION_NOTICE =
            "Windows virtual drive support uses WinFsp (Windows File System Proxy), " +
                "licensed under GPLv3 with a FLOSS exception. WinFsp is installed separately " +
                "from https://winfsp.dev."

        fun defaultCandidatePaths(): List<File> {
            val pfX86 = System.getenv("ProgramFiles(x86)")
            val pf = System.getenv("ProgramFiles")
            return buildList {
                if (!pfX86.isNullOrBlank()) {
                    add(File(pfX86, "WinFsp/bin/winfsp-x64.dll"))
                    add(File(pfX86, "WinFsp/bin/winfsp-a64.dll"))
                }
                if (!pf.isNullOrBlank()) {
                    add(File(pf, "WinFsp/bin/winfsp-x64.dll"))
                    add(File(pf, "WinFsp/bin/winfsp-a64.dll"))
                }
            }
        }
    }
}
