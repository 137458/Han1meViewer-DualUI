// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.logic.network

import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.exception.CloudFlareBlockedException
import com.yenaly.han1meviewer.logic.exception.HUpdaterException
import com.yenaly.han1meviewer.logic.exception.HanimeNotFoundException
import com.yenaly.han1meviewer.logic.exception.IPBlockedException
import com.yenaly.han1meviewer.logic.exception.ParseException
import kotlinx.serialization.SerializationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.EOFException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

/**
 * [toNetworkError] / [classifyHttpFailure] / [emptyResponseError] 的分类与文案映射测试。
 *
 * 断言对象统一是「分类 + 文案资源 + 建议动作」，避免只断「不抛异常」这种空断言。
 */
class NetworkErrorClassifierTest {

    @Test
    fun `dns failure is classified as dns with switch-network advice`() {
        val raw = "Unable to resolve host \"hanime1.me\": No address associated with hostname"
        val error = UnknownHostException(raw).toNetworkError()

        assertEquals(NetworkErrorKind.DNS, error.kind)
        assertEquals(R.string.home_error_dns, error.messageRes)
        assertEquals(NetworkErrorAdvice.SWITCH_NETWORK, error.advice)
        assertTrue(error.isRetryable)
        assertNull(error.statusCode)
        assertEquals(raw, error.detail)
    }

    @Test
    fun `socket timeout and interrupted io share the timeout kind`() {
        val socketTimeout = SocketTimeoutException("timeout").toNetworkError()
        assertEquals(NetworkErrorKind.TIMEOUT, socketTimeout.kind)
        assertEquals(R.string.home_error_timeout, socketTimeout.messageRes)
        assertEquals(NetworkErrorAdvice.RETRY, socketTimeout.advice)

        val interrupted = InterruptedIOException("timeout").toNetworkError()
        assertEquals(NetworkErrorKind.TIMEOUT, interrupted.kind)
        assertEquals(R.string.home_error_timeout, interrupted.messageRes)
    }

    @Test
    fun `tls handshake failure is classified as tls`() {
        val error =
            SSLHandshakeException("Trust anchor for certification path not found").toNetworkError()

        assertEquals(NetworkErrorKind.TLS, error.kind)
        assertEquals(R.string.home_error_ssl, error.messageRes)
        assertEquals(NetworkErrorAdvice.SWITCH_NETWORK, error.advice)
    }

    @Test
    fun `connect failures including no-route are classified as connect`() {
        val refused = ConnectException("Failed to connect to hanime1.me/1.2.3.4:443").toNetworkError()
        assertEquals(NetworkErrorKind.CONNECT, refused.kind)
        assertEquals(R.string.home_error_connect, refused.messageRes)
        assertEquals(NetworkErrorAdvice.SWITCH_NETWORK, refused.advice)

        val noRoute = NoRouteToHostException("No route to host").toNetworkError()
        assertEquals(NetworkErrorKind.CONNECT, noRoute.kind)
        assertEquals(R.string.home_error_connect, noRoute.messageRes)
    }

    @Test
    fun `socket reset and premature eof take different kinds`() {
        val reset = SocketException("Connection reset by peer").toNetworkError()
        assertEquals(NetworkErrorKind.CONNECTION_RESET, reset.kind)
        assertEquals(R.string.home_error_connection_reset, reset.messageRes)
        assertEquals(NetworkErrorAdvice.RETRY, reset.advice)

        val closed = SocketException("Socket closed").toNetworkError()
        assertEquals(NetworkErrorKind.IO, closed.kind)
        assertEquals(R.string.home_error_connection_interrupted, closed.messageRes)

        val eof = EOFException("unexpected end of stream").toNetworkError()
        assertEquals(NetworkErrorKind.IO, eof.kind)

        val plainIo = IOException("unexpected end of stream").toNetworkError()
        assertEquals(NetworkErrorKind.IO, plainIo.kind)
        assertEquals(R.string.home_error_connection_interrupted, plainIo.messageRes)
    }

    @Test
    fun `ip block wins over cloudflare challenge because it is the subclass`() {
        val ipBlocked = IPBlockedException("blocked").toNetworkError()
        assertEquals(NetworkErrorKind.IP_BLOCKED, ipBlocked.kind)
        assertEquals(R.string.cloudflare_ip_block_warning, ipBlocked.messageRes)
        assertEquals(NetworkErrorAdvice.SWITCH_NETWORK, ipBlocked.advice)

        val challenge = CloudFlareBlockedException("challenge").toNetworkError()
        assertEquals(NetworkErrorKind.CLOUDFLARE, challenge.kind)
        assertEquals(R.string.cloudflare_network_mismatch, challenge.messageRes)
        assertEquals(NetworkErrorAdvice.WAIT, challenge.advice)
    }

    @Test
    fun `missing content is not retryable and asks for feedback`() {
        val error = HanimeNotFoundException("Video not found").toNetworkError()

        assertEquals(NetworkErrorKind.NOT_FOUND, error.kind)
        assertEquals(R.string.home_error_not_found, error.messageRes)
        assertEquals(NetworkErrorAdvice.FEEDBACK, error.advice)
        assertFalse(error.isRetryable)
    }

    @Test
    fun `parser and json serializer failures share the parse kind`() {
        val parser = ParseException("Parser.homePage => videoList").toNetworkError()
        assertEquals(NetworkErrorKind.PARSE, parser.kind)
        assertEquals(R.string.parse_error_msg, parser.messageRes)
        assertFalse(parser.isRetryable)

        val json = SerializationException("Unexpected JSON token at offset 12").toNetworkError()
        assertEquals(NetworkErrorKind.PARSE, json.kind)
        assertEquals(R.string.parse_error_msg, json.messageRes)
    }

    @Test
    fun `http status table maps each code class to a stable kind`() {
        val cases = listOf(
            403 to NetworkErrorKind.FORBIDDEN,
            404 to NetworkErrorKind.NOT_FOUND,
            410 to NetworkErrorKind.NOT_FOUND,
            408 to NetworkErrorKind.TIMEOUT,
            429 to NetworkErrorKind.RATE_LIMITED,
            500 to NetworkErrorKind.SERVER,
            503 to NetworkErrorKind.SERVER,
            599 to NetworkErrorKind.SERVER,
            200 to NetworkErrorKind.EMPTY_RESPONSE,
            204 to NetworkErrorKind.EMPTY_RESPONSE,
            400 to NetworkErrorKind.UNKNOWN,
            499 to NetworkErrorKind.UNKNOWN,
            600 to NetworkErrorKind.UNKNOWN,
            302 to NetworkErrorKind.UNKNOWN,
        )

        cases.forEach { (code, expected) ->
            val error = classifyHttpFailure(code)
            assertEquals("HTTP $code kind mismatch", expected, error.kind)
            assertEquals("HTTP $code statusCode mismatch", code, error.statusCode)
            assertNull("HTTP $code detail should stay null", error.detail)
        }
    }

    @Test
    fun `http body markers distinguish ip block cloudflare and plain forbidden`() {
        val ipBlocked = classifyHttpFailure(403, "Sorry, you have been blocked by Cloudflare")
        assertEquals(NetworkErrorKind.IP_BLOCKED, ipBlocked.kind)

        // 两种特征同时出现时按 IP 封禁优先，因为它是更具体的结论
        val both = classifyHttpFailure(403, "Just a moment... you have been blocked")
        assertEquals(NetworkErrorKind.IP_BLOCKED, both.kind)

        val challenge = classifyHttpFailure(403, "JUST A MOMENT — checking your browser")
        assertEquals(NetworkErrorKind.CLOUDFLARE, challenge.kind)

        val attention = classifyHttpFailure(403, "Attention Required! | Cloudflare")
        assertEquals(NetworkErrorKind.CLOUDFLARE, attention.kind)

        val forbiddenBody = "{\"message\":\"Resource not accessible by integration\"}"
        val forbidden = classifyHttpFailure(403, forbiddenBody)
        assertEquals(NetworkErrorKind.FORBIDDEN, forbidden.kind)
        assertEquals(forbiddenBody, forbidden.detail)

        // 特征只对 403 生效：404 带挑战页文案仍然是「没找到」
        val notFound = classifyHttpFailure(404, "Just a moment")
        assertEquals(NetworkErrorKind.NOT_FOUND, notFound.kind)
    }

    @Test
    fun `retrofit http exception keeps status code and forwards its message`() {
        val response = Response.error<Any>(
            503,
            "Service Unavailable".toResponseBody("text/plain".toMediaType()),
        )
        val exception = HttpException(response)
        val error = exception.toNetworkError()

        assertEquals(NetworkErrorKind.SERVER, error.kind)
        assertEquals(503, error.statusCode)
        // 诊断细节只是把异常自带的信息透传出去，不猜 Retrofit 的文案格式
        assertEquals(exception.message, error.detail)
    }

    @Test
    fun `legacy status-code messages from repository layer are recognised`() {
        val rateLimited = IllegalStateException("429 Too Many Requests").toNetworkError()
        assertEquals(NetworkErrorKind.RATE_LIMITED, rateLimited.kind)
        assertEquals(429, rateLimited.statusCode)

        val server = IllegalStateException("503 Service Unavailable").toNetworkError()
        assertEquals(NetworkErrorKind.SERVER, server.kind)
        assertEquals(503, server.statusCode)

        val bare = IllegalStateException("404").toNetworkError()
        assertEquals(NetworkErrorKind.NOT_FOUND, bare.kind)

        // 前三位是数字但第四位不是空白，不能当状态码
        val notAStatus = IllegalStateException("4041 pages failed").toNetworkError()
        assertEquals(NetworkErrorKind.UNKNOWN, notAStatus.kind)
        assertNull(notAStatus.statusCode)

        // 状态码不在开头，按未知处理，避免把正文里的数字误判
        val trailing = IllegalStateException("download failed with 503").toNetworkError()
        assertEquals(NetworkErrorKind.UNKNOWN, trailing.kind)
        assertNull(trailing.statusCode)
    }

    @Test
    fun `empty success body has its own retryable kind`() {
        val error = emptyResponseError()
        assertEquals(NetworkErrorKind.EMPTY_RESPONSE, error.kind)
        assertEquals(R.string.home_error_server_unavailable, error.messageRes)
        assertEquals(NetworkErrorAdvice.RETRY, error.advice)
        assertTrue(error.isRetryable)
        assertNull(error.statusCode)

        assertEquals("body was empty", emptyResponseError("body was empty").detail)
    }

    @Test
    fun `unknown throwables and null fall back to the generic message`() {
        val nullError = (null as Throwable?).toNetworkError()
        assertEquals(NetworkErrorKind.UNKNOWN, nullError.kind)
        assertEquals(R.string.home_error_generic, nullError.messageRes)
        assertNull(nullError.detail)

        val boom = RuntimeException("boom").toNetworkError()
        assertEquals(NetworkErrorKind.UNKNOWN, boom.kind)
        assertEquals("boom", boom.detail)
        assertEquals(NetworkErrorAdvice.RETRY, boom.advice)
    }

    @Test
    fun `updater exception exposes its status code but stays unknown otherwise`() {
        val withStatus = HUpdaterException.VersionCheck(
            message = "GitHub 请求失败",
            reason = HUpdaterException.VersionCheck.Reason.SERVER,
            statusCode = 503,
        ).toNetworkError()
        assertEquals(NetworkErrorKind.SERVER, withStatus.kind)
        assertEquals(503, withStatus.statusCode)

        val withoutStatus = HUpdaterException.Download(
            message = "更新包下载失败",
            reason = HUpdaterException.Download.Reason.ARTIFACT_EXPIRED,
        ).toNetworkError()
        assertEquals(NetworkErrorKind.UNKNOWN, withoutStatus.kind)
        assertEquals("更新包下载失败", withoutStatus.detail)
    }

    @Test
    fun `detail text is capped to keep diagnostics bounded`() {
        val error = IOException("x".repeat(400)).toNetworkError()
        assertEquals(300, error.detail?.length)
    }
}
