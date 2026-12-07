package com.yenaly.han1meviewer.logic.dao

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.entity.HKeyframeEntity
import com.yenaly.han1meviewer.util.ext.applicationContext

/**
 * 这是各种 有数据库需求的小功能 的聚集地，
 * 如果这个功能需要数据库就放到这里。
 *
 * @project Han1meViewer
 * @author Yenaly Liew
 * @time 2023/11/12 012 12:28
 */
@Database(
    entities = [HKeyframeEntity::class],
    version = 1, exportSchema = false
)
abstract class MiscellanyDatabase : RoomDatabase() {

    abstract val hKeyframeDao: HKeyframeDao

    companion object {
        private const val TAG = "MiscellanyDatabase"
        internal const val DB_NAME = "miscellany.db"

        /** 与 @Database(version) 一致；升版本时要同时补一跳 Migration，否则启动即显式失败。 */
        internal const val SCHEMA_VERSION = 1

        internal const val OLDEST_SUPPORTED_VERSION = 1

        private val MIGRATION_HOPS: List<MigrationHop> = emptyList()

        @Volatile
        private var INSTANCE: MiscellanyDatabase? = null

        val instance: MiscellanyDatabase
            get() = getInstance()

        fun getInstance(context: Context = applicationContext): MiscellanyDatabase {
            INSTANCE?.let { return it }
            synchronized(this) {
                INSTANCE?.let { return it }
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
                        MiscellanyDatabase::class.java,
                        DB_NAME,
                    ).build()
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