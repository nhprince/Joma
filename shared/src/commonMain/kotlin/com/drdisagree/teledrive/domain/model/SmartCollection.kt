package com.drdisagree.teledrive.domain.model

/**
 * Built-in smart collection filter definitions (`CORE-05`).
 */
data class SmartCollection(
    val id: String,
    val label: String,
    val minSizeBytes: Long? = null,
    val maxAgeMs: Long? = null,
    val category: FileCategory? = null,
    val onlyEncrypted: Boolean = false,
    val onlyFavorites: Boolean = false,
    val onlyLocalOnly: Boolean = false
) {
    companion object {
        const val FIFTY_MIB = 50L * 1024L * 1024L
        const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L

        val LARGE_FILES = SmartCollection(
            id = "smart_large_files",
            label = "Large files (50 MB+)",
            minSizeBytes = FIFTY_MIB
        )

        val RECENT_WEEK = SmartCollection(
            id = "smart_recent_week",
            label = "Last 7 days",
            maxAgeMs = SEVEN_DAYS_MS
        )

        val UNBACKED_UP = SmartCollection(
            id = "smart_unbacked_up",
            label = "Not backed up",
            onlyLocalOnly = true
        )

        val ENCRYPTED = SmartCollection(
            id = "smart_encrypted",
            label = "Encrypted",
            onlyEncrypted = true
        )

        val FAVORITES = SmartCollection(
            id = "smart_favorites",
            label = "Favorites",
            onlyFavorites = true
        )

        val DOCUMENTS = SmartCollection(
            id = "smart_documents",
            label = "Documents",
            category = FileCategory.DOCUMENT
        )

        val defaults: List<SmartCollection> = listOf(
            FAVORITES,
            RECENT_WEEK,
            LARGE_FILES,
            UNBACKED_UP,
            ENCRYPTED,
            DOCUMENTS
        )
    }
}
