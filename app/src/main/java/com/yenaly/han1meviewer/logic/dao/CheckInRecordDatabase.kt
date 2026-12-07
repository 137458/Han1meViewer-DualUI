// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.logic.dao

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.entity.CheckInRecordEntity
import com.yenaly.han1meviewer.logic.entity.SideDishEntity

@Database(
    entities = [CheckInRecordEntity::class, SideDishEntity::class],
    version = 4,
    exportSchema = false
)
abstract class CheckInRecordDatabase : RoomDatabase() {
    abstract fun checkInDao(): CheckInRecordDao
    abstract fun sideDishDao(): SideDishDao

    companion object {
        private const val TAG = "CheckInRecordDatabase"
        internal const val DB_NAME = "check_in_records"

        /** 必须与 @Database(version) 一致；升版本时要同时补一跳 Migration，否则启动即显式失败。 */
        internal const val SCHEMA_VERSION = 4

        /** 本库从版本 1 开始发版，1→SCHEMA_VERSION 的每一跳都必须有迁移。 */
        internal const val OLDEST_SUPPORTED_VERSION = 1

        @Volatile
        private var INSTANCE: CheckInRecordDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE check_in_records_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        date TEXT NOT NULL,
                        type TEXT NOT NULL DEFAULT '自慰',
                        sideDishes TEXT NOT NULL DEFAULT '',
                        feeling TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
                val cursor = db.query("SELECT date, count FROM check_in_records")
                while (cursor.moveToNext()) {
                    val date = cursor.getString(0)
                    val count = cursor.getInt(1)
                    for (i in 0 until count.coerceAtMost(20)) {
                        db.execSQL(
                            "INSERT INTO check_in_records_new (date, type, sideDishes, feeling) VALUES (?, '自慰', '', '')",
                            arrayOf(date)
                        )
                    }
                }
                cursor.close()
                db.execSQL("DROP TABLE check_in_records")
                db.execSQL("ALTER TABLE check_in_records_new RENAME TO check_in_records")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE check_in_records ADD COLUMN time TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sidedishes (
                        videoCode TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        coverUrl TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)

        private val MIGRATION_HOPS = MIGRATIONS.map {
            MigrationHop(it.startVersion, it.endVersion)
        }

        /**
         * 取数据库实例。
         *
         * 迁移链不完整或打开失败时抛 [IncompleteMigrationPathException] / [DatabaseMigrationException]，
         * 由上层提示与重试；函数本身不删除、不重建库文件，因此旧数据不会因升级失败被清空。
         */
        fun getDatabase(context: Context): CheckInRecordDatabase {
            INSTANCE?.let { return it }
            synchronized(this) {
                INSTANCE?.let { return it }
                // 缺任何一跳迁移就直接失败，不回退到破坏性迁移（那会清空签到记录）
                DatabaseMigrationGuard.requireCompletePath(
                    DB_NAME, OLDEST_SUPPORTED_VERSION, SCHEMA_VERSION, MIGRATION_HOPS,
                )
                return DatabaseMigrationGuard.openOrThrow(
                    databaseName = DB_NAME,
                    fromVersion = OLDEST_SUPPORTED_VERSION,
                    toVersion = SCHEMA_VERSION,
                    onFailure = { failure ->
                        Log.e(TAG, "打开失败，保留旧库待处理：" + failure.toDiagnosticLine())
                        DatabaseRepo.recordMigrationFailure(failure)
                    },
                ) {
                    Room.databaseBuilder(
                        context.applicationContext,
                        CheckInRecordDatabase::class.java,
                        DB_NAME,
                    )
                        .addMigrations(*MIGRATIONS)
                        .build()
                }.also { INSTANCE = it }
            }
        }

        internal fun resetInstance() {
            synchronized(this) {
                runCatching { INSTANCE?.close() }
                INSTANCE = null
            }
        }
    }
}
