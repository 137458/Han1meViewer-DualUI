// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.logic.dao

/**
 * 迁移路径上的一个相邻版本跨度，例如 3→4。
 *
 * 只有相邻跨度才对应 Room 的一条 [androidx.room.migration.Migration]，跳版升级必须拆成多段。
 */
data class MigrationHop(val fromVersion: Int, val toVersion: Int) {

    init {
        require(toVersion == fromVersion + 1) { "迁移跨度必须相邻：$fromVersion→$toVersion" }
    }

    override fun toString(): String = "$fromVersion→$toVersion"
}

/** 数据库打开失败的原因分类，用于生成可诊断的失败记录并决定上层提示。 */
enum class MigrationFailureKind(val reasonCode: String) {
    /** 缺少升级路径上的某个迁移。 */
    MISSING_MIGRATION("missing_migration"),

    /** schema 与声明版本不一致，或迁移结果没有通过 Room 校验。 */
    SCHEMA_MISMATCH("schema_mismatch"),

    /** SQLite 自身抛出的异常（磁盘、约束、库文件损坏等）。 */
    SQLITE_ERROR("sqlite_error"),

    /** 无法归类的失败。 */
    UNKNOWN("unknown"),
}

/**
 * 一次数据库打开失败的可诊断记录。
 *
 * 上层据此提示与重试；旧库文件保持原样，不做静默清库。
 */
data class MigrationFailure(
    val databaseName: String,
    val fromVersion: Int,
    val toVersion: Int,
    val kind: MigrationFailureKind,
    val detail: String,
    val occurredAtMillis: Long,
) {

    /** 单行诊断文本，便于直接写入日志。 */
    fun toDiagnosticLine(): String = buildString {
        append("db=").append(databaseName)
        append(" from=").append(fromVersion)
        append(" to=").append(toVersion)
        append(" reason=").append(kind.reasonCode)
        append(" at=").append(occurredAtMillis)
        append(" detail=").append(detail)
    }
}

/** 打开数据库的结果：成功拿到实例，失败拿到可诊断记录。 */
sealed interface DatabaseOpenResult<out T> {
    data class Opened<T>(val database: T) : DatabaseOpenResult<T>
    data class Failed(val failure: MigrationFailure) : DatabaseOpenResult<Nothing>
}

/** 迁移链不完整时的显式失败，取代「缺路径就清库」的破坏性回退。 */
class IncompleteMigrationPathException(
    val databaseName: String,
    val missingHops: List<MigrationHop>,
) : IllegalStateException(
    "数据库 $databaseName 的迁移路径不完整，缺少：${missingHops.joinToString()}；" +
        "请补齐 Migration，不要启用破坏性回退"
)

/** 打开失败抛给上层的异常，携带结构化失败记录。 */
class DatabaseMigrationException(
    val failure: MigrationFailure,
) : IllegalStateException("数据库 ${failure.databaseName} 打开失败：" + failure.toDiagnosticLine())

/**
 * Room 数据库的迁移护栏：只做判定与记录，不碰库文件。
 *
 * 三条约束：
 * 1. 缺迁移路径显式失败（[requireCompletePath] / [IncompleteMigrationPathException]），绝不回退到清库；
 * 2. 打开期异常转成 [DatabaseOpenResult.Failed]，失败原因可诊断（[MigrationFailureKind]）；
 * 3. 纯 Kotlin 实现、不依赖 Android，便于在 JVM 单测里覆盖边界。
 */
object DatabaseMigrationGuard {

    /** [fromVersion] 升到 [toVersion] 需要的全部相邻跨度；同版本或降级返回空列表（降级不由迁移覆盖）。 */
    fun requiredHops(fromVersion: Int, toVersion: Int): List<MigrationHop> =
        if (toVersion <= fromVersion) emptyList()
        else (fromVersion until toVersion).map { MigrationHop(it, it + 1) }

    /** [provided] 中缺失的跨度，按版本升序。 */
    fun missingHops(
        fromVersion: Int,
        toVersion: Int,
        provided: Collection<MigrationHop>,
    ): List<MigrationHop> {
        val required = requiredHops(fromVersion, toVersion)
        if (required.isEmpty()) return emptyList()
        // 逐段比对：只查首尾两跳会漏掉中间的空洞（例如 1→2、2→3、4→5 缺 3→4）
        val available = provided.toSet()
        return required.filterNot(available::contains)
    }

    /** 校验迁移链是否覆盖 [fromVersion]→[toVersion]，不完整时抛 [IncompleteMigrationPathException]。 */
    fun requireCompletePath(
        databaseName: String,
        fromVersion: Int,
        toVersion: Int,
        provided: Collection<MigrationHop>,
    ) {
        val missing = missingHops(fromVersion, toVersion, provided)
        if (missing.isNotEmpty()) throw IncompleteMigrationPathException(databaseName, missing)
    }

    /** cause 链最多看这么多层，避免异常自引用导致死循环。 */
    private const val MAX_CAUSE_DEPTH = 8

    /** 按 Room / SQLite 的报错归类失败原因；沿 cause 链查找，包裹异常也能识别。 */
    fun classify(throwable: Throwable): MigrationFailureKind {
        var current: Throwable? = throwable
        var depth = 0
        while (current != null && depth < MAX_CAUSE_DEPTH) {
            classifySingle(current)?.let { return it }
            val cause = current.cause
            current = if (cause === current) null else cause
            depth++
        }
        return MigrationFailureKind.UNKNOWN
    }

    /** 单层归类：先认 Room 的固定文案，再按 SQLite 异常类型及其父类链判断，未命中交给外层继续看 cause。 */
    private fun classifySingle(throwable: Throwable): MigrationFailureKind? {
        val message = throwable.message.orEmpty().lowercase()
        val hasSqliteException = generateSequence<Class<*>>(throwable.javaClass) { it.superclass }
            .any { it.name.contains("SQLiteException") }
        return when {
            message.contains("a migration from") && message.contains("not found") ->
                MigrationFailureKind.MISSING_MIGRATION

            message.contains("did not properly handle") -> MigrationFailureKind.SCHEMA_MISMATCH
            message.contains("room cannot verify the data integrity") ->
                MigrationFailureKind.SCHEMA_MISMATCH

            message.contains("pre-packaged database has an invalid schema") ->
                MigrationFailureKind.SCHEMA_MISMATCH

            message.contains("database disk image is malformed") ||
                message.contains("file is not a database") ->
                MigrationFailureKind.SQLITE_ERROR

            hasSqliteException -> MigrationFailureKind.SQLITE_ERROR
            else -> null
        }
    }

    /** 生成失败记录；[MigrationFailure.detail] 保留异常类型与原始文案，便于日志排查。 */
    fun describe(
        databaseName: String,
        fromVersion: Int,
        toVersion: Int,
        throwable: Throwable,
        occurredAtMillis: Long,
    ): MigrationFailure = MigrationFailure(
        databaseName = databaseName,
        fromVersion = fromVersion,
        toVersion = toVersion,
        kind = classify(throwable),
        detail = "${throwable.javaClass.name}: ${throwable.message}",
        occurredAtMillis = occurredAtMillis,
    )

    /**
     * 包住一次数据库打开：成功返回 [DatabaseOpenResult.Opened]，抛异常则返回
     * [DatabaseOpenResult.Failed]，由上层决定提示与重试——不删除、不重建库文件。
     */
    fun <T> openOrReport(
        databaseName: String,
        fromVersion: Int,
        toVersion: Int,
        occurredAtMillis: () -> Long = { System.currentTimeMillis() },
        open: () -> T,
    ): DatabaseOpenResult<T> = try {
        DatabaseOpenResult.Opened(open())
    } catch (e: VirtualMachineError) {
        // VM 级错误（OOM、栈溢出）与迁移无关，不能当成可诊断的失败吞掉
        throw e
    } catch (e: Throwable) {
        DatabaseOpenResult.Failed(describe(databaseName, fromVersion, toVersion, e, occurredAtMillis()))
    }

    /**
     * 打开数据库；失败时先交给 [onFailure] 记日志，再抛 [DatabaseMigrationException]。
     *
     * 与 [openOrReport] 的区别只有失败后的动作：这里是「立刻显式失败」，由调用方决定怎么提示用户。
     */
    fun <T> openOrThrow(
        databaseName: String,
        fromVersion: Int,
        toVersion: Int,
        occurredAtMillis: () -> Long = { System.currentTimeMillis() },
        onFailure: (MigrationFailure) -> Unit = {},
        open: () -> T,
    ): T = when (val result = openOrReport(databaseName, fromVersion, toVersion, occurredAtMillis, open)) {
        is DatabaseOpenResult.Failed -> {
            onFailure(result.failure)
            throw DatabaseMigrationException(result.failure)
        }

        is DatabaseOpenResult.Opened<*> -> {
            @Suppress("UNCHECKED_CAST")
            result.database as T
        }
    }
}
