// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.navigation.settings.NetworkSettingsRoute
import com.yenaly.han1meviewer.ui.settings.NetworkSettingsRouteScreen
import com.yenaly.han1meviewer.ui.settings.screen.DelayResultUi
import com.yenaly.han1meviewer.ui.settings.screen.DohTestResultUi
import com.yenaly.han1meviewer.ui.settings.screen.NetworkSettingsScreen
import com.yenaly.han1meviewer.ui.settings.screen.NetworkSettingsUiState

/**
 * 网络设置（ColorOS 版）。
 *
 * 走 B 路线：本页 33KB 无状态内容 + 28KB 状态装配，含域名、代理、DoH、内建 Hosts、
 * 自定义镜像五组表单与四个带进度/取消的测试弹窗（延迟测试、DoH 测试、镜像测试、
 * 自定义 Hosts 编辑）。重写等于重造这些状态机，功能风险远大于视觉收益；
 * 因此只替换外壳（[CouiScaffold]），正文沿用 HyperOS 装配与无状态内容。
 */
@Composable
fun CouiNetworkSettingsScreen(key: NetworkSettingsRoute) {
    val navigator = rememberCouiNavigator()
    CouiScaffold(
        title = stringResource(R.string.network_settings),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        // 正文复用 HyperOS 的网络设置页，滚动节点在它内部且不接受 contentPadding，
        // 这里只能整块让出页面壳的 padding：本页顶栏拿不到正文采样对象属预期。
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            NetworkSettingsRouteScreen()
        }
    }
}

/**
 * 无状态网络设置内容：与本页 Screen 共用同一 [NetworkSettingsScreen]，
 * 供 P4H-1 用同一 [NetworkSettingsUiState] 做 HyperOS/COUI 成对截图。
 */
@Composable
fun CouiNetworkSettingsContent(
    state: NetworkSettingsUiState,
    domainOptions: List<Pair<String, String>>,
    currentHost: String,
    delayResults: List<DelayResultUi>,
    delayTestError: String?,
    isDelayTesting: Boolean,
    proxyType: Int,
    proxyIp: String,
    proxyPort: Int,
    dohEnabled: Boolean,
    dohPreset: String,
    dohCustomUrl: String,
    dohBootstrapIps: String,
    dohTimeoutSeconds: Int,
    dohTestResults: List<DohTestResultUi>,
    isDohTesting: Boolean,
    useCustomMirrorSite: Boolean,
    customMirrorSite: String,
    appendCustomMirrorPath: Boolean,
    customMirrorTestResult: String?,
    isCustomMirrorTesting: Boolean,
    onDomainChange: (String) -> Unit,
    onSaveCustomMirrorSite: (Boolean, String, Boolean) -> Boolean,
    onTestCustomMirrorSite: (String, Boolean) -> Unit,
    useBackupMediaCdn: Boolean,
    onUseBackupMediaCdnChange: (Boolean) -> Unit,
    onUseBuiltInHostsChange: (Boolean) -> Unit,
    onSaveCustomHosts: (String) -> Unit,
    onSaveDohSettings: (Boolean, String, String, String, Int) -> Unit,
    onOpenDelayTest: () -> Unit,
    customHostsData: String,
    onOpenDohTest: () -> Unit,
    onDismissDelayTest: () -> Unit,
    onDismissDohTest: () -> Unit,
    onApplyProxy: (Int, String, Int) -> Boolean,
    onOpenApplyDeepLinks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        NetworkSettingsScreen(
            state = state,
            domainOptions = domainOptions,
            currentHost = currentHost,
            delayResults = delayResults,
            delayTestError = delayTestError,
            isDelayTesting = isDelayTesting,
            proxyType = proxyType,
            proxyIp = proxyIp,
            proxyPort = proxyPort,
            dohEnabled = dohEnabled,
            dohPreset = dohPreset,
            dohCustomUrl = dohCustomUrl,
            dohBootstrapIps = dohBootstrapIps,
            dohTimeoutSeconds = dohTimeoutSeconds,
            dohTestResults = dohTestResults,
            isDohTesting = isDohTesting,
            useCustomMirrorSite = useCustomMirrorSite,
            customMirrorSite = customMirrorSite,
            appendCustomMirrorPath = appendCustomMirrorPath,
            customMirrorTestResult = customMirrorTestResult,
            isCustomMirrorTesting = isCustomMirrorTesting,
            onDomainChange = onDomainChange,
            onSaveCustomMirrorSite = onSaveCustomMirrorSite,
            onTestCustomMirrorSite = onTestCustomMirrorSite,
            useBackupMediaCdn = useBackupMediaCdn,
            onUseBackupMediaCdnChange = onUseBackupMediaCdnChange,
            onUseBuiltInHostsChange = onUseBuiltInHostsChange,
            onSaveCustomHosts = onSaveCustomHosts,
            onSaveDohSettings = onSaveDohSettings,
            onOpenDelayTest = onOpenDelayTest,
            customHostsData = customHostsData,
            onOpenDohTest = onOpenDohTest,
            onDismissDelayTest = onDismissDelayTest,
            onDismissDohTest = onDismissDohTest,
            onApplyProxy = onApplyProxy,
            onOpenApplyDeepLinks = onOpenApplyDeepLinks,
        )
    }
}
