// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.coui.component.CouiErrorState
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.navigation.settings.DownloadSettingsRoute
import com.yenaly.han1meviewer.ui.settings.DownloadSettingsRouteScreen
import com.yenaly.han1meviewer.ui.settings.screen.DownloadSettingsScreen
import com.yenaly.han1meviewer.ui.settings.screen.DownloadSettingsUiState
import com.yenaly.han1meviewer.util.ext.findActivityOrNull

/**
 * 下载设置（ColorOS 版）。
 *
 * 走 B 路线：设置项本身只是 6 行，但页面装配含 SAF 目录选择器、存储权限引导、
 * TripleButton 路径弹窗与迁移进度弹窗（14KB 状态机）。A 重写会把「路径迁移」
 * 这条系统集成链路重造一遍，收益只有 6 行控件外观，因此保留 HyperOS 装配，
 * 只换 [CouiScaffold] 外壳。
 */
@Composable
fun CouiDownloadSettingsScreen(key: DownloadSettingsRoute) {
    val navigator = rememberCouiNavigator()
    val activity = LocalContext.current.findActivityOrNull<MainActivity>()
    CouiScaffold(
        title = stringResource(R.string.download_settings),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        // 正文复用 HyperOS 的下载设置页，滚动节点在它内部且不接受 contentPadding，
        // 这里只能整块让出页面壳的 padding：本页顶栏拿不到正文采样对象属预期。
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (activity == null) {
                CouiErrorState(message = stringResource(R.string.download_settings_requires_host_activity))
            } else {
                DownloadSettingsRouteScreen(activity = activity)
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
    onRestoreDefaultPath: () -> Unit,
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
            onRestoreDefaultPath = onRestoreDefaultPath,
            onImportDownloadedFiles = onImportDownloadedFiles,
            onDownloadCountLimitChange = onDownloadCountLimitChange,
            onDownloadSpeedLimitChange = onDownloadSpeedLimitChange,
            onDownloadAutoGroupChange = onDownloadAutoGroupChange,
            onCollapseDownloadedGroupChange = onCollapseDownloadedGroupChange,
        )
    }
}
