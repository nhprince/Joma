package com.drdisagree.teledrive.core.share

/**
 * Pure domain contract for optional self-hosted share-link relays (`FUT-01`, `ADR-009`).
 *
 * Security invariant: decryption keys MUST remain strictly in the URL `#fragment` so they are
 * never transmitted to or stored on the relay server. No Telegram session credentials ever leave
 * the client device.
 */
interface ShareProvider {
    suspend fun createShare(fileId: String, options: ShareOptions): Result<ShareLink>
    suspend fun revokeShare(shareId: String): Result<Unit>
    suspend fun listActiveShares(fileId: String): List<ShareLink>
}

data class ShareOptions(
    val relayBaseUrl: String,
    val expiresAtMs: Long? = null,
    val maxDownloads: Int? = null,
    val label: String? = null
)

data class ShareLink(
    val shareId: String,
    val fileId: String,
    /** Public URL containing only the relay endpoint and share ID (never the decryption key). */
    val relayUrl: String,
    /** Full share URL with decryption key placed strictly in the URL `#fragment`. */
    val fullUrlWithFragment: String,
    val createdAtMs: Long,
    val expiresAtMs: Long? = null,
    val revoked: Boolean = false
) {
    fun isExpired(nowMs: Long): Boolean = expiresAtMs != null && nowMs >= expiresAtMs
    fun isUsable(nowMs: Long): Boolean = !revoked && !isExpired(nowMs)
}

object ShareLinkBuilder {
    private val SHARE_ID_REGEX = Regex("^[A-Za-z0-9_-]{8,128}$")
    private val KEY_REGEX = Regex("^[A-Za-z0-9_-]{16,256}$")

    /**
     * Builds a share URL keeping [fragmentKey] strictly after `#` so HTTP requests to the relay
     * never include the decryption key.
     */
    fun buildFragmentUrl(relayBaseUrl: String, shareId: String, fragmentKey: String): String {
        val base = relayBaseUrl.trim().trimEnd('/')
        require(base.startsWith("https://") || base.startsWith("http://127.0.0.1")) {
            "Relay URL must use https:// (or http://127.0.0.1 for local testing)"
        }
        require(SHARE_ID_REGEX.matches(shareId)) { "Invalid shareId format" }
        require(KEY_REGEX.matches(fragmentKey)) { "Invalid fragment key format" }
        return "$base/s/$shareId#$fragmentKey"
    }

    /** Strips the `#fragment` before any server/relay request or logging. */
    fun stripFragment(url: String): String {
        val hashIndex = url.indexOf('#')
        return if (hashIndex >= 0) url.substring(0, hashIndex) else url
    }

    /** Extracts the client-side key from the URL `#fragment`, or null if missing/invalid. */
    fun extractFragmentKey(url: String): String? {
        val hashIndex = url.indexOf('#')
        if (hashIndex < 0 || hashIndex == url.lastIndex) return null
        val fragment = url.substring(hashIndex + 1)
        return fragment.takeIf { KEY_REGEX.matches(it) }
    }
}
