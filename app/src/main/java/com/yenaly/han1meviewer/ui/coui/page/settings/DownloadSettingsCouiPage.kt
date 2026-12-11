// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.scroll.rememberCouiOverscrollEffect
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiErrorState
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingDivider
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingGroup
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingNavigationRow
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingSwitchRow
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.coui.page.settings.component.CouiSettingSliderRow
import com.yenaly.han1meviewer.ui.navigation.settings.DownloadSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.LocalSettingsContentPadding
import com.yenaly.han1meviewer.ui.navigation.settings.rememberSettingsListContentPadding
import com.yenaly.han1meviewer.ui.settings.DownloadSettingsRouteScreen
import com.yenaly.han1meviewer.ui.settings.screen.DownloadSettingsScreen
import com.yenaly.han1meviewer.ui.settings.screen.DownloadSettingsUiState
import com.yenaly.han1meviewer.util.ext.findActivityOrNull

/**
 * 下载设置（ColorOS 版）。
 *
 * 外壳是 [CouiScaffold]，正文由 [DownloadSettingsRouteScreen] 按皮肤分派：ColorOS 落
 * [CouiDownloadSettingsBody]（COUI 行），HyperOS 落原 Miuix 正文。
 * 状态机、SAF 目录选择器、存储权限引导与迁移进度弹窗仍留在 Route 层，本页不复制它们。
 */
@Composable
fun CouiDownloadSettingsScreen(key: DownloadSettingsRoute) {
    val navigator = rememberCouiNavigator()
    val activity = LocalContext.current.findActivityOrNull<MainActivity>()
    CouiScaffold(
        title = stringResource(R.string.download_settings),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        CompositionLocalProvider(LocalSettingsContentPadding provides padding) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (activity == null) {
                    CouiErrorState(message = stringResource(R.string.download_settings_requires_host_activity))
                } else {
                    DownloadSettingsRouteScreen(activity = activity)
                }
            }
        }
    }
}

/**
 * 无状态下载设置内容：与 Screen 共用 [DownloadSettingsScreen]，
 * 供 P4H-1 用同一 [DownloadSettingsUiState] 做 HyperOS/COUI 成对截图。
 */
@Composable
fun CouiDownloadSettingsContent(
    state: DownloadSettingsUiState,
    maxDownloadCountLimit: Int,
    maxDownloadSpeedLimitIndex: Int,
    onOpenDownloadPath: () -> Unit,
    onImportDownloadedFiles: () -> Unit,
    onDownloadCountLimitChange: (Int) -> Unit,
    onDownloadSpeedLimitChange: (Int) -> Unit,
    onDownloadAutoGroupChange: (Boolean) -> Unit,
    onCollapseDownloadedGroupChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        DownloadSettingsScreen(
            state = state,
            maxDownloadCountLimit = maxDownloadCountLimit,
            maxDownloadSpeedLimitIndex = maxDownloadSpeedLimitIndex,
            onOpenDownloadPath = onOpenDownloadPath,
            onImportDownloadedFiles = onImportDownloadedFiles,
            onDownloadCountLimitChange = onDownloadCountLimitChange,
            onDownloadSpeedLimitChange = onDownloadSpeedLimitChange,
            onDownloadAutoGroupChange = onDownloadAutoGroupChange,
            onCollapseDownloadedGroupChange = onCollapseDownloadedGroupChange,
        )
    }
}

/**
 * 下载设置正文（ColorOS 行）。
 *
 * 与 HyperOS 版逐行对应：存储路径 / 导出下载文件 → 并发数 / 限速 / 自动分组 / 折叠已下载分组。
 * 行内容与回调与 DownloadSettingsScreen 完全一致，只把载体换成 COUI 分组与行，
 * 因此两个皮肤下的取值、禁用态与点击目标都相同。
 */
@Composable
fun CouiDownloadSettingsBody(
    state: DownloadSettingsUiState,
    maxDownloadCountLimit: Int,
    maxDownloadSpeedLimitIndex: Int,
    onOpenDownloadPath: () -> Unit,
    onImportDownloadedFiles: () -> Unit,
    onDownloadCountLimitChange: (Int) -> Unit,
    onDownloadSpeedLimitChange: (Int) -> Unit,
    onDownloadAutoGroupChange: (Boolean) -> Unit,
    onCollapseDownloadedGroupChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = rememberSettingsListContentPadding(
        extraTop = CouiPageDefaults.categoryTopSpacing,
        extraBottom = CouiDimens.PageBottomPadding,
    ),
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        enableItemAnimation = false,
        overscrollEffect = rememberCouiOverscrollEffect(),
    ) {
        item {
            CouiSettingGroup {
                CouiSettingNavigationRow(
                    title = stringResource(R.string.download_path),
                    summary = state.downloadPathSummary,
                    onClick = onOpenDownloadPath,
                )
                CouiSettingDivider()
                CouiSettingNavigationRow(
                    title = stringResource(R.string.pref_export_downloads_title),
                    summary = stringResource(R.string.pref_export_downloads_summary),
                    onClick = onImportDownloadedFiles,
                )
            }
        }

        item {
            CouiSettingGroup {
                CouiSettingSliderRow(
                    title = stringResource(R.string.download_count_limit),
                    summary = state.downloadCountLimitSummary,
                    value = state.downloadCountLimit,
                    valueRange = 0..maxDownloadCountLimit,
                    onValueChange = onDownloadCountLimitChange,
                )
                CouiSettingDivider()
                CouiSettingSliderRow(
                    title = stringResource(R.string.download_speed_limit),
                    summary = state.downloadSpeedLimitSummary,
                    value = state.downloadSpeedLimitIndex,
                    valueRange = 0..maxDownloadSpeedLimitIndex,
                    onValueChange = onDownloadSpeedLimitChange,
                )
                CouiSettingDivider()
                CouiSettingSwitchRow(
                    title = stringResource(R.string.download_auto_group),
                    summary = stringResource(R.string.download_auto_group_summary),
                    checked = state.downloadAutoGroup,
                    onCheckedChange = onDownloadAutoGroupChange,
                )
                CouiSettingDivider()
                CouiSettingSwitchRow(
                    title = stringResource(R.string.collapse_downloaded_groups),
                    summary = stringResource(R.string.collapse_downloaded_groups_summary),
                    checked = state.collapseDownloadedGroup,
                    onCheckedChange = onCollapseDownloadedGroupChange,
                )
            }
        }
    }
}
