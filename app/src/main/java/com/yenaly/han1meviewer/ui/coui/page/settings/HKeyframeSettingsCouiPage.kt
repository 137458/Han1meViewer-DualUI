// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.scroll.rememberCouiOverscrollEffect
import com.itos.coui.switch.Switch
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingDivider
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingGroup
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingRow
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.coui.page.settings.component.CouiSettingSliderRow
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.navigation.navigateSettingsDestination
import com.yenaly.han1meviewer.ui.navigation.settings.HKeyframeSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.HKeyframesRoute
import com.yenaly.han1meviewer.ui.navigation.settings.SharedHKeyframesRoute
import com.yenaly.han1meviewer.ui.navigation.settings.toPrettyCountdownRemindString
import com.yenaly.han1meviewer.ui.settings.screen.HKeyframeSettingsUiState

/**
 * 关键帧设置（ColorOS 版）。
 *
 * 走 A 路线：开关 + 滑块 + 二级入口，结构简单，COUI 可完整表达；分组随开关
 * 联动显示（关闭关键帧后隐藏管理/共享/自定义分组），与 HyperOS 分支一致。
 */
@Composable
fun CouiHKeyframeSettingsScreen(key: HKeyframeSettingsRoute) {
    val navigator = rememberCouiNavigator()
    CouiScaffold(
        title = stringResource(R.string.h_keyframe_settings),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        CouiHKeyframeSettingsPane(
            navigator = navigator,
            // 页面壳的 padding 折进列表 contentPadding，正文才能滚到顶栏下方被顶栏模糊采样。
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + CouiPageDefaults.categoryTopSpacing,
                bottom = padding.calculateBottomPadding() +
                    LocalNavigationSuiteBottomInset.current +
                    CouiDimens.PageBottomPadding,
            ),
        )
    }
}

/** 关键帧设置状态装配面板：供独立路由页、分类页及双栏详情面板共用。 */
@Composable
internal fun CouiHKeyframeSettingsPane(
    navigator: Navigator?,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = CouiDimens.PageBottomPadding),
) {
    val context = LocalContext.current
    val settings by AppDataStore.settings.state.collectAsStateWithLifecycle()
    val state = remember(settings, context) { couiHKeyframeSettingsState(context) }

    CouiHKeyframeSettingsContent(
        state = state,
        onHKeyframesEnableChange = { enabled ->
            AppDataStore.settings.set { it.copy(hKeyframe = it.hKeyframe.copy(enabled = enabled)) }
        },
        onOpenHKeyframeManage = {
            navigator?.navigateSettingsDestination(HKeyframesRoute)
        },
        onSharedHKeyframesEnableChange = { enabled ->
            AppDataStore.settings.set { it.copy(hKeyframe = it.hKeyframe.copy(sharedEnabled = enabled)) }
        },
        onSharedHKeyframesUseFirstChange = { useFirst ->
            AppDataStore.settings.set { it.copy(hKeyframe = it.hKeyframe.copy(sharedUseFirst = useFirst)) }
        },
        onOpenSharedHKeyframeManage = {
            navigator?.navigateSettingsDestination(SharedHKeyframesRoute)
        },
        onShowCommentWhenCountdownChange = { enabled ->
            AppDataStore.settings.set {
                it.copy(hKeyframe = it.hKeyframe.copy(showCommentWhenCountdown = enabled))
            }
        },
        onWhenCountdownRemindChange = { seconds ->
            AppDataStore.settings.set { it.copy(hKeyframe = it.hKeyframe.copy(countdownRemindSec = seconds)) }
        },
        modifier = modifier,
        contentPadding = contentPadding,
    )
}

/** 无状态关键帧设置内容：只吃不可变 UiState + 回调。 */
@Composable
fun CouiHKeyframeSettingsContent(
    state: HKeyframeSettingsUiState,
    onHKeyframesEnableChange: (Boolean) -> Unit,
    onOpenHKeyframeManage: () -> Unit,
    onSharedHKeyframesEnableChange: (Boolean) -> Unit,
    onSharedHKeyframesUseFirstChange: (Boolean) -> Unit,
    onOpenSharedHKeyframeManage: () -> Unit,
    onShowCommentWhenCountdownChange: (Boolean) -> Unit,
    onWhenCountdownRemindChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = CouiDimens.PageBottomPadding),
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        enableItemAnimation = false,
        overscrollEffect = rememberCouiOverscrollEffect(),
    ) {
        item {
            CouiSettingGroup {
                CouiSettingRow(
                    title = stringResource(R.string.h_keyframes_enable),
                    summary = state.hKeyframesSummary,
                    trailing = {
                        Switch(checked = state.hKeyframesEnable, onCheckedChange = onHKeyframesEnableChange)
                    },
                )
            }
        }

        if (state.hKeyframesEnable) {
            item {
                CouiSettingGroup(title = stringResource(R.string.manage)) {
                    CouiSettingRow(
                        title = stringResource(R.string.h_keyframe_manage),
                        onClick = onOpenHKeyframeManage,
                    )
                }
            }
            item {
                CouiSettingGroup(title = stringResource(R.string.shared)) {
                    CouiSettingRow(
                        title = stringResource(R.string.shared_h_keyframes_enable),
                        summary = stringResource(R.string.shared_h_keyframes_enable_tip),
                        trailing = {
                            Switch(
                                checked = state.sharedHKeyframesEnable,
                                onCheckedChange = onSharedHKeyframesEnableChange,
                            )
                        },
                    )
                    if (state.sharedHKeyframesEnable) {
                        CouiSettingDivider()
                        CouiSettingRow(
                            title = stringResource(R.string.shared_h_keyframes_use_first),
                            summary = stringResource(R.string.shared_h_keyframes_use_first_tip),
                            trailing = {
                                Switch(
                                    checked = state.sharedHKeyframesUseFirst,
                                    onCheckedChange = onSharedHKeyframesUseFirstChange,
                                )
                            },
                        )
                        CouiSettingDivider()
                        CouiSettingRow(
                            title = stringResource(R.string.shared_h_keyframe_manage),
                            summary = stringResource(R.string.shared_h_keyframe_manage_tip),
                            onClick = onOpenSharedHKeyframeManage,
                        )
                    }
                }
            }
            item {
                CouiSettingGroup(title = stringResource(R.string.custom)) {
                    CouiSettingRow(
                        title = stringResource(R.string.show_prompt_when_countdown),
                        trailing = {
                            Switch(
                                checked = state.showCommentWhenCountdown,
                                onCheckedChange = onShowCommentWhenCountdownChange,
                            )
                        },
                    )
                    CouiSettingDivider()
                    CouiSettingSliderRow(
                        title = stringResource(R.string.when_countdown_remind),
                        summary = state.whenCountdownRemindSummary,
                        value = state.whenCountdownRemind,
                        valueRange = 5..30,
                        onValueChange = onWhenCountdownRemindChange,
                    )
                }
            }
        }
    }
}

/** 状态装配与 HyperOS 版 buildHKeyframeSettingsUiState 同源。 */
private fun couiHKeyframeSettingsState(context: Context): HKeyframeSettingsUiState =
    HKeyframeSettingsUiState(
        hKeyframesEnable = Preferences.hKeyframesEnable,
        hKeyframesSummary = if (Preferences.hKeyframesEnable) {
            context.getString(R.string.h_keyframes_enable_tip)
        } else {
            context.getString(R.string.h_keyframes_disable_tip)
        },
        sharedHKeyframesEnable = Preferences.sharedHKeyframesEnable,
        sharedHKeyframesUseFirst = Preferences.sharedHKeyframesUseFirst,
        showCommentWhenCountdown = Preferences.showCommentWhenCountdown,
        whenCountdownRemind = Preferences.whenCountdownRemind / 1000,
        whenCountdownRemindSummary = toPrettyCountdownRemindString(
            context,
            Preferences.whenCountdownRemind / 1000,
        ),
    )
