package com.yenaly.han1meviewer.logic.network

import com.yenaly.han1meviewer.logic.exception.HUpdaterException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.Response

/**
 * [orThrowVersionCheck] 与 [orThrowDownload] 响应分类映射测试。
 */
class GitHubErrorMapperTest {

    @Test
    fun `orThrowVersionCheck returns body on success and throws SERVER on null body`() {
        val ok = Response.success("v1.5.7")
        assertEquals("v1.5.7", ok.orThrowVersionCheck("/releases/latest"))

        val emptyOk: Response<String?> = Response.success(null)
        val ex = assertThrows(HUpdaterException.VersionCheck::class.java) {
            emptyOk.orThrowVersionCheck("/releases/latest")
        }
        assertEquals(HUpdaterException.VersionCheck.Reason.SERVER, ex.reason)
    }

    @Test
    fun `orThrowVersionCheck maps HTTP status and rate-limit hints accurately`() {
        val cases = listOf(
            Triple(401, "Bad credentials", HUpdaterException.VersionCheck.Reason.BAD_CREDENTIALS),
            Triple(403, "API rate limit exceeded", HUpdaterException.VersionCheck.Reason.RATE_LIMITED),
            Triple(403, "Resource not accessible", HUpdaterException.VersionCheck.Reason.FORBIDDEN),
            Triple(404, "Not Found", HUpdaterException.VersionCheck.Reason.NO_RELEASE),
            Triple(410, "Gone", HUpdaterException.VersionCheck.Reason.NO_RELEASE),
            Triple(429, "Too many requests", HUpdaterException.VersionCheck.Reason.RATE_LIMITED),
            Triple(503, "Service Unavailable", HUpdaterException.VersionCheck.Reason.SERVER),
        )

        cases.forEach { (code, bodyText, expectedReason) ->
            val resp = Response.error<String>(
                code,
                bodyText.toResponseBody("application/json".toMediaType()),
            )
            val ex = assertThrows(HUpdaterException.VersionCheck::class.java) {
                resp.orThrowVersionCheck("/releases/latest")
            }
            assertEquals("HTTP $code reason mismatch", expectedReason, ex.reason)
            assertEquals("HTTP $code statusCode mismatch", code, ex.statusCode)
        }
    }

    @Test
    fun `orThrowDownload maps success and HTTP failure categories`() {
        val body = "apk-bytes".toResponseBody("application/octet-stream".toMediaType())
        assertSame(body, Response.success(body).orThrowDownload("/artifacts/1/zip"))

        val cases = listOf(
            Triple(401, "Bad credentials", HUpdaterException.Download.Reason.BAD_CREDENTIALS),
            Triple(403, "Secondary rate limit", HUpdaterException.Download.Reason.RATE_LIMITED),
            Triple(403, "Artifact expired", HUpdaterException.Download.Reason.ARTIFACT_EXPIRED),
            Triple(404, "Not Found", HUpdaterException.Download.Reason.ARTIFACT_EXPIRED),
            Triple(410, "Gone", HUpdaterException.Download.Reason.ARTIFACT_EXPIRED),
            Triple(429, "Too many requests", HUpdaterException.Download.Reason.RATE_LIMITED),
            Triple(400, "Bad request", HUpdaterException.Download.Reason.CLIENT),
            Triple(502, "Bad Gateway", HUpdaterException.Download.Reason.SERVER),
        )

        cases.forEach { (code, bodyText, expectedReason) ->
            val resp = Response.error<okhttp3.ResponseBody>(
                code,
                bodyText.toResponseBody("text/plain".toMediaType()),
            )
            val ex = assertThrows(HUpdaterException.Download::class.java) {
                resp.orThrowDownload("/artifacts/1/zip")
            }
            assertEquals("HTTP $code reason mismatch", expectedReason, ex.reason)
            assertEquals("HTTP $code statusCode mismatch", code, ex.statusCode)
        }
    }
}
