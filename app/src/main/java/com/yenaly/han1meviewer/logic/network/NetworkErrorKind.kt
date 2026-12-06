// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.logic.network

import androidx.annotation.StringRes
import com.yenaly.han1meviewer.R

/**
 * 网络失败后建议用户采取的动作。
 *
 * 文案里本来就写着「请检查网络后重试」这类话，但那是给人读的；页面还需要知道
 * **该不该露重试按钮、该用哪种强调色**，所以把建议结构化成枚举，避免 UI 去解析
 * 文案或再写一份异常类型判断。
 */
enum class NetworkErrorAdvice {
    /** 抖动类故障，直接再点一次就有机会成功。 */
    RETRY,

    /** 当前网络/线路走不通，先换网络（或换代理、换备用域名）再试。 */
    SWITCH_NETWORK,

    /** 站点侧临时拒绝或限流，等一段时间再试才有意义。 */
    WAIT,

    /** 用户重试也解决不了，需要反馈给开发者（内容已不存在、页面结构解析失败）。 */
    FEEDBACK,
}

/**
 * 网络失败的稳定分类。
 *
 * 之前各页面对失败的判断分散在三处：有的按异常类型 is XxxException，有的直接对
 * message 做 contains("403") 这类字符串匹配，还有的在仓库层就把异常换成了带本地化
 * 文案的实例。换一种异常层级或换一句服务端话术就会漏判。
 *
 * 这里的约定是：**类型只描述发生了什么**，用户看到的句子由 [messageRes] 指向既有
 * string 资源（繁简与英日都已有对应条目，因此不新增资源键），下一步动作由 [advice]
 * 描述。UI 只按 kind 分支，不再碰异常类。
 *
 * @property messageRes 用户可读文案，values / values-zh-rCN / values-en / values-ja 齐备
 * @property advice 可操作建议
 */
enum class NetworkErrorKind(
    @StringRes val messageRes: Int,
    val advice: NetworkErrorAdvice,
) {
    /** 域名解析失败（UnknownHostException、DoH 解析不到地址）。 */
    DNS(R.string.home_error_dns, NetworkErrorAdvice.SWITCH_NETWORK),

    /** 连接/读取超时（SocketTimeoutException、okhttp 的 InterruptedIOException）。 */
    TIMEOUT(R.string.home_error_timeout, NetworkErrorAdvice.RETRY),

    /** TLS 握手或证书校验失败（SSLException 家族）。 */
    TLS(R.string.home_error_ssl, NetworkErrorAdvice.SWITCH_NETWORK),

    /** 连不上目标（ConnectException、NoRouteToHostException）。 */
    CONNECT(R.string.home_error_connect, NetworkErrorAdvice.SWITCH_NETWORK),

    /** 连接被对端重置（SocketException 且带 reset 语义）。 */
    CONNECTION_RESET(R.string.home_error_connection_reset, NetworkErrorAdvice.RETRY),

    /** 其它 IO 中断：套接字被关、响应读到一半就结束、broken pipe 等。 */
    IO(R.string.home_error_connection_interrupted, NetworkErrorAdvice.RETRY),

    /** 403 且命中 Cloudflare 的 IP 封禁页特征。 */
    IP_BLOCKED(R.string.cloudflare_ip_block_warning, NetworkErrorAdvice.SWITCH_NETWORK),

    /** 403 且命中 Cloudflare 人机校验页特征。 */
    CLOUDFLARE(R.string.cloudflare_network_mismatch, NetworkErrorAdvice.WAIT),

    /** 403 但没有 Cloudflare 特征：站点拒绝了本次访问。 */
    FORBIDDEN(R.string.home_error_forbidden, NetworkErrorAdvice.WAIT),

    /**
     * 429 限流。
     *
     * 目前没有通用的限流文案（update_error_rate_limited 是 GitHub 更新模块专用话术），
     * 先复用「服务器暂时不可用，请稍后再试」并给出 WAIT 建议。
     */
    RATE_LIMITED(R.string.home_error_server_unavailable, NetworkErrorAdvice.WAIT),

    /** 404 / 410：内容不存在或已下架。 */
    NOT_FOUND(R.string.home_error_not_found, NetworkErrorAdvice.FEEDBACK),

    /** 5xx：站点侧故障或缺内容（本站 500 常见于影片不可见）。 */
    SERVER(R.string.home_error_server_unavailable, NetworkErrorAdvice.RETRY),

    /** HTML/JSON 解析失败，说明站点结构变了而不是网络坏了。 */
    PARSE(R.string.parse_error_msg, NetworkErrorAdvice.FEEDBACK),

    /** 2xx 但响应体为空：网关或缓存异常，等一会儿重试。 */
    EMPTY_RESPONSE(R.string.home_error_server_unavailable, NetworkErrorAdvice.RETRY),

    /** 未归类，回退到通用文案。 */
    UNKNOWN(R.string.home_error_generic, NetworkErrorAdvice.RETRY),
    ;

    /**
     * 是否值得让用户再点一次重试。
     *
     * 只有 [NetworkErrorAdvice.FEEDBACK]（内容不存在、结构解析失败）重试没有意义，
     * 其余情况要么立刻能好，要么换网络/等一会儿之后能好。
     */
    val isRetryable: Boolean get() = advice != NetworkErrorAdvice.FEEDBACK
}

/**
 * 一次网络失败的判定结果：分类 + 可选的 HTTP 状态码 + 诊断细节。
 *
 * 携带 [detail] 是为了让日志与崩溃上报拿到原始 message（例如
 * HTTP 503 Service Unavailable），而展示给用户的一律是 [messageRes] 指向的文案。
 */
data class NetworkError(
    val kind: NetworkErrorKind,
    /** 走到 HTTP 层时保留状态码；纯网络故障为 null。 */
    val statusCode: Int? = null,
    /** 原始错误信息，仅用于日志排查，不做展示。 */
    val detail: String? = null,
) {
    /** 用户可读文案的资源 ID。 */
    @get:StringRes
    val messageRes: Int get() = kind.messageRes

    /** 建议的下一步动作。 */
    val advice: NetworkErrorAdvice get() = kind.advice

    /** 是否值得重试。 */
    val isRetryable: Boolean get() = kind.isRetryable
}
