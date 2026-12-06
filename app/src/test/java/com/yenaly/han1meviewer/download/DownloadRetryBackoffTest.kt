// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.download

import com.yenaly.han1meviewer.worker.DownloadRetryBackoff
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 失败重试退避测试：指数增长、上限封顶与尝试次数预算。
 */
class DownloadRetryBackoffTest {

    @Test
    fun `delay doubles per attempt and stops at the cap`() {
        assertEquals(1_000L, DownloadRetryBackoff.delayMillis(1))
        assertEquals(2_000L, DownloadRetryBackoff.delayMillis(2))
        assertEquals(4_000L, DownloadRetryBackoff.delayMillis(3))
        assertEquals(8_000L, DownloadRetryBackoff.delayMillis(4))
        assertEquals(8_000L, DownloadRetryBackoff.delayMillis(9))
    }

    @Test
    fun `attempt zero and negative attempts wait nothing`() {
        assertEquals(0L, DownloadRetryBackoff.delayMillis(0))
        assertEquals(0L, DownloadRetryBackoff.delayMillis(-3))
    }

    @Test
    fun `custom base and cap are respected`() {
        assertEquals(500L, DownloadRetryBackoff.delayMillis(1, baseMillis = 500, maxMillis = 1_500))
        assertEquals(1_000L, DownloadRetryBackoff.delayMillis(2, baseMillis = 500, maxMillis = 1_500))
        assertEquals(1_500L, DownloadRetryBackoff.delayMillis(5, baseMillis = 500, maxMillis = 1_500))
    }

    @Test
    fun `retry budget keeps the last attempt for the work manager`() {
        assertTrue(DownloadRetryBackoff.canRetry(1, maxAttempts = 3))
        assertTrue(DownloadRetryBackoff.canRetry(2, maxAttempts = 3))
        assertFalse(DownloadRetryBackoff.canRetry(3, maxAttempts = 3))
    }
}
