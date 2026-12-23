package com.drdisagree.teledrive.core.account

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountIsolationTest {

    @Test
    fun `distinct account profiles produce disjoint storage layouts`() {
        val a = AccountStorageLayout.resolve("/data/joma", "/cache/joma", "personal")
        val b = AccountStorageLayout.resolve("/data/joma", "/cache/joma", "work_01")
        assertFalse(AccountStorageLayout.hasOverlap(a, b))
        assertTrue(AccountStorageLayout.hasOverlap(a, a))
        assertTrue(a.databaseFile.endsWith("/accounts/personal/db/joma.db"))
        assertTrue(b.keysDir.endsWith("/accounts/work_01/keys"))
    }

    @Test
    fun `rejects traversal and invalid account ids`() {
        assertFalse(AccountStorageLayout.isValidAccountId("../escape"))
        assertFalse(AccountStorageLayout.isValidAccountId("a"))
        assertFalse(AccountStorageLayout.isValidAccountId("UpperCase"))
        assertFalse(AccountStorageLayout.isValidAccountId("with spaces"))
        assertTrue(AccountStorageLayout.isValidAccountId("main-account_2"))
    }
}
