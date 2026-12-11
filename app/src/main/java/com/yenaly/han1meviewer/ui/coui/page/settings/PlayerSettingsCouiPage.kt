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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.SingleChoiceDialog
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
import com.yenaly.han1meviewer.ui.coui.page.settings.component.CouiSettingValueText
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.navigateSettingsDestination
import com.yenaly.han1meviewer.ui.navigation.settings.MpvPlayerSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.PlayerSettingsRoute
import com.yenaly.han1meviewer.ui.navigation.settings.toPrettySensitivityString
import com.yenaly.han1meviewer.ui.player.PlayerDefaults
import com.yenaly.han1meviewer.ui.player.kernel.KernelType
import com.yenaly.han1meviewer.ui.settings.screen.PlayerSettingsUiState

/** 播放器设置页的编辑对话框；同一时刻只会出现一个。 */
private enum class CouiPlayerDialog {
    None,
    Kernel,
    Speed,
    LongPressSpeed,
}

/**
 * 播放器设置（ColorOS 版）。
 *
 * 走 A 路线：本页是「导航行 + 开关行 + 滑块行」的扁平设置列表，COUI 的
 * Group/Item/Switch/Slider 可 1:1 表达；选择项用 COUI [SingleChoiceDialog]。
 * 状态装配与 HyperOS 版一致（同一 AppDataStore + Preferences），保证切换皮肤后
 * 状态不丢失。
 */
@Composable
fun CouiPlayerSettingsScreen(key: PlayerSettingsRoute) {
    val navigator = rememberCouiNavigator()
    val context = LocalContext.current
    val settings by AppDataStore.settings.state.collectAsStateWithLifecycle()
    val state = remember(settings, context) { couiPlayerSettingsState(context) }

    val kernelOptions = remember { KernelType.entries.map { it.name to it.name } }
    val speedOptions = PlayerDefaults.speedStringArray
        .zip(PlayerDefaults.speedArray.map { it.toString() })
    val longPressSpeedOptions = listOf(
        stringResource(R.string.d_speed_times, 1f) to "1",
        stringResource(R.string.d_speed_times, 1.5f) to "1.5",
        stringResource(R.string.d_speed_times, 2f) to "2",
        "${stringResource(R.string.d_speed_times, 2.5f)} (${stringResource(R.string.default_)})" to "2.5",
        stringResource(R.string.d_speed_times, 2.8f) to "2.8",
        stringResource(R.string.d_speed_times, 3f) to "3",
        stringResource(R.string.d_speed_times, 3.2f) to "3.2",
        stringResource(R.string.d_speed_times, 3.5f) to "3.5",
        stringResource(R.string.d_speed_times, 3.8f) to "3.8",
        stringResource(R.string.d_speed_times, 4f) to "4",
    )

    CouiScaffold(
        title = stringResource(R.string.player_settings),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        CouiPlayerSettingsContent(
            state = state,
            kernelOptions = kernelOptions,
            speedOptions = speedOptions,
            longPressSpeedOptions = longPressSpeedOptions,
            onKernelChange = { kernel ->
                AppDataStore.settings.set { it.copy(player = it.player.copy(switchPlayerKernel = kernel)) }
            },
            onShowBottomProgressChange = { enabled ->
                AppDataStore.settings.set { it.copy(player = it.player.copy(showBottomProgress = enabled)) }
            },
            onPlayerSpeedChange = { speed ->
                AppDataStore.settings.set {
                    it.copy(
                        player = it.player.copy(
                            playerSpeed = speed.toFloatOrNull() ?: it.player.playerSpeed,
                        ),
                    )
                }
            },
            onLongPressSpeedChange = { times ->
                AppDataStore.settings.set {
                    it.copy(
                        player = it.player.copy(
                            longPressSpeedTimes = times.toFloatOrNull() ?: it.player.longPressSpeedTimes,
                        ),
                    )
                }
            },
            onSlideSensitivityChange = { sensitivity ->
                AppDataStore.settings.set { it.copy(player = it.player.copy(slideSensitivity = sensitivity)) }
            },
            onOpenMpvSettings = {
                // 与 MainNavHost:329 一致：MPV 设置是二级页面，普通入栈。
                navigator?.navigateSettingsDestination(MpvPlayerSettingsRoute)
            },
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

/** 无状态播放器设置内容：只吃不可变 UiState + 回调。 */
@Composable
fun CouiPlayerSettingsContent(
    state: PlayerSettingsUiState,
    kernelOptions: List<Pair<String, String>>,
    speedOptions: List<Pair<String, String>>,
    longPressSpeedOptions: List<Pair<String, String>>,
    onKernelChange: (String) -> Unit,
    onShowBottomProgressChange: (Boolean) -> Unit,
    onPlayerSpeedChange: (String) -> Unit,
    onLongPressSpeedChange: (String) -> Unit,
    onSlideSensitivityChange: (Int) -> Unit,
    onOpenMpvSettings: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = CouiDimens.PageBottomPadding),
) {
    var dialog by rememberSaveable { mutableIntStateOf(CouiPlayerDialog.None.ordinal) }

    SingleChoiceDialog(
        visible = dialog == CouiPlayerDialog.Kernel.ordinal,
        title = stringResource(R.string.switch_player_kernel),
        items = kernelOptions.map { (label, value) -> CouiSingleChoiceItem(value = value, text = label) },
        selectedValue = state.kernel,
        onItemSelected = {
            dialog = CouiPlayerDialog.None.ordinal
            onKernelChange(it)
        },
        onDismissRequest = { dialog = CouiPlayerDialog.None.ordinal },
    )

    SingleChoiceDialog(
        visible = dialog == CouiPlayerDialog.Speed.ordinal,
        title = stringResource(R.string.default_playback_speed),
        items = speedOptions.map { (label, value) -> CouiSingleChoiceItem(value = value, text = label) },
        selectedValue = state.playerSpeed,
        onItemSelected = {
            dialog = CouiPlayerDialog.None.ordinal
            onPlayerSpeedChange(it)
        },
        onDismissRequest = { dialog = CouiPlayerDialog.None.ordinal },
    )

    SingleChoiceDialog(
        visible = dialog == CouiPlayerDialog.LongPressSpeed.ordinal,
        title = stringResource(R.string.long_press_speed_multiplier),
        items = longPressSpeedOptions.map { (label, value) ->
            CouiSingleChoiceItem(value = value, text = label)
        },
        selectedValue = state.longPressSpeedTimes,
        onItemSelected = {
            dialog = CouiPlayerDialog.None.ordinal
            onLongPressSpeedChange(it)
        },
        onDismissRequest = { dialog = CouiPlayerDialog.None.ordinal },
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        enableItemAnimation = false,
        overscrollEffect = rememberCouiOverscrollEffect(),
    ) {
        item {
            CouiSettingGroup {
                CouiSettingRow(
                    title = stringResource(R.string.switch_player_kernel),
                    trailing = { CouiSettingValueText(state.kernelDisplay) },
                    onClick = { dialog = CouiPlayerDialog.Kernel.ordinal },
                )
                CouiSettingDivider()
                CouiSettingRow(
                    title = stringResource(R.string.mpv_advanced_settings),
                    summary = state.mpvSettingsSummary,
                    // HyperOS 版在非 MPV 内核时禁用该行；COUI Item 的 enabled 不暴露，
                    // 用「不给点击回调」表达不可进入。
                    onClick = if (state.mpvSettingsEnabled) onOpenMpvSettings else null,
                )
                CouiSettingDivider()
                CouiSettingRow(
                    title = stringResource(R.string.show_bottom_progress),
                    trailing = {
                        Switch(
                            checked = state.showBottomProgress,
                            onCheckedChange = onShowBottomProgressChange,
                        )
                    },
                )
                CouiSettingDivider()
                CouiSettingRow(
                    title = stringResource(R.string.default_playback_speed),
                    trailing = { CouiSettingValueText(state.playerSpeedLabel) },
                    onClick = { dialog = CouiPlayerDialog.Speed.ordinal },
                )
                CouiSettingDivider()
                CouiSettingRow(
                    title = stringResource(R.string.long_press_speed_multiplier),
                    trailing = { CouiSettingValueText(state.longPressSpeedTimesLabel) },
                    onClick = { dialog = CouiPlayerDialog.LongPressSpeed.ordinal },
                )
                CouiSettingDivider()
                CouiSettingSliderRow(
                    title = stringResource(R.string.slide_sensitivity),
                    summary = state.slideSensitivitySummary,
                    value = state.slideSensitivity,
                    valueRange = 1..9,
                    onValueChange = onSlideSensitivityChange,
                )
            }
        }
    }
}

/** 状态装配与 HyperOS 版 buildPlayerSettingsUiState 同源（同 Preferences 字段）。 */
private fun couiPlayerSettingsState(context: Context): PlayerSettingsUiState {
    val kernel = Preferences.switchPlayerKernel
    val isMpvPlayer = kernel == KernelType.MpvPlayer.name
    val currentSpeed = Preferences.playerSpeed
    val currentLongPressSpeed = Preferences.longPressSpeedTime
    val speedDisplay = PlayerDefaults.speedStringArray.getOrElse(
        PlayerDefaults.speedArray.indexOfFirst { it == currentSpeed }.takeIf { it >= 0 }
            ?: PlayerDefaults.DEF_SPEED_INDEX,
    ) { PlayerDefaults.speedStringArray[PlayerDefaults.DEF_SPEED_INDEX] }
    return PlayerSettingsUiState(
        kernel = kernel,
        kernelDisplay = kernel,
        mpvSettingsEnabled = isMpvPlayer,
        mpvSettingsSummary = if (isMpvPlayer) {
            context.getString(R.string.mpv_advanced_settings_summary)
        } else {
            context.getString(R.string.mpv_settings_disabled_summary)
        },
        showBottomProgress = Preferences.showBottomProgress,
        playerSpeed = currentSpeed.toString(),
        playerSpeedLabel = speedDisplay,
        longPressSpeedTimes = currentLongPressSpeed.toString(),
        longPressSpeedTimesLabel = context.getString(R.string.d_speed_times, currentLongPressSpeed),
        slideSensitivity = Preferences.slideSensitivity,
        slideSensitivitySummary = toPrettySensitivityString(context, Preferences.slideSensitivity),
    )
}
