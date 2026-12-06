// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.logic.network

import com.yenaly.han1meviewer.logic.exception.CloudFlareBlockedException
import com.yenaly.han1meviewer.logic.exception.HUpdaterException
import com.yenaly.han1meviewer.logic.exception.HanimeNotFoundException
import com.yenaly.han1meviewer.logic.exception.IPBlockedException
import com.yenaly.han1meviewer.logic.exception.ParseException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.EOFException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.UnknownHostException
import java.util.Locale
import javax.net.ssl.SSLException

/** 诊断细节保留的字符上限：够看出原因，又不会把整页 HTML 塞进日志或崩溃上报。 */
private const val MAX_DETAIL_LENGTH = 300

/** Cloudflare「IP 被封」页的固定文案特征，比较前统一转小写。 */
private val IP_BLOCKED_MARKERS = listOf(
    "you have been blocked",
    "your ip has been blocked",
)

/** Cloudflare「人机校验」页的固定文案特征。 */
private val CLOUDFLARE_CHALLENGE_MARKERS = listOf(
    "just a moment",
    "cf-chl",
    "attention required",
    "checking your browser",
)

/** 三位 HTTP 状态码的合法区间。 */
private const val MIN_HTTP_STATUS = 100
private const val MAX_HTTP_STATUS = 599

/**
 * 把任意异常归类成 [NetworkError]。
 *
 * 判定只依赖异常对象本身（类型、message、状态码），不读 Context、不读设置、不读时间，
 * 因此可以在纯 JVM 单测里直接断言分类结果。
 *
 * 分支顺序有意为之：
 * - [IPBlockedException] 是 [CloudFlareBlockedException] 的子类，必须排在前面；
 * - [ConnectException] / [NoRouteToHostException] 是 [SocketException] 的子类，
 *   [InterruptedIOException] 覆盖 SocketTimeoutException，TLS 与 EOF 又都是
 *   [IOException] 的子孙，父类分支只能放在最后。
 */
fun Throwable?.toNetworkError(): NetworkError {
    val throwable = this ?: return NetworkError(NetworkErrorKind.UNKNOWN)
    val detail = throwable.detailOrNull()
    val kind = when (throwable) {
        is IPBlockedException -> NetworkErrorKind.IP_BLOCKED
        is CloudFlareBlockedException -> NetworkErrorKind.CLOUDFLARE
        is HanimeNotFoundException -> NetworkErrorKind.NOT_FOUND
        is ParseException, is SerializationException -> NetworkErrorKind.PARSE

        // Retrofit 已经把状态码解析出来了，直接用，不去解析它的 message。
        is HttpException -> return classifyHttpFailure(throwable.code(), detail = detail)

        // 更新模块的异常自带分类与文案（update_error_*），这里只借用它的状态码；
        // 没有状态码时不把它降级成通用网络文案，避免覆盖更新流程的专用提示。
        is HUpdaterException -> {
            val status = throwable.statusCode
            return if (status != null) {
                classifyHttpFailure(status, detail = detail)
            } else {
                NetworkError(NetworkErrorKind.UNKNOWN, detail = detail)
            }
        }

        is UnknownHostException -> NetworkErrorKind.DNS
        is SSLException -> NetworkErrorKind.TLS
        is InterruptedIOException -> NetworkErrorKind.TIMEOUT
        is ConnectException -> NetworkErrorKind.CONNECT
        is NoRouteToHostException -> NetworkErrorKind.CONNECT
        is SocketException ->
            if (throwable.hasMessageContaining("reset")) NetworkErrorKind.CONNECTION_RESET
            else NetworkErrorKind.IO

        is EOFException -> NetworkErrorKind.IO
        is IOException -> NetworkErrorKind.IO

        // 仓库层把没有专属异常的状态码编码进 message，这里兜底还原。
        else ->
            return throwable.legacyHttpError()
                ?: NetworkError(NetworkErrorKind.UNKNOWN, detail = detail)
    }
    return NetworkError(kind, detail = detail)
}

/**
 * HTTP 失败分类的纯函数入口：状态码 + 错误响应体 → [NetworkError]。
 *
 * 拦截器或仓库层在还没抛异常时可以直接调用；[toNetworkError] 内部也复用它。
 *
 * @param statusCode HTTP 状态码
 * @param body 错误响应体（可为 null/空白）；只有 403 会用它区分 IP 封禁与人机校验
 * @param detail 诊断细节，默认取 [body]
 */
fun classifyHttpFailure(
    statusCode: Int,
    body: String? = null,
    detail: String? = body,
): NetworkError {
    // 用 Locale.ROOT 转小写：跟随系统语言会让土耳其语环境下的 I 变成无点的 ı，特征匹配就失效了。
    val text = body.orEmpty().lowercase(Locale.ROOT)
    val kind = when {
        statusCode == 403 && text.containsAny(IP_BLOCKED_MARKERS) -> NetworkErrorKind.IP_BLOCKED
        statusCode == 403 && text.containsAny(CLOUDFLARE_CHALLENGE_MARKERS) ->
            NetworkErrorKind.CLOUDFLARE

        statusCode == 403 -> NetworkErrorKind.FORBIDDEN
        statusCode == 404 || statusCode == 410 -> NetworkErrorKind.NOT_FOUND
        statusCode == 408 -> NetworkErrorKind.TIMEOUT
        statusCode == 429 -> NetworkErrorKind.RATE_LIMITED
        statusCode in 500..MAX_HTTP_STATUS -> NetworkErrorKind.SERVER
        // 走到失败分类却拿到 2xx，只可能是成功码配了空响应体（网关/缓存异常）
        statusCode in 200..299 -> NetworkErrorKind.EMPTY_RESPONSE
        else -> NetworkErrorKind.UNKNOWN
    }
    return NetworkError(kind, statusCode = statusCode, detail = detail?.take(MAX_DETAIL_LENGTH))
}

/**
 * 2xx 但响应体为空：服务端给了成功码却没给内容，多为网关或缓存异常，值得等一下重试。
 */
fun emptyResponseError(detail: String? = null): NetworkError =
    NetworkError(NetworkErrorKind.EMPTY_RESPONSE, detail = detail?.take(MAX_DETAIL_LENGTH))

/**
 * 还原仓库层 legacy 写法的状态码。
 *
 * NetworkRepo.throwRequestException 对没有专属异常的状态码抛
 * IllegalStateException("<code> <原始 message>")，状态码只存在于文案开头；
 * 如果不认这种写法，429 / 503 这类失败会一路退化成通用文案。
 *
 * 只接受「开头三位数字 + 紧跟空白或结束」的形式：正文里出现的数字不算状态码。
 */
private fun Throwable.legacyHttpError(): NetworkError? {
    val text = message?.trim().orEmpty()
    if (text.length < 3) return null
    val code = text.take(3).toIntOrNull() ?: return null
    if (code !in MIN_HTTP_STATUS..MAX_HTTP_STATUS) return null
    if (text.length > 3 && !text[3].isWhitespace()) return null
    return classifyHttpFailure(code, detail = text)
}

private fun Throwable.detailOrNull(): String? = message?.take(MAX_DETAIL_LENGTH)

private fun Throwable.hasMessageContaining(keyword: String): Boolean =
    message?.contains(keyword, ignoreCase = true) == true

private fun String.containsAny(markers: List<String>): Boolean = markers.any { it in this }
