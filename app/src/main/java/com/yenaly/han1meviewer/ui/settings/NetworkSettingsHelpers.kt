package com.yenaly.han1meviewer.ui.settings

import android.content.Context
import androidx.core.net.toUri
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.Parser
import com.yenaly.han1meviewer.logic.network.DohConfig
import com.yenaly.han1meviewer.logic.network.HProxySelector
import com.yenaly.han1meviewer.logic.network.ServiceCreator
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.logic.prefs.NetworkSettings
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.navigation.settings.buildDomainOptions
import com.yenaly.han1meviewer.ui.settings.screen.NetworkSettingsUiState
import okhttp3.Request

internal enum class DohConflictTarget {
    EnableDoH,
    EnableBuiltInHosts,
}

/**
 * 内建 Hosts / 备用 CDN 开关的重启确认：只有用户确认重启后才把待提交的改动落到设置上。
 *
 * 传 null 表示用户取消了重启，此时必须原样返回，避免出现「设置项显示已开启但实际不生效」（T-e-30）。
 */
internal fun applyPendingNetworkChange(
    current: NetworkSettings,
    transform: ((NetworkSettings) -> NetworkSettings)?,
): NetworkSettings = transform?.invoke(current) ?: current

internal fun saveDohSettings(
    enabled: Boolean,
    preset: String,
    url: String,
    bootstrapIps: String,
    timeoutSeconds: Int,
    transform: (NetworkSettings) -> NetworkSettings = { it },
) {
    AppDataStore.settings.set {
        it.copy(
            network = transform(
                it.network.copy(
                    useDoH = enabled,
                    dohPreset = preset,
                    dohCustomUrl = url,
                    dohBootstrapIps = bootstrapIps,
                    dohTimeoutSeconds = timeoutSeconds.coerceIn(1, 60),
                )
            )
        )
    }
}

internal fun buildNetworkSettingsUiState(context: Context): NetworkSettingsUiState {
    return NetworkSettingsUiState(
        domainName = Preferences.baseUrl,
        domainDisplay = buildDomainOptions(context).firstOrNull { it.second == Preferences.baseUrl }?.first
            ?: Preferences.baseUrl,
        proxySummary = when (Preferences.proxyType) {
            HProxySelector.TYPE_DIRECT -> context.getString(R.string.direct)
            HProxySelector.TYPE_SYSTEM -> context.getString(R.string.system_proxy)
            HProxySelector.TYPE_HTTP -> context.getString(
                R.string.http_proxy,
                Preferences.proxyIp,
                Preferences.proxyPort
            )

            HProxySelector.TYPE_SOCKS -> context.getString(
                R.string.socks_proxy,
                Preferences.proxyIp,
                Preferences.proxyPort
            )

            else -> context.getString(R.string.direct)
        },
        useBuiltInHosts = Preferences.useBuiltInHosts,
        useBackupMediaCdn = Preferences.useBackupMediaCdn,
        useCustomMirrorSite = Preferences.useCustomMirrorSite,
        customMirrorSite = Preferences.customMirrorSite,
        appendCustomMirrorPath = Preferences.appendCustomMirrorPath,
        useDoH = Preferences.useDoH,
        dohSummary = buildDohSummary(context),
        delaySummary = context.getString(R.string.node_latency_sum),
    )
}

internal fun normalizeCustomMirrorSite(url: String): String? {
    val trimmed = url.trim().trimEnd('/')
    val uri = runCatching { trimmed.toUri() }.getOrNull() ?: return null
    if (uri.scheme != "https" || uri.host.isNullOrBlank()) return null
    if (!uri.query.isNullOrBlank() || !uri.fragment.isNullOrBlank()) return null
    return url.trim()
}

internal fun testCustomMirrorSite(context: Context, homeUrl: String, appendPath: Boolean): String {
    return runCatching {
        val request = Request.Builder().url(homeUrl).get().build()
        ServiceCreator.hClient.newCall(request).execute().use { response ->
            val finalUrl = response.request.url.toString()
            val body = response.body.string()
            if (!response.isSuccessful) {
                return context.getString(
                    R.string.custom_mirror_site_test_failed_http,
                    response.code,
                    finalUrl,
                )
            }

            val apiBaseUrl = buildCustomMirrorApiBaseUrl(homeUrl, appendPath)
            val watchTestResult = testCustomMirrorWatchUrl(context, apiBaseUrl)
            when (val parseResult = Parser.homePageVer2(body)) {
                is PageState.Success -> if (watchTestResult == null) {
                    context.getString(
                        R.string.custom_mirror_site_test_success,
                        finalUrl,
                        apiBaseUrl,
                    )
                } else {
                    context.getString(
                        R.string.custom_mirror_site_test_partial_success,
                        finalUrl,
                        apiBaseUrl,
                        watchTestResult,
                    )
                }

                is PageState.Error -> context.getString(
                    R.string.custom_mirror_site_test_parse_failed,
                    finalUrl,
                    parseResult.throwable.message ?: parseResult.throwable::class.java.simpleName,
                )

                PageState.Loading, PageState.NoMoreData, PageState.Empty -> context.getString(
                    R.string.custom_mirror_site_test_parse_failed,
                    finalUrl,
                    context.getString(R.string.loading),
                )
            }
        }
    }.getOrElse { throwable ->
        context.getString(
            R.string.custom_mirror_site_test_failed,
            throwable.message ?: throwable::class.java.simpleName,
        )
    }
}

private fun testCustomMirrorWatchUrl(context: Context, apiBaseUrl: String): String? {
    return runCatching {
        val url = apiBaseUrl + "search"
        val request = Request.Builder().url(url).get().build()
        ServiceCreator.hClient.newCall(request).execute().use { response ->
            if (response.isSuccessful) {
                null
            } else {
                context.getString(
                    R.string.custom_mirror_site_watch_test_failed_http,
                    response.code,
                    response.request.url.toString(),
                )
            }
        }
    }.getOrElse { throwable ->
        context.getString(
            R.string.custom_mirror_site_watch_test_failed,
            throwable.message ?: throwable::class.java.simpleName,
        )
    }
}

private fun buildCustomMirrorApiBaseUrl(homeUrl: String, appendPath: Boolean): String {
    val url = if (appendPath) homeUrl else {
        val uri = homeUrl.toUri()
        "${uri.scheme}://${uri.encodedAuthority}"
    }
    return if (url.endsWith('/')) url else "$url/"
}

private fun buildDohSummary(context: Context): String {
    if (!Preferences.useDoH) return context.getString(R.string.doh_disabled_summary)
    if (Preferences.useBuiltInHosts) return context.getString(R.string.doh_conflict_message)
    val core = if (Preferences.dohPreset == "custom") {
        Preferences.dohCustomUrl.ifBlank { context.getString(R.string.custom) }
    } else {
        DohConfig.selectedPreset().title
    }
    val bootstrap = DohConfig.bootstrapIps().takeIf { it.isNotEmpty() }?.joinToString()
    return if (bootstrap != null) {
        context.getString(R.string.settings_audit_doh_summary_bootstrap, core, bootstrap)
    } else {
        core
    }
}
