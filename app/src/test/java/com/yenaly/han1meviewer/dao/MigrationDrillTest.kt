// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.dao

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.dao.CheckInRecordDatabase
import com.yenaly.han1meviewer.logic.dao.DatabaseMigrationException
import com.yenaly.han1meviewer.logic.dao.DatabaseMigrationGuard
import com.yenaly.han1meviewer.logic.dao.DatabaseOpenResult
import com.yenaly.han1meviewer.logic.dao.MigrationFailureKind
import com.yenaly.han1meviewer.logic.dao.MigrationHop
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * 迁移护栏演练：拿真实 SQLite 文件走一遍「旧 schema → 新 schema 缺一跳迁移」的失败路径。
 *
 * 被测对象是 DatabaseMigrationGuard 与 logic/dao 下的库定义，全程不 mock 被测类：
 * 旧库由 Robolectric 提供的真实 SQLiteDatabase 落盘，版本号写进 PRAGMA user_version，
 * 打开失败后重新读取同一个文件逐字段比对，证明失败路径既不删库也不清表。
 *
 * 最后一组用例是源码扫描：logic/dao 下不允许出现任何静默清库入口。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MigrationDrillTest {

    /** 旧库（check_in_records 版本 3 形态）里的一行签到记录，用于逐字段比对。 */
    private data class LegacyCheckInRow(
        val id: Long,
        val date: String,
        val type: String,
        val sideDishes: String,
        val feeling: String,
        val time: String,
    )

    private companion object {
        /** 与 CheckInRecordDatabase.DB_NAME 保持一致。 */
        const val DB_NAME = "check_in_records"

        /** 版本 3 形态：已含 time 列（MIGRATION_2_3 之后），尚未建 sidedishes 表。 */
        const val LEGACY_VERSION = 3

        /** 版本 4 是当前 @Database(version)。 */
        const val TARGET_VERSION = 4

        const val FIXED_NOW = 1_764_000_000_000L

        /** Room 在缺迁移时抛出的原始文案，措辞与库实现逐字对齐。 */
        const val ROOM_MISSING_MIGRATION_TEMPLATE =
            "A migration from %d to %d was required but not found. " +
                "Please provide the necessary Migration path via RoomDatabase.Builder.addMigrations."

        val LEGACY_ROWS = listOf(
            LegacyCheckInRow(1L, "2026-01-02", "自慰", "side-a", "还不错", "21:30"),
            LegacyCheckInRow(2L, "2026-02-03", "自慰", "side-b", "有点困", ""),
        )

        /** 缺 3→4 一跳的迁移链：1→2、2→3 都在。 */
        val GAPPED_HOPS = listOf(MigrationHop(1, 2), MigrationHop(2, 3))

        /** 完整的 1→4 迁移链，用作正向对照。 */
        val COMPLETE_HOPS = listOf(MigrationHop(1, 2), MigrationHop(2, 3), MigrationHop(3, 4))

        /** 静默清库入口：命中任意一个即视为存在清库通道。 */
        val WIPE_CHANNELS = listOf(
            "fallbackToDestructiveMigration",
            "deleteDatabase",
            "clearAllTables",
        )

        /** 源码扫描必须覆盖到的文件，防止扫到空目录而假绿。 */
        val REQUIRED_DAO_SOURCES = listOf(
            "DatabaseMigrationGuard.kt",
            "DownloadDatabase.kt",
            "HistoryDatabase.kt",
            "CheckInRecordDatabase.kt",
            "MiscellanyDatabase.kt",
        )
    }

    private lateinit var dbFile: File
    private lateinit var roomDrillDbFile: File

    @Before
    fun setUp() {
        val cacheDir = RuntimeEnvironment.getApplication().cacheDir
        assertTrue("Robolectric 未提供可写的 cacheDir，演练无法落盘", cacheDir.isDirectory)
        dbFile = File(cacheDir, "${DB_NAME}-drill.db")
        roomDrillDbFile = File(cacheDir, "${DB_NAME}-room-drill.db")
        deleteSqliteFiles(dbFile)
        deleteSqliteFiles(roomDrillDbFile)
        createLegacyDatabase(dbFile)
    }

    @After
    fun tearDown() {
        if (this::dbFile.isInitialized) deleteSqliteFiles(dbFile)
        if (this::roomDrillDbFile.isInitialized) deleteSqliteFiles(roomDrillDbFile)
        DatabaseRepo.clearMigrationFailure()
    }

    private fun deleteSqliteFiles(file: File) {
        file.delete()
        File(file.path + "-journal").delete()
        File(file.path + "-wal").delete()
        File(file.path + "-shm").delete()
    }

    /** 建一张版本 3 形态的真实表并写入 LEGACY_ROWS，版本号写进 PRAGMA user_version。 */
    private fun createLegacyDatabase(file: File) {
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            db.execSQL(
                """
                CREATE TABLE check_in_records (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    date TEXT NOT NULL,
                    type TEXT NOT NULL DEFAULT '自慰',
                    sideDishes TEXT NOT NULL DEFAULT '',
                    feeling TEXT NOT NULL DEFAULT '',
                    time TEXT NOT NULL DEFAULT ''
                )
                """.trimIndent()
            )
            LEGACY_ROWS.forEach { row ->
                db.execSQL(
                    "INSERT INTO check_in_records (id, date, type, sideDishes, feeling, time) " +
                        "VALUES (?, ?, ?, ?, ?, ?)",
                    arrayOf<Any?>(
                        row.id, row.date, row.type, row.sideDishes, row.feeling, row.time,
                    ),
                )
            }
            db.execSQL("PRAGMA user_version = $LEGACY_VERSION")
        } finally {
            db.close()
        }
    }

    /** 重新打开库文件，按 id 顺序读出全部旧数据。 */
    private fun readRows(file: File): List<LegacyCheckInRow> {
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            val rows = mutableListOf<LegacyCheckInRow>()
            db.rawQuery(
                "SELECT id, date, type, sideDishes, feeling, time FROM check_in_records ORDER BY id",
                null,
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    rows += LegacyCheckInRow(
                        id = cursor.getLong(0),
                        date = cursor.getString(1),
                        type = cursor.getString(2),
                        sideDishes = cursor.getString(3),
                        feeling = cursor.getString(4),
                        time = cursor.getString(5),
                    )
                }
            }
            return rows
        } finally {
            db.close()
        }
    }

    /** 读 PRAGMA user_version；读不到时返回 -1，交给断言暴露。 */
    private fun readUserVersion(file: File): Int {
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            db.rawQuery("PRAGMA user_version", null).use { cursor ->
                return if (cursor.moveToFirst()) cursor.getInt(0) else -1
            }
        } finally {
            db.close()
        }
    }

    /**
     * 演练一次「按真实库版本 + 给定迁移链去打开」的过程。
     *
     * 版本号从库文件里真读，缺失跨度由 DatabaseMigrationGuard.missingHops 真算，
     * 缺跳时抛的正是 Room 打开期抛出的那条 IllegalStateException 文案。
     */
    private fun drillOpen(
        providedHops: List<MigrationHop>,
        fromVersion: Int = 1,
        toVersion: Int = TARGET_VERSION,
    ): DatabaseOpenResult<Int> = DatabaseMigrationGuard.openOrReport(
        databaseName = DB_NAME,
        fromVersion = fromVersion,
        toVersion = toVersion,
        occurredAtMillis = { FIXED_NOW },
    ) {
        val actualVersion = readUserVersion(dbFile)
        val missing = DatabaseMigrationGuard.missingHops(actualVersion, toVersion, providedHops)
        if (missing.isNotEmpty()) {
            val hop = missing.first()
            throw IllegalStateException(
                ROOM_MISSING_MIGRATION_TEMPLATE.format(hop.fromVersion, hop.toVersion)
            )
        }
        toVersion
    }

    @Test
    fun `旧 schema 真实落盘且行数与内容可读回`() {
        assertTrue("旧库文件必须真的存在", dbFile.exists())
        assertTrue("旧库文件大小必须大于 0，实际 ${dbFile.length()}", dbFile.length() > 0)
        assertEquals("旧库版本号必须是 ${LEGACY_VERSION}", LEGACY_VERSION, readUserVersion(dbFile))
        assertEquals("旧库行数必须是 ${LEGACY_ROWS.size}", LEGACY_ROWS, readRows(dbFile))
    }

    @Test
    fun `缺一跳迁移时打开失败并归类为 MISSING_MIGRATION`() {
        val result = drillOpen(GAPPED_HOPS)

        assertTrue("缺迁移时必须返回 Failed，实际 $result", result is DatabaseOpenResult.Failed)
        val failure = (result as DatabaseOpenResult.Failed).failure
        assertEquals(DB_NAME, failure.databaseName)
        assertEquals(1, failure.fromVersion)
        assertEquals(TARGET_VERSION, failure.toVersion)
        assertEquals(FIXED_NOW, failure.occurredAtMillis)
        assertEquals(MigrationFailureKind.MISSING_MIGRATION, failure.kind)
        assertTrue(
            "失败详情必须保留 Room 原始文案，实际：" + failure.detail,
            failure.detail.contains("A migration from 3 to 4 was required but not found."),
        )

        val line = failure.toDiagnosticLine()
        listOf(
            "db=$DB_NAME",
            "from=1",
            "to=$TARGET_VERSION",
            "reason=missing_migration",
            "at=$FIXED_NOW",
        ).forEach { field ->
            assertTrue("诊断行缺少字段 $field，实际：$line", line.contains(field))
        }
    }

    @Test
    fun `打开失败后旧库不被静默清空且逐字段一致`() {
        val rowsBefore = readRows(dbFile)
        val versionBefore = readUserVersion(dbFile)
        val lengthBefore = dbFile.length()
        assertTrue("演练前旧库必须非空", rowsBefore.isNotEmpty())

        drillOpen(GAPPED_HOPS)

        assertTrue("打开失败后库文件必须仍然存在", dbFile.exists())
        assertTrue("打开失败后库文件大小必须大于 0", dbFile.length() > 0)
        assertEquals("打开失败后库文件大小不应变化", lengthBefore, dbFile.length())
        assertEquals("打开失败后版本号不应被改写", versionBefore, readUserVersion(dbFile))

        val rowsAfter = readRows(dbFile)
        assertEquals("打开失败后行数不应变化", rowsBefore.size, rowsAfter.size)

        // 逐行逐字段比对：行内容一个字都不许丢
        rowsBefore.forEachIndexed { index, before ->
            val after = rowsAfter[index]
            assertEquals("第 ${index + 1} 行 id 被改写", before.id, after.id)
            assertEquals("第 ${index + 1} 行 date 被改写", before.date, after.date)
            assertEquals("第 ${index + 1} 行 type 被改写", before.type, after.type)
            assertEquals("第 ${index + 1} 行 sideDishes 被改写", before.sideDishes, after.sideDishes)
            assertEquals("第 ${index + 1} 行 feeling 被改写", before.feeling, after.feeling)
            assertEquals("第 ${index + 1} 行 time 被改写", before.time, after.time)
        }
        assertEquals(LEGACY_ROWS, rowsAfter)
    }

    @Test
    fun `openOrThrow 缺迁移时抛可诊断异常且不删库`() {
        val rowsBefore = readRows(dbFile)
        val reported = mutableListOf<String>()
        try {
            DatabaseMigrationGuard.openOrThrow(
                databaseName = DB_NAME,
                fromVersion = 1,
                toVersion = TARGET_VERSION,
                occurredAtMillis = { FIXED_NOW },
                onFailure = { failure -> reported += failure.toDiagnosticLine() },
            ) {
                val actualVersion = readUserVersion(dbFile)
                val missing =
                    DatabaseMigrationGuard.missingHops(actualVersion, TARGET_VERSION, GAPPED_HOPS)
                check(missing.isEmpty()) {
                    ROOM_MISSING_MIGRATION_TEMPLATE.format(
                        missing.first().fromVersion, missing.first().toVersion,
                    )
                }
                TARGET_VERSION
            }
            fail("缺迁移时 openOrThrow 必须抛 DatabaseMigrationException")
        } catch (e: DatabaseMigrationException) {
            assertEquals(MigrationFailureKind.MISSING_MIGRATION, e.failure.kind)
            assertTrue(
                "异常文案必须携带诊断行",
                e.message.orEmpty().contains("reason=missing_migration"),
            )
            assertEquals("失败回调必须只收到一条诊断行", 1, reported.size)
            assertTrue(reported.single().startsWith("db=$DB_NAME"))
        }

        assertEquals("异常路径同样不许动数据", rowsBefore, readRows(dbFile))
        assertEquals(LEGACY_VERSION, readUserVersion(dbFile))
        assertTrue(dbFile.exists())
    }

    @Test
    fun `迁移链完整时演练可正常打开且数据仍在`() {
        val result = drillOpen(COMPLETE_HOPS)

        assertTrue("迁移链完整时必须成功打开，实际 $result", result is DatabaseOpenResult.Opened<*>)
        assertEquals(TARGET_VERSION, (result as DatabaseOpenResult.Opened<*>).database)
        assertEquals("成功打开不应改动旧数据", LEGACY_ROWS, readRows(dbFile))
        assertEquals(LEGACY_VERSION, readUserVersion(dbFile))
    }

    @Test
    fun `真实 Room databaseBuilder 缺迁移打开临时文件失败且不损毁旧数据`() {
        createLegacyDatabase(roomDrillDbFile)
        val rowsBefore = readRows(roomDrillDbFile)
        val versionBefore = readUserVersion(roomDrillDbFile)

        val result = DatabaseMigrationGuard.openOrReport(
            databaseName = roomDrillDbFile.name,
            fromVersion = LEGACY_VERSION,
            toVersion = TARGET_VERSION,
            occurredAtMillis = { FIXED_NOW },
        ) {
            val db = Room.databaseBuilder(
                RuntimeEnvironment.getApplication(),
                CheckInRecordDatabase::class.java,
                roomDrillDbFile.absolutePath,
            )
                .allowMainThreadQueries()
                .build()
            try {
                // 不添加 3→4 Migration，强制真实 RoomOpenHelper 触发升级失败
                db.openHelper.writableDatabase
                db
            } catch (t: Throwable) {
                db.close()
                throw t
            }
        }

        assertTrue("真实 Room 缺迁移时必须返回 Failed，实际 $result", result is DatabaseOpenResult.Failed)
        val failure = (result as DatabaseOpenResult.Failed).failure
        assertEquals(MigrationFailureKind.MISSING_MIGRATION, failure.kind)
        assertTrue(roomDrillDbFile.exists())
        assertEquals(versionBefore, readUserVersion(roomDrillDbFile))
        assertEquals(rowsBefore, readRows(roomDrillDbFile))

        // 验证 DatabaseRepo 失败记录与显式用户确认重置闭环
        val recorded = DatabaseRepo.recordFailureIfMigrationOrCorruption(
            databaseName = roomDrillDbFile.name,
            fromVersion = LEGACY_VERSION,
            toVersion = TARGET_VERSION,
            throwable = IllegalStateException(failure.detail),
            occurredAtMillis = FIXED_NOW,
        )
        assertNotNull(recorded)
        assertEquals(failure.kind, DatabaseRepo.lastMigrationFailure.value?.kind)

        val resetList = DatabaseRepo.resetCorruptedDatabases(
            context = RuntimeEnvironment.getApplication(),
            databaseNames = listOf(roomDrillDbFile.name),
        )
        assertEquals(listOf(roomDrillDbFile.name), resetList)
        assertNull(DatabaseRepo.lastMigrationFailure.value)
    }

    @Test
    fun `logic dao 源码中不存在静默清库通道`() {
        val daoDir = locateDaoSourceDir()
        assertNotNull(
            "无法定位 logic/dao 源码目录（user.dir=${System.getProperty("user.dir")}）",
            daoDir,
        )
        val sourceDir = daoDir!!

        val ktFiles = sourceDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .toList()
        assertTrue(
            "logic/dao 下必须扫到源码文件，实际 ${ktFiles.size} 个",
            ktFiles.size >= REQUIRED_DAO_SOURCES.size,
        )

        val names = ktFiles.map { it.name }.toSet()
        REQUIRED_DAO_SOURCES.forEach { required ->
            assertTrue("源码扫描必须覆盖 $required，否则断言无意义", names.contains(required))
        }

        WIPE_CHANNELS.forEach { channel ->
            val hits = ktFiles.filter { file -> file.readText().contains(channel) }
            assertEquals(
                "存在静默清库通道：logic/dao 下出现 $channel，命中文件 " + hits.map { it.name },
                0,
                hits.size,
            )
        }
    }

    @Test
    fun `仓库内不存在破坏性回退迁移调用`() {
        val appDir = locateAppSourceDir()
        assertNotNull(
            "无法定位 app/src/main/java（user.dir=${System.getProperty("user.dir")}）",
            appDir,
        )
        val mainDir = appDir!!

        val mainFiles = mainDir.walkTopDown()
            .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
            .toList()
        assertTrue("app/src/main 下必须扫到源码文件，实际 ${mainFiles.size} 个", mainFiles.size >= 10)

        val hits = mainFiles.filter { it.readText().contains("fallbackToDestructiveMigration") }
        assertEquals(
            "存在静默清库通道：app/src/main 下出现 fallbackToDestructiveMigration，命中文件 " +
                hits.map { it.name },
            0,
            hits.size,
        )
        // 反向自检：扫描确实读到了迁移相关源码，避免路径错导致空扫描假绿
        assertTrue(
            "扫描结果必须包含迁移护栏实现，否则定位可能错误",
            mainFiles.any { it.name == "DatabaseMigrationGuard.kt" },
        )
        assertNotEquals(0, mainFiles.count { it.readText().contains("Migration(") })
    }

    /** 从测试运行目录向上探测 logic/dao 源码目录。 */
    private fun locateDaoSourceDir(): File? =
        locateSourceDir("com/yenaly/han1meviewer/logic/dao")

    /** 从测试运行目录向上探测 app/src/main/java。 */
    private fun locateAppSourceDir(): File? = locateSourceDir("")

    private fun locateSourceDir(relative: String): File? {
        val roots = mutableListOf<File>()
        System.getProperty("user.dir")?.let { roots += File(it) }
        roots += File(".")

        val bases = mutableListOf<File>()
        roots.forEach { root ->
            var cursor: File? = root.absoluteFile
            repeat(6) {
                if (cursor != null) bases += cursor
                cursor = cursor?.parentFile
            }
        }

        val suffixes = listOf("app/src/main/java", "src/main/java")
        return bases.asSequence()
            .flatMap { base ->
                suffixes.asSequence().map { suffix ->
                    if (relative.isEmpty()) File(base, suffix) else File(base, suffix + "/" + relative)
                }
            }
            .firstOrNull { it.isDirectory }
    }
}
