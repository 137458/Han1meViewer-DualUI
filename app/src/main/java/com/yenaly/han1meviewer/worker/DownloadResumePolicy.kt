// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.worker

/**
 * 断点续传的纯决策逻辑：从哪个字节继续、HTTP 响应怎么解读、写完怎么校验。
 *
 * 半成品文件一律保留，只有"已有字节本身不可信"（超出目标长度）才整段重下；
 * 校验失败时也只允许 [MAX_FULL_RESTARTS] 次整段重下，避免无限重下。
 */
object DownloadResumePolicy {

    /** 单次下载内允许的整段重下次数（超过则上抛，交给 WorkManager 的重试预算） */
    const val MAX_FULL_RESTARTS = 1

    sealed interface Start {
        /** 目标长度未知（HEAD/Content-Range 都没拿到），无法决定续传点 */
        data object LengthUnknown : Start

        /** 从头下载（同时用于"已有字节不可信"的整段重下） */
        data object FromStart : Start

        /** 目标长度已全部落盘，直接收尾 */
        data object AlreadyComplete : Start

        data class FromOffset(val offset: Long) : Start
    }

    enum class RangeAction {
        /** 当前响应可以按 [DownloadResumePolicy] 决定的偏移写入 */
        Write,

        /** 服务器忽略 Range 返回 200（RFC 9110 允许），放弃断点、清空进度从头写 */
        RestartFromZero,

        /** 416 Range Not Satisfiable：本轮先清零，再重发不带 Range 的请求 */
        ReRequestWithoutRange,

        /** 不可续传的错误响应 */
        Fail,
    }

    enum class Integrity { Ok, Short, Over, Unknown }

    /**
     * @param expectedLength 目标完整长度（数据库记录或 HEAD/Content-Range 探测值）
     * @param persistedLength 数据库里的已下载字节数（检查点写库有延迟，可能落后）
     * @param actualFileLength 磁盘上文件的真实长度，provider 不报大小时传 null
     *
     * 磁盘长度优先：它才是唯一能保证"已写入的字节"的事实来源；DB 记录只作为
     * provider 不报大小时的退路。
     */
    fun resolveStart(
        expectedLength: Long,
        persistedLength: Long,
        actualFileLength: Long?,
    ): Start {
        if (expectedLength <= 0) return Start.LengthUnknown
        val actual = actualFileLength?.coerceAtLeast(0)
        if (actual != null) {
            return when {
                // 超出目标长度说明前缀已不可信（远端文件变小/换片），整段重下
                actual > expectedLength -> Start.FromStart
                actual >= expectedLength -> Start.AlreadyComplete
                actual > 0 -> Start.FromOffset(actual)
                else -> Start.FromStart
            }
        }
        val persisted = persistedLength.coerceAtLeast(0)
        return when {
            persisted >= expectedLength -> Start.AlreadyComplete
            persisted > 0 -> Start.FromOffset(persisted)
            else -> Start.FromStart
        }
    }

    /**
     * 只在已有断点（offset > 0）时才谈"服务器是否支持续传"；
     * 从头请求（offset == 0）按普通 2xx 判定。
     */
    fun classifyRangeResponse(requestedOffset: Long, statusCode: Int): RangeAction = when {
        requestedOffset > 0 && statusCode == 200 -> RangeAction.RestartFromZero
        requestedOffset > 0 && statusCode == 416 -> RangeAction.ReRequestWithoutRange
        requestedOffset > 0 && statusCode != 206 -> RangeAction.Fail
        requestedOffset <= 0 && statusCode !in 200..299 -> RangeAction.Fail
        else -> RangeAction.Write
    }

    /**
     * 长度校验：只有长度这一种可用的完整性证据（服务端不提供校验和）。
     */
    fun checkIntegrity(expectedLength: Long, bytesOnDisk: Long): Integrity = when {
        expectedLength <= 0 -> Integrity.Unknown
        bytesOnDisk == expectedLength -> Integrity.Ok
        bytesOnDisk < expectedLength -> Integrity.Short
        else -> Integrity.Over
    }

    fun shouldRestartWhole(integrity: Integrity, usedRestarts: Int): Boolean {
        val mismatch = integrity == Integrity.Short || integrity == Integrity.Over
        return mismatch && usedRestarts < MAX_FULL_RESTARTS
    }
}
