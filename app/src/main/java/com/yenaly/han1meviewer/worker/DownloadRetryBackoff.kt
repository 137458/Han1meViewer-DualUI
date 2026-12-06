// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.worker

/**
 * 下载失败重试退避：按尝试次数指数增长并封顶。
 *
 * 同一次 Worker 内的流式中断重试用它算等待时间；跨 Worker 的重试仍交给
 * WorkManager 自己的 BackoffPolicy（线性 10s），两者互不覆盖。
 */
object DownloadRetryBackoff {

    const val BASE_DELAY_MS = 1_000L
    const val MAX_DELAY_MS = 8_000L

    /**
     * @param attempt 第几次重试，从 1 开始；<= 0 表示首次尝试，不等待
     */
    fun delayMillis(
        attempt: Int,
        baseMillis: Long = BASE_DELAY_MS,
        maxMillis: Long = MAX_DELAY_MS,
    ): Long {
        if (attempt <= 0 || baseMillis <= 0) return 0
        val cap = maxMillis.coerceAtLeast(0)
        var delay = baseMillis
        var remaining = attempt - 1
        while (remaining > 0 && delay < cap) {
            delay = if (delay > cap / 2) cap else delay * 2
            remaining--
        }
        return delay.coerceAtMost(cap)
    }

    /**
     * 最后一次尝试留给 WorkManager 的 Result.retry()，避免内部重试把预算吃光。
     */
    fun canRetry(attempt: Int, maxAttempts: Int): Boolean = attempt < maxAttempts
}
