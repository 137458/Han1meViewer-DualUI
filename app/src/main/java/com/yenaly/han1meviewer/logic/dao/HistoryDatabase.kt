package com.yenaly.han1meviewer.logic.dao

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.core.content.contentValuesOf
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.entity.HanimeAdvancedSearchHistoryEntity
import com.yenaly.han1meviewer.logic.entity.SearchHistoryEntity
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.util.ext.applicationContext

/**
 * @project Hanime1
 * @author Yenaly Liew
 * @time 2022/06/22 022 22:46
 */
@Database(
    entities = [SearchHistoryEntity::class,
        WatchHistoryEntity::class,
        HanimeAdvancedSearchHistoryEntity::class],
    version = 5, exportSchema = false
)
abstract class HistoryDatabase : RoomDatabase() {

    abstract val searchHistory: SearchHistoryDao

    abstract val watchHistory: WatchHistoryDao

    abstract val hanimeAdvancedSearchHistory: HanimeAdvancedSearchHistoryDao

    companion object {
        private const val TAG = "HistoryDatabase"
        internal const val DB_NAME = "history.db"

        /** 与 @Database(version) 一致；升版本时要同时补一跳 Migration，否则启动即显式失败。 */
        internal const val SCHEMA_VERSION = 5

        /** 本库从版本 1 开始发版，1→SCHEMA_VERSION 的每一跳都必须有迁移。 */
        internal const val OLDEST_SUPPORTED_VERSION = 1

        private val MIGRATIONS = arrayOf(
            Migration1To2,
            Migration2To3,
            Migration3To4,
            Migration4To5,
        )

        private val MIGRATION_HOPS = MIGRATIONS.map {
            MigrationHop(it.startVersion, it.endVersion)
        }

        @Volatile
        private var INSTANCE: HistoryDatabase? = null

        val instance: HistoryDatabase
            get() = getInstance()

        fun getInstance(context: Context = applicationContext): HistoryDatabase {
            INSTANCE?.let { return it }
            synchronized(this) {
                INSTANCE?.let { return it }
                // 缺任何一跳迁移就直接失败，不回退到破坏性迁移（那会清空观看历史）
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
                        HistoryDatabase::class.java,
                        DB_NAME,
                    ).addMigrations(*MIGRATIONS).build()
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

    object Migration1To2 : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {

            val cursor = db.query(
                """SELECT id, redirectLink FROM WatchHistoryEntity"""
            )
            while (cursor.moveToNext()) {
                val id = cursor.getInt(cursor.getColumnIndexOrThrow("id"))
                val url = cursor.getString(cursor.getColumnIndexOrThrow("redirectLink"))
                val videoCode =
                    url.substringAfter("v=") // 不用 String.toVideoCode() 的原因是，防止該拓展函數因不可抗力改變導致 migrate 失敗
                val values = contentValuesOf("redirectLink" to videoCode)
                db.update(
                    "WatchHistoryEntity",
                    SQLiteDatabase.CONFLICT_REPLACE,
                    values,
                    "id = ?", arrayOf(id)
                )
            }
            db.execSQL(
                """ALTER TABLE WatchHistoryEntity
                   RENAME COLUMN redirectLink TO videoCode"""
            )
        }
    }
    object Migration2To3 : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 增加播放进度列，默认值为 0
            db.execSQL(
                """ALTER TABLE WatchHistoryEntity
                   ADD COLUMN progress INTEGER NOT NULL DEFAULT 0"""
            )
        }
    }
    object Migration3To4 : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `HanimeAdvancedSearchHistory` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `query` TEXT,
                    `genre` TEXT,
                    `sort` TEXT,
                    `broad` INTEGER,
                    `date` TEXT,
                    `duration` TEXT,
                    `tags` TEXT,
                    `brands` TEXT,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }
    object Migration4To5 : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 增加「已看完」列，旧数据默认视为已看完以保留原有标记
            db.execSQL(
                """ALTER TABLE WatchHistoryEntity
                   ADD COLUMN watched INTEGER NOT NULL DEFAULT 1"""
            )
        }
    }
}



