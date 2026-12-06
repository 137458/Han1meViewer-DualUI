// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.robust

import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.network.NetworkErrorAdvice
import com.yenaly.han1meviewer.logic.network.NetworkErrorKind
import com.yenaly.han1meviewer.logic.network.toNetworkError
import com.yenaly.han1meviewer.worker.DownloadRetryBackoff
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * 场景一：断网故障注入。
 *
 * 断网在链路上会依次表现为解析失败、连接失败、读超时，三类必须落到不同的
 * [NetworkErrorKind] 并给出对应建议；仓库层遗留的「503 ...」文案必须还原成
 * [NetworkErrorKind.SERVER]；进程内退避单调增长并封顶，预算耗尽后把重试权交回
 * WorkManager，不在进程里死循环。
 */
class NetworkOutageTest {

    @Test
    fun `断网时解析失败、连接失败、读超时分别归类`() {
        val dnsMessage = "Unable to resolve host hanime1.me: No address associated with hostname"
        val dns = UnknownHostException(dnsMessage).toNetworkError()
        assertEquals(NetworkErrorKind.DNS, dns.kind)
        assertEquals(NetworkErrorAdvice.SWITCH_NETWORK, dns.advice)
        assertEquals(R.string.home_error_dns, dns.messageRes)
        assertTrue(dns.isRetryable)
        assertNull(dns.statusCode)
        assertEquals(dnsMessage, dns.detail)

        val connect = ConnectException("Failed to connect to 104.21.0.1:443").toNetworkError()
        assertEquals(NetworkErrorKind.CONNECT, connect.kind)
        assertEquals(NetworkErrorAdvice.SWITCH_NETWORK, connect.advice)
        assertEquals(R.string.home_error_connect, connect.messageRes)
        assertTrue(connect.isRetryable)

        val readTimeout = SocketTimeoutException("Read timed out").toNetworkError()
        assertEquals(NetworkErrorKind.TIMEOUT, readTimeout.kind)
        assertEquals(NetworkErrorAdvice.RETRY, readTimeout.advice)
        assertEquals(R.string.home_error_timeout, readTimeout.messageRes)
        assertTrue(readTimeout.isRetryable)

        // okhttp 的读写超时是 InterruptedIOException，不能掉进更宽的 IO 分支
        val interrupted = InterruptedIOException("timeout").toNetworkError()
        assertEquals(NetworkErrorKind.TIMEOUT, interrupted.kind)
        assertEquals(R.string.home_error_timeout, interrupted.messageRes)
    }

    @Test
    fun `legacy 状态码文案还原为 SERVER 而不是通用文案`() {
        val server = IllegalStateException("503 Service Unavailable").toNetworkError()
        assertEquals(NetworkErrorKind.SERVER, server.kind)
        assertEquals(503, server.statusCode)
        assertEquals(NetworkErrorAdvice.RETRY, server.advice)
        assertEquals(R.string.home_error_server_unavailable, server.messageRes)
        assertTrue(server.isRetryable)
        assertEquals("503 Service Unavailable", server.detail)

        // 对照组：同样来自 legacy 文案，404 必须落到 NOT_FOUND，证明不是一律当 5xx
        val notFound = IllegalStateException("404 Not Found").toNetworkError()
        assertEquals(NetworkErrorKind.NOT_FOUND, notFound.kind)
        assertEquals(404, notFound.statusCode)
        assertEquals(NetworkErrorAdvice.FEEDBACK, notFound.advice)
        assertFalse(notFound.isRetryable)

        // 状态码后面必须紧跟空白，正文里的数字不算状态码
        assertEquals(
            NetworkErrorKind.UNKNOWN,
            IllegalStateException("503abc bad gateway").toNetworkError().kind,
        )
        // 空异常不伪造分类
        assertEquals(
            NetworkErrorKind.UNKNOWN,
            (null as Throwable?).toNetworkError().kind,
        )
    }

    @Test
    fun `断网退避单调增长并在 MAX_DELAY_MS 封顶`() {
        val delays = (1..8).map { attempt -> DownloadRetryBackoff.delayMillis(attempt) }
        assertEquals(
            listOf(1_000L, 2_000L, 4_000L, 8_000L, 8_000L, 8_000L, 8_000L, 8_000L),
            delays,
        )
        assertEquals(DownloadRetryBackoff.BASE_DELAY_MS, delays.first())
        assertEquals(DownloadRetryBackoff.MAX_DELAY_MS, delays.maxOrNull())
        // 首次尝试不等待
        assertEquals(0L, DownloadRetryBackoff.delayMillis(0))

        var previous = 0L
        delays.forEach { delay ->
            assertTrue("退避时长不得倒退", delay >= previous)
            assertTrue("退避时长不得超过上限", delay <= DownloadRetryBackoff.MAX_DELAY_MS)
            previous = delay
        }

        // 自定义上限同样不能被越过（500 → 1000 → 封顶 1500）
        assertEquals(1_500L, DownloadRetryBackoff.delayMillis(4, baseMillis = 500L, maxMillis = 1_500L))
    }

    @Test
    fun `重试预算耗尽后交回 WorkManager 而不是进程内死循环`() {
        val maxAttempts = 4
        var attempt = 1
        val inProcessDelays = mutableListOf<Long>()
        while (DownloadRetryBackoff.canRetry(attempt, maxAttempts)) {
            inProcessDelays += DownloadRetryBackoff.delayMillis(attempt)
            attempt += 1
            assertTrue("重试次数必须停在预算内，不能无限循环", attempt <= maxAttempts)
        }

        // 第 4 次尝试不再进程内重试：此时必须由 WorkManager 的 BackoffPolicy 接手
        assertEquals(maxAttempts, attempt)
        assertEquals(listOf(1_000L, 2_000L, 4_000L), inProcessDelays)
        assertFalse(DownloadRetryBackoff.canRetry(maxAttempts, maxAttempts))
        assertTrue(DownloadRetryBackoff.canRetry(maxAttempts - 1, maxAttempts))
        // 预算为 1 时一次进程内重试都不做，直接交给 WorkManager
        assertFalse(DownloadRetryBackoff.canRetry(1, 1))
    }
}
