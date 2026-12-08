package com.yenaly.han1meviewer.ui.settings

import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.network.HDns
import com.yenaly.han1meviewer.logic.network.HProxySelector
import com.yenaly.han1meviewer.logic.network.HanimeNetwork
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.navigation.settings.buildDomainOptions
import com.yenaly.han1meviewer.ui.settings.screen.DelayResultUi
import com.yenaly.han1meviewer.ui.settings.screen.DohTestResultUi
import com.yenaly.han1meviewer.ui.settings.screen.NetworkSettingsScreen
import com.yenaly.han1meviewer.util.ext.applicationContext
import java.net.InetAddress
import java.util.concurrent.Executors

@Composable
fun NetworkSettingsRouteScreen() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val settings by AppDataStore.settings.state.collectAsStateWithLifecycle()
    var currentHost by remember { mutableStateOf(Preferences.baseUrl) }
    var isDelayTesting by remember { mutableStateOf(false) }
    var isDohTesting by remember { mutableStateOf(false) }
    var isCustomMirrorTesting by remember { mutableStateOf(false) }
    var customMirrorTestResult by remember { mutableStateOf<String?>(null) }
    // 本页所有对话框互斥，用一个 sealed 状态代替一组布尔
    var dialog by remember { mutableStateOf<NetworkDialog?>(null) }
    var pendingDomainValue by remember { mutableStateOf("") }
    var pendingUseCustomMirrorSite by remember { mutableStateOf(Preferences.useCustomMirrorSite) }
    var pendingCustomMirrorSite by remember { mutableStateOf(Preferences.customMirrorSite) }
    var pendingAppendCustomMirrorPath by remember { mutableStateOf(Preferences.appendCustomMirrorPath) }
    var pendingDohConflictTarget by remember { mutableStateOf(DohConflictTarget.EnableDoH) }
    var pendingDohEnabled by remember { mutableStateOf(Preferences.useDoH) }
    var pendingDohPreset by remember { mutableStateOf(Preferences.dohPreset) }
    var pendingDohCustomUrl by remember { mutableStateOf(Preferences.dohCustomUrl) }
    var pendingDohBootstrapIps by remember { mutableStateOf(Preferences.dohBootstrapIps) }
    var pendingDohTimeoutSeconds by remember { mutableIntStateOf(Preferences.dohTimeoutSeconds) }
    val delayResults = remember { mutableStateListOf<DelayResultUi>() }
    val dohTestResults = remember { mutableStateListOf<DohTestResultUi>() }
    val delayHandler = remember { Handler(Looper.getMainLooper()) }
    val dohHandler = remember { Handler(Looper.getMainLooper()) }
    val executor = remember { Executors.newCachedThreadPool() }
    val uiState = remember(settings, context) { buildNetworkSettingsUiState(context) }
    val networkTimeoutText = stringResource(R.string.network_timeout_text)
    val invalidIpOrPort = stringResource(R.string.invalid_ip_or_port)
    val customMirrorSiteInvalid = stringResource(R.string.custom_mirror_site_invalid)
    val customMirrorSiteTesting = stringResource(R.string.custom_mirror_site_testing)
    fun stopDelayTest() {
        isDelayTesting = false
        delayHandler.removeCallbacksAndMessages(null)
    }

    fun stopDohTest() {
        isDohTesting = false
        dohHandler.removeCallbacksAndMessages(null)
    }

    fun measureDelay(ip: String): Int {
        return try {
            val start = System.currentTimeMillis()
            val address = InetAddress.getByName(ip)
            val reachable = address.isReachable(2000)
            if (reachable) (System.currentTimeMillis() - start).toInt() else -1
        } catch (_: Exception) {
            -1
        }
    }

    fun testIp(ip: String) {
        if (!isDelayTesting) return
        executor.execute {
            val delay = measureDelay(ip)
            delayHandler.post {
                val index = delayResults.indexOfFirst { it.ip == ip }
                if (index >= 0) {
                    delayResults[index] = DelayResultUi(ip, delay)
                }
            }
        }
    }

    fun scheduleNextTest(ipList: List<String>) {
        if (!isDelayTesting) return
        ipList.forEach(::testIp)
        delayHandler.postDelayed({ scheduleNextTest(ipList) }, 2000)
    }

    fun runDohTest() {
        if (isDohTesting) return
        val host = Preferences.baseUrl.toUri().host ?: applicationContext.getString(R.string.unknow)
        currentHost = Preferences.baseUrl
        dohTestResults.clear()
        isDohTesting = true
        executor.execute {
            val start = System.currentTimeMillis()
            val result = runCatching { HDns().lookupByDoHOnly(host) }
            val delay = (System.currentTimeMillis() - start).toInt()
            dohHandler.post {
                dohTestResults.clear()
                result.onSuccess { list ->
                    dohTestResults.add(
                        DohTestResultUi(
                            host = host,
                            ips = list.mapNotNull { it.hostAddress }.distinct(),
                            delay = delay,
                            message = "",
                        )
                    )
                }.onFailure { throwable ->
                    Log.w("DOH_TEST", "lookup failed for $host: ${throwable.message}")
                    dohTestResults.add(
                        DohTestResultUi(
                            host = host,
                            ips = emptyList(),
                            delay = -1,
                            message = throwable.message?.ifBlank { networkTimeoutText }
                                ?: networkTimeoutText,
                        )
                    )
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopDelayTest()
            stopDohTest()
            executor.shutdownNow()
        }
    }

    NetworkSettingsScreen(
        state = uiState,
        domainOptions = buildDomainOptions(context),
        currentHost = currentHost,
        delayResults = delayResults,
        dohTestResults = dohTestResults,
        isDelayTesting = isDelayTesting,
        isDohTesting = isDohTesting,
        proxyType = Preferences.proxyType,
        proxyIp = Preferences.proxyIp,
        proxyPort = Preferences.proxyPort,
        dohEnabled = Preferences.useDoH,
        dohPreset = Preferences.dohPreset,
        dohCustomUrl = Preferences.dohCustomUrl,
        dohBootstrapIps = Preferences.dohBootstrapIps,
        dohTimeoutSeconds = Preferences.dohTimeoutSeconds,
        useCustomMirrorSite = Preferences.useCustomMirrorSite,
        customMirrorSite = Preferences.customMirrorSite,
        appendCustomMirrorPath = Preferences.appendCustomMirrorPath,
        customMirrorTestResult = customMirrorTestResult,
        isCustomMirrorTesting = isCustomMirrorTesting,
        onDomainChange = { newValue ->
            val origin = Preferences.baseUrl
            if (newValue != origin) {
                pendingDomainValue = newValue
                pendingUseCustomMirrorSite = false
                pendingCustomMirrorSite = Preferences.customMirrorSite
                pendingAppendCustomMirrorPath = Preferences.appendCustomMirrorPath
                dialog = NetworkDialog.DomainRestart
            }
        },
        onSaveCustomMirrorSite = { enabled, url, appendPath ->
            val normalizedUrl = normalizeCustomMirrorSite(url)
            if (enabled && normalizedUrl == null) {
                dialog = NetworkDialog.CustomMirrorValidation
                return@NetworkSettingsScreen
            }
            val customMirrorSite = normalizedUrl.orEmpty()
            if (enabled != Preferences.useCustomMirrorSite ||
                customMirrorSite != Preferences.customMirrorSite ||
                appendPath != Preferences.appendCustomMirrorPath
            ) {
                pendingUseCustomMirrorSite = enabled
                pendingCustomMirrorSite = customMirrorSite
                pendingAppendCustomMirrorPath = appendPath
                if (enabled) {
                    dialog = NetworkDialog.CustomMirrorWarning
                } else {
                    dialog = NetworkDialog.DomainRestart
                }
            }
        },
        onTestCustomMirrorSite = { url, appendPath ->
            val normalizedUrl = normalizeCustomMirrorSite(url)
            if (normalizedUrl == null) {
                customMirrorTestResult = customMirrorSiteInvalid
                return@NetworkSettingsScreen
            }
            if (isCustomMirrorTesting) return@NetworkSettingsScreen
            isCustomMirrorTesting = true
            customMirrorTestResult = customMirrorSiteTesting
            executor.execute {
                val result = testCustomMirrorSite(context, normalizedUrl, appendPath)
                Handler(Looper.getMainLooper()).post {
                    customMirrorTestResult = result
                    isCustomMirrorTesting = false
                }
            }
        },
        useBackupMediaCdn = Preferences.useBackupMediaCdn,
        onUseBackupMediaCdnChange = { value ->
            AppDataStore.settings.set { it.copy(network = it.network.copy(useBackupMediaCdn = value)) }
            dialog = NetworkDialog.HostsRestart
        },
        onUseBuiltInHostsChange = { value ->
            if (value && Preferences.useDoH) {
                dialog = NetworkDialog.DohConflict
                pendingDohConflictTarget = DohConflictTarget.EnableBuiltInHosts
                return@NetworkSettingsScreen
            }
            AppDataStore.settings.set { it.copy(network = it.network.copy(useBuiltInHosts = value)) }
            dialog = NetworkDialog.HostsRestart
        },
        onSaveCustomHosts = { data ->
            val errors = HDns.validateCustomHosts(data)
            if (errors.isNotEmpty()) {
                dialog = NetworkDialog.CustomHostsValidation(errors)
                return@NetworkSettingsScreen
            }
            AppDataStore.settings.set { it.copy(network = it.network.copy(customHostsData = data)) }
            if (Preferences.useBuiltInHosts) {
                HanimeNetwork.rebuildNetwork()
            }
        },
        customHostsData = Preferences.customHostsData,
        onSaveDohSettings = { enabled, preset, url, bootstrapIps, timeoutSeconds ->
            pendingDohEnabled = enabled
            pendingDohPreset = preset
            pendingDohCustomUrl = url
            pendingDohBootstrapIps = bootstrapIps
            pendingDohTimeoutSeconds = timeoutSeconds
            if (enabled && Preferences.useBuiltInHosts) {
                dialog = NetworkDialog.DohConflict
                pendingDohConflictTarget = DohConflictTarget.EnableDoH
                return@NetworkSettingsScreen
            }
            saveDohSettings(enabled, preset, url, bootstrapIps, timeoutSeconds)
            currentHost = Preferences.baseUrl
            HanimeNetwork.rebuildNetwork()
        },
        onOpenDelayTest = {
            val host =
                Preferences.baseUrl.toUri().host ?: applicationContext.getString(R.string.unknow)
            currentHost = Preferences.baseUrl
            delayResults.clear()
            isDelayTesting = true
            executor.execute {
                val ipList = HDns().getCDNList(host)
                Handler(Looper.getMainLooper()).post {
                    Log.i("delayTest", ipList.toString())
                    delayResults.clear()
                    delayResults.addAll(ipList.map { DelayResultUi(it, -1) })
                    scheduleNextTest(ipList)
                }
            }
        },
        onOpenDohTest = { runDohTest() },
        onDismissDelayTest = { stopDelayTest() },
        onDismissDohTest = { stopDohTest() },
        onApplyProxy = { type, ip, port ->
            val valid = when (type) {
                HProxySelector.TYPE_DIRECT, HProxySelector.TYPE_SYSTEM -> true
                HProxySelector.TYPE_HTTP, HProxySelector.TYPE_SOCKS -> HProxySelector.validateIp(ip) && HProxySelector.validatePort(
                    port
                )

                else -> false
            }
            if (!valid) {
                GlobalToasts.show(invalidIpOrPort, level = GlobalToasts.ToastLevel.WARNING)
                return@NetworkSettingsScreen
            }
            if (type == HProxySelector.TYPE_SOCKS) {
                dialog = NetworkDialog.Socks5Warning
            }
            AppDataStore.settings.set {
                it.copy(
                    network = it.network.copy(
                        proxyType = type,
                        proxyIp = ip,
                        proxyPort = port,
                    )
                )
            }
            HProxySelector.rebuildNetwork()
            HanimeNetwork.rebuildNetwork()
        },
        onOpenApplyDeepLinks = { dialog = NetworkDialog.ApplyDeepLinks },
    )

    NetworkSettingsDialogs(
        dialog = dialog,
        onDialogChange = { dialog = it },
        context = context,
        coroutineScope = coroutineScope,
        pendingDomainValue = pendingDomainValue,
        pendingUseCustomMirrorSite = pendingUseCustomMirrorSite,
        pendingCustomMirrorSite = pendingCustomMirrorSite,
        pendingAppendCustomMirrorPath = pendingAppendCustomMirrorPath,
        onResetPendingDomain = {
            pendingDomainValue = ""
            pendingUseCustomMirrorSite = Preferences.useCustomMirrorSite
            pendingCustomMirrorSite = Preferences.customMirrorSite
            pendingAppendCustomMirrorPath = Preferences.appendCustomMirrorPath
            dialog = null
        },
        onResetPendingMirror = {
            pendingUseCustomMirrorSite = Preferences.useCustomMirrorSite
            pendingCustomMirrorSite = Preferences.customMirrorSite
            pendingAppendCustomMirrorPath = Preferences.appendCustomMirrorPath
            dialog = null
        },
        dohConflictTarget = pendingDohConflictTarget,
        pendingDohEnabled = pendingDohEnabled,
        pendingDohPreset = pendingDohPreset,
        pendingDohCustomUrl = pendingDohCustomUrl,
        pendingDohBootstrapIps = pendingDohBootstrapIps,
        pendingDohTimeoutSeconds = pendingDohTimeoutSeconds,
    )
}
