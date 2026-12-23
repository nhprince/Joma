package com.drdisagree.teledrive.core.account

/**
 * Multi-account profile isolation model (`FUT-03`, `ADR-010`).
 *
 * Guarantees that each profile uses disjoint `tdlib/`, `db/`, `keys/`, and `cache/` paths derived
 * from a strictly validated account ID so switching accounts cannot mix credentials, keys, or data.
 */
data class AccountProfile(
    val id: String,
    val displayName: String,
    val createdAtMs: Long,
    val isActive: Boolean = false
) {
    init {
        require(AccountStorageLayout.isValidAccountId(id)) {
            "Invalid account profile id: $id"
        }
    }
}

interface AccountProfileRegistry {
    suspend fun listProfiles(): List<AccountProfile>
    suspend fun activeProfile(): AccountProfile?
    suspend fun createProfile(displayName: String): AccountProfile
    suspend fun switchProfile(profileId: String): Result<AccountProfile>
    suspend fun deleteProfile(profileId: String): Result<Unit>
}

data class AccountStoragePaths(
    val rootDir: String,
    val tdlibDir: String,
    val databaseFile: String,
    val keysDir: String,
    val cacheDir: String
)

object AccountStorageLayout {
    private val ACCOUNT_ID_REGEX = Regex("^[a-z0-9][a-z0-9_-]{2,47}$")

    fun isValidAccountId(id: String): Boolean = ACCOUNT_ID_REGEX.matches(id)

    fun resolve(baseFilesDir: String, baseCacheDir: String, accountId: String): AccountStoragePaths {
        require(isValidAccountId(accountId)) { "Invalid accountId: $accountId" }
        val filesBase = baseFilesDir.trimEnd('/', '\\')
        val cacheBase = baseCacheDir.trimEnd('/', '\\')
        val root = "$filesBase/accounts/$accountId"
        return AccountStoragePaths(
            rootDir = root,
            tdlibDir = "$root/tdlib",
            databaseFile = "$root/db/joma.db",
            keysDir = "$root/keys",
            cacheDir = "$cacheBase/accounts/$accountId"
        )
    }

    /** Returns true if two account path layouts share any storage root, DB, key, or cache path. */
    fun hasOverlap(a: AccountStoragePaths, b: AccountStoragePaths): Boolean =
        a.rootDir == b.rootDir ||
            a.tdlibDir == b.tdlibDir ||
            a.databaseFile == b.databaseFile ||
            a.keysDir == b.keysDir ||
            a.cacheDir == b.cacheDir
}
