// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.itos.coui.layout.CouiPageDefaults
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingDivider
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingGroup
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingNavigationRow
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingSwitchRow
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.navigation.settings.LocalSettingsContentPadding
import com.yenaly.han1meviewer.ui.navigation.settings.NetworkSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.rememberSettingsListContentPadding
import com.yenaly.han1meviewer.ui.settings.NetworkSettingsRouteScreen
import com.yenaly.han1meviewer.ui.settings.screen.CustomHostsDialog
import com.yenaly.han1meviewer.ui.settings.screen.CustomMirrorSiteDialog
import com.yenaly.han1meviewer.ui.settings.screen.DelayResultUi
import com.yenaly.han1meviewer.ui.settings.screen.DelayTestDialog
import com.yenaly.han1meviewer.ui.settings.screen.DohDialog
import com.yenaly.han1meviewer.ui.settings.screen.DohTestDialog
import com.yenaly.han1meviewer.ui.settings.screen.DohTestResultUi
import com.yenaly.han1meviewer.ui.settings.screen.NetworkChoiceDialog
import com.yenaly.han1meviewer.ui.settings.screen.NetworkEditDialog
import com.yenaly.han1meviewer.ui.settings.screen.NetworkSettingsScreen
import com.yenaly.han1meviewer.ui.settings.screen.NetworkSettingsUiState
import com.yenaly.han1meviewer.ui.settings.screen.ProxyDialog

/**
 * 网络设置（ColorOS 版）。
 *
 * 外壳是 [CouiScaffold]；正文由 [NetworkSettingsRouteScreen] 按皮肤分派：ColorOS 落
 * [CouiNetworkSettingsBody]（COUI 行），HyperOS 落原 Miuix 正文。
 * 域名、代理、DoH、内建 Hosts、自定义镜像五组表单的状态机与四个测试弹窗留在 Route 层，
 * 正文只负责把这些状态渲染成行，因此两个皮肤的取值与校验完全一致。
 */
@Composable
fun CouiNetworkSettingsScreen(key: NetworkSettingsRoute) {
    val navigator = rememberCouiNavigator()
    CouiScaffold(
        title = stringResource(R.string.network_settings),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        CompositionLocalProvider(LocalSettingsContentPadding provides padding) {
            Box(modifier = Modifier.fillMaxSize()) {
                NetworkSettingsRouteScreen()
            }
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

/**
 * 网络设置正文（ColorOS 行）。
 *
 * 分组与 HyperOS 版一一对应：连接项 → 内建 DNS → 调试。
 * 编辑类弹窗直接复用 ui/settings/screen 的 internal 对话框（域名 / 自定义镜像 / 代理 /
 * 自定义 Hosts / DoH / 延迟测试 / DoH 测试）：它们的字段校验、失败回填与取消语义
 * 与行回调强耦合，重写等于重造这批状态机。
 */
@Composable
fun CouiNetworkSettingsBody(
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
    contentPadding: PaddingValues = PaddingValues(bottom = CouiDimens.Space24),
) {
    // 编辑类弹窗互斥，用一个可随配置变更保存的 sealed 状态代替一组布尔（与 HyperOS 版同规则）。
    var dialog by rememberSaveable { mutableStateOf<NetworkEditDialog?>(null) }

    if (dialog == NetworkEditDialog.Domain) {
        NetworkChoiceDialog(
            title = stringResource(R.string.domain_name),
            selectedValue = state.domainName,
            options = domainOptions,
            onDismiss = { dialog = null },
            onSelect = {
                dialog = null
                onDomainChange(it)
            },
        )
    }

    if (dialog == NetworkEditDialog.Proxy) {
        ProxyDialog(
            initialType = proxyType,
            initialIp = proxyIp,
            initialPort = proxyPort,
            onDismiss = { dialog = null },
            onConfirm = { type, ip, port ->
                // 校验通过后再关弹窗，失败时用户不必重填（T-e-32）
                if (onApplyProxy(type, ip, port)) dialog = null
            },
        )
    }

    if (dialog == NetworkEditDialog.Doh) {
        DohDialog(
            enabled = dohEnabled,
            preset = dohPreset,
            customUrl = dohCustomUrl,
            bootstrapIps = dohBootstrapIps,
            timeoutSeconds = dohTimeoutSeconds,
            onDismiss = { dialog = null },
            onConfirm = { enabled, preset, url, bootstrapIps, timeout ->
                dialog = null
                onSaveDohSettings(enabled, preset, url, bootstrapIps, timeout)
            },
        )
    }

    if (dialog == NetworkEditDialog.CustomHosts) {
        CustomHostsDialog(
            currentData = customHostsData,
            onDismiss = { dialog = null },
            onConfirm = { data ->
                dialog = null
                onSaveCustomHosts(data)
            },
        )
    }

    if (dialog == NetworkEditDialog.CustomMirrorSite) {
        CustomMirrorSiteDialog(
            enabled = useCustomMirrorSite,
            currentUrl = customMirrorSite,
            appendPath = appendCustomMirrorPath,
            testResult = customMirrorTestResult,
            isTesting = isCustomMirrorTesting,
            onDismiss = { dialog = null },
            onConfirm = { enabled, url, appendPath ->
                if (onSaveCustomMirrorSite(enabled, url, appendPath)) dialog = null
            },
            onTest = onTestCustomMirrorSite,
        )
    }

    if (isDelayTesting) {
        DelayTestDialog(
            currentHost = currentHost,
            results = delayResults,
            errorMessage = delayTestError,
            onDismiss = onDismissDelayTest,
        )
    }

    if (isDohTesting) {
        DohTestDialog(
            currentHost = currentHost,
            results = dohTestResults,
            onDismiss = onDismissDohTest,
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = rememberSettingsListContentPadding(
            extraTop = CouiPageDefaults.categoryTopSpacing,
            extraBottom = CouiDimens.PageBottomPadding,
        ),
        enableItemAnimation = false,
    ) {
        item {
            CouiSettingGroup {
                CouiSettingNavigationRow(
                    title = stringResource(R.string.domain_name),
                    valueText = state.domainDisplay,
                    onClick = { dialog = NetworkEditDialog.Domain },
                )
                CouiSettingDivider()
                CouiSettingNavigationRow(
                    title = stringResource(R.string.custom_mirror_site),
                    summary = if (useCustomMirrorSite && customMirrorSite.isNotBlank()) {
                        customMirrorSite
                    } else {
                        stringResource(R.string.custom_mirror_site_hint)
                    },
                    onClick = { dialog = NetworkEditDialog.CustomMirrorSite },
                )
                CouiSettingDivider()
                CouiSettingNavigationRow(
                    title = stringResource(R.string.proxy),
                    summary = state.proxySummary,
                    onClick = { dialog = NetworkEditDialog.Proxy },
                )
                CouiSettingDivider()
                CouiSettingSwitchRow(
                    title = stringResource(R.string.use_backup_media_cdn),
                    summary = stringResource(R.string.use_backup_media_cdn_summary),
                    checked = useBackupMediaCdn,
                    onCheckedChange = onUseBackupMediaCdnChange,
                )
            }
        }

        item {
            CouiSettingGroup(title = stringResource(R.string.builtin_dns)) {
                CouiSettingSwitchRow(
                    title = stringResource(R.string.use_built_in_hosts),
                    summary = stringResource(R.string.use_built_in_hosts_summary),
                    checked = state.useBuiltInHosts,
                    onCheckedChange = onUseBuiltInHostsChange,
                )
                CouiSettingDivider()
                CouiSettingNavigationRow(
                    title = stringResource(R.string.custom_hosts),
                    summary = if (customHostsData.isBlank()) {
                        stringResource(R.string.custom_hosts_empty_summary)
                    } else {
                        customHostsData.take(60)
                    },
                    onClick = { dialog = NetworkEditDialog.CustomHosts },
                )
                CouiSettingDivider()
                CouiSettingNavigationRow(
                    title = stringResource(R.string.use_doh),
                    summary = state.dohSummary,
                    onClick = { dialog = NetworkEditDialog.Doh },
                )
            }
        }

        item {
            CouiSettingGroup(title = stringResource(R.string.debug)) {
                CouiSettingNavigationRow(
                    title = stringResource(R.string.view_node_latency),
                    summary = state.delaySummary,
                    onClick = onOpenDelayTest,
                )
                CouiSettingDivider()
                CouiSettingNavigationRow(
                    title = stringResource(R.string.test_doh),
                    summary = stringResource(R.string.test_doh_summary),
                    onClick = onOpenDohTest,
                )
                CouiSettingDivider()
                CouiSettingNavigationRow(
                    title = stringResource(R.string.apply_deep_links),
                    summary = stringResource(R.string.apply_deep_links_summary),
                    onClick = onOpenApplyDeepLinks,
                )
            }
        }
    }
}
