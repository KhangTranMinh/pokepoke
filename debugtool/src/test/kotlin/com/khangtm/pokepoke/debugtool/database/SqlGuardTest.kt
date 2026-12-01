package com.khangtm.pokepoke.debugtool.database

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SqlGuardTest {

    @Test
    fun `accepts select and pragma in any case`() {
        listOf("SELECT * FROM t", "select 1", "  SeLeCt\n1", "PRAGMA table_info(t)", "pragma user_version", "select(1)").forEach {
            assertTrue(it, SqlGuard.isAllowed(it))
        }
    }

    @Test
    fun `rejects every other statement`() {
        listOf(
            "DELETE FROM t", "UPDATE t SET a = 1", "INSERT INTO t VALUES (1)", "DROP TABLE t", "ALTER TABLE t ADD c",
            "CREATE TABLE x(a)", "WITH x AS (SELECT 1) DELETE FROM t", "selection", "", "   ", "-- select\nDELETE FROM t",
        ).forEach { assertFalse(it, SqlGuard.isAllowed(it)) }
    }
}
