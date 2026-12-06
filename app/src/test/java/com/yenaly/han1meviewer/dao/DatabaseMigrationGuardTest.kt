// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.dao

import com.yenaly.han1meviewer.logic.dao.DatabaseMigrationException
import com.yenaly.han1meviewer.logic.dao.DatabaseMigrationGuard
import com.yenaly.han1meviewer.logic.dao.DatabaseOpenResult
import com.yenaly.han1meviewer.logic.dao.IncompleteMigrationPathException
import com.yenaly.han1meviewer.logic.dao.MigrationFailureKind
import com.yenaly.han1meviewer.logic.dao.MigrationHop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * 数据库迁移护栏的行为测试：路径完整性、失败归类、打开失败不清库。
 */
class DatabaseMigrationGuardTest {

    /** 与 android.database.sqlite.SQLiteException 同名的假异常，用于验证按类型名归类。 */
    private class SQLiteException(message: String) : RuntimeException(message)

    @Test
    fun `requiredHops lists every adjacent step and ignores same or lower version`() {
        assertEquals(
            listOf(
                MigrationHop(1, 2),
                MigrationHop(2, 3),
                MigrationHop(3, 4),
                MigrationHop(4, 5),
            ),
            DatabaseMigrationGuard.requiredHops(1, 5),
        )
        assertEquals(emptyList<MigrationHop>(), DatabaseMigrationGuard.requiredHops(5, 5))
        assertEquals(emptyList<MigrationHop>(), DatabaseMigrationGuard.requiredHops(5, 4))
    }

    @Test
    fun `missingHops reports an interior gap and is empty for a complete chain`() {
        val gapped = listOf(MigrationHop(1, 2), MigrationHop(2, 3), MigrationHop(4, 5))
        assertEquals(
            listOf(MigrationHop(3, 4)),
            DatabaseMigrationGuard.missingHops(1, 5, gapped),
        )

        val complete = listOf(
            MigrationHop(1, 2), MigrationHop(2, 3), MigrationHop(3, 4), MigrationHop(4, 5),
        )
        assertEquals(emptyList<MigrationHop>(), DatabaseMigrationGuard.missingHops(1, 5, complete))
    }

    @Test
    fun `requireCompletePath fails loudly with the missing hop instead of wiping the database`() {
        val gapped = listOf(MigrationHop(1, 2), MigrationHop(2, 3), MigrationHop(4, 5))
        try {
            DatabaseMigrationGuard.requireCompletePath("check_in_records", 1, 5, gapped)
            fail("迁移路径不完整时必须抛 IncompleteMigrationPathException")
        } catch (e: IncompleteMigrationPathException) {
            assertEquals(listOf(MigrationHop(3, 4)), e.missingHops)
            assertEquals("check_in_records", e.databaseName)
            assertTrue(e.message.orEmpty().contains("3→4"))
        }
    }

    @Test
    fun `classify recognises Room and SQLite failure texts`() {
        assertEquals(
            MigrationFailureKind.MISSING_MIGRATION,
            DatabaseMigrationGuard.classify(
                IllegalStateException(
                    "A migration from 3 to 4 was required but not found. " +
                        "Please provide the necessary Migration path via RoomDatabase.Builder.addMigrations.",
                ),
            ),
        )
        assertEquals(
            MigrationFailureKind.SCHEMA_MISMATCH,
            DatabaseMigrationGuard.classify(
                IllegalStateException(
                    "Room cannot verify the data integrity. Looks like you have changed schema " +
                        "but forgot to update the version number.",
                ),
            ),
        )
        assertEquals(
            MigrationFailureKind.SCHEMA_MISMATCH,
            DatabaseMigrationGuard.classify(
                IllegalStateException("Migration did not properly handle: check_in_records"),
            ),
        )
        assertEquals(
            MigrationFailureKind.SQLITE_ERROR,
            DatabaseMigrationGuard.classify(SQLiteException("attempt to write a readonly database")),
        )
        assertEquals(
            MigrationFailureKind.UNKNOWN,
            DatabaseMigrationGuard.classify(RuntimeException("something else")),
        )
    }

    @Test
    fun `classify walks the cause chain of a wrapped failure`() {
        val wrapped = RuntimeException(
            "open failed",
            IllegalStateException("A migration from 2 to 3 was required but not found."),
        )
        assertEquals(MigrationFailureKind.MISSING_MIGRATION, DatabaseMigrationGuard.classify(wrapped))
    }

    @Test
    fun `openOrReport returns the database on success`() {
        val result = DatabaseMigrationGuard.openOrReport("history.db", 4, 5, { 1_000L }) { "opened" }
        assertTrue(result is DatabaseOpenResult.Opened<*>)
        assertEquals("opened", (result as DatabaseOpenResult.Opened<*>).database)
    }

    @Test
    fun `openOrReport keeps the old database file and reports a diagnosable failure`() {
        val oldDatabase = File.createTempFile("p5d4_history", ".db")
        oldDatabase.writeText("legacy rows")
        try {
            val result = DatabaseMigrationGuard.openOrReport("history.db", 4, 5, { 1_234L }) {
                throw IllegalStateException(
                    "Room cannot verify the data integrity. Looks like you have changed schema " +
                        "but forgot to update the version number.",
                )
            }

            assertTrue(result is DatabaseOpenResult.Failed)
            val failure = (result as DatabaseOpenResult.Failed).failure
            assertEquals("history.db", failure.databaseName)
            assertEquals(4, failure.fromVersion)
            assertEquals(5, failure.toVersion)
            assertEquals(MigrationFailureKind.SCHEMA_MISMATCH, failure.kind)
            assertEquals(1_234L, failure.occurredAtMillis)
            assertTrue(failure.toDiagnosticLine().contains("reason=schema_mismatch"))

            assertTrue("打开失败后旧库文件必须保留", oldDatabase.exists())
            assertEquals("legacy rows", oldDatabase.readText())
        } finally {
            oldDatabase.delete()
        }
    }

    @Test
    fun `openOrThrow returns the database and never swallows the failure`() {
        val opened = DatabaseMigrationGuard.openOrThrow("history.db", 4, 5, { 7L }) { "opened" }
        assertEquals("opened", opened)

        val reported = mutableListOf<String>()
        try {
            DatabaseMigrationGuard.openOrThrow(
                "download.db", 1, 5, { 9L },
                onFailure = { failure -> reported += failure.toDiagnosticLine() },
            ) {
                throw IllegalStateException("A migration from 4 to 5 was required but not found.")
            }
            fail("打开失败时必须抛 DatabaseMigrationException")
        } catch (e: DatabaseMigrationException) {
            assertEquals(MigrationFailureKind.MISSING_MIGRATION, e.failure.kind)
            assertEquals(listOf("download.db"), reported.map { it.substringAfter("db=").substringBefore(" from=") })
        }
    }

    @Test
    fun `openOrReport reports missing migration separately from schema mismatch`() {
        val missing = DatabaseMigrationGuard.openOrReport("download.db", 1, 5, { 0L }) {
            throw IllegalStateException("A migration from 2 to 3 was required but not found.")
        }
        assertEquals(
            MigrationFailureKind.MISSING_MIGRATION,
            (missing as DatabaseOpenResult.Failed).failure.kind,
        )
        assertFalse(missing.failure.detail.isEmpty())
    }
}
