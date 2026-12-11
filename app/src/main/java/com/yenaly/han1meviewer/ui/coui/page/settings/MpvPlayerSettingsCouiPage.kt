// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.InputDialog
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
import com.yenaly.han1meviewer.ui.navigation.settings.MpvPlayerSettingsRoute
import com.yenaly.han1meviewer.ui.settings.screen.MpvPlayerSettingsUiState

/** MPV 设置页的对话框；同一时刻只会出现一个。 */
private enum class CouiMpvDialog {
    None,
    Profile,
    Hwdec,
    CustomParams,
}

/**
 * MPV 播放器设置（ColorOS 版）。
 *
 * 走 A 路线：开关/滑块/选择项与 COUI 控件一一对应；自定义参数弹窗用 COUI
 * [InputDialog] 替换 HyperOS 的单字段输入弹窗，行为（确认写回 / 取消丢弃）不变。
 */
@Composable
fun CouiMpvPlayerSettingsScreen(key: MpvPlayerSettingsRoute) {
    val navigator = rememberCouiNavigator()
    val context = LocalContext.current
    val settings by AppDataStore.settings.state.collectAsStateWithLifecycle()
    val state = remember(settings, context) { couiMpvPlayerSettingsState(context) }

    val profileOptions = listOf(
        stringResource(R.string.profile_fast) to "fast",
        stringResource(R.string.profile_gpu_hq) to "gpu-hq",
    )
    val hwdecOptions = listOf(
        stringResource(R.string.decoding_auto) to "Auto",
        stringResource(R.string.decoding_hw) to "HW",
        stringResource(R.string.decoding_hw_plus) to "HW+",
        stringResource(R.string.decoding_vulkan_copy) to "Vulkan",
        stringResource(R.string.decoding_vulkan) to "Vulkan+",
        stringResource(R.string.decoding_sw) to "SW",
    )

    CouiScaffold(
        title = stringResource(R.string.mpv_advanced_settings),
        onBack = { navigator.couiGoBack() },
    ) { padding ->
        CouiMpvPlayerSettingsContent(
            state = state,
            profileOptions = profileOptions,
            hwdecOptions = hwdecOptions,
            onProfileChange = { profile ->
                AppDataStore.settings.set { it.copy(mpv = it.mpv.copy(profile = profile)) }
            },
            onEnableGpuNextRendererChange = { enabled ->
                AppDataStore.settings.set { it.copy(mpv = it.mpv.copy(gpuNextRenderer = enabled)) }
            },
            onInterpolationChange = { enabled ->
                AppDataStore.settings.set { it.copy(mpv = it.mpv.copy(interpolation = enabled)) }
            },
            onDebandChange = { enabled ->
                AppDataStore.settings.set { it.copy(mpv = it.mpv.copy(deband = enabled)) }
            },
            onFramedropChange = { enabled ->
                AppDataStore.settings.set { it.copy(mpv = it.mpv.copy(framedrop = enabled)) }
            },
            onHwdecChange = { hwdec ->
                AppDataStore.settings.set { it.copy(mpv = it.mpv.copy(hwdec = hwdec)) }
            },
            onCacheSecsChange = { secs ->
                AppDataStore.settings.set { it.copy(mpv = it.mpv.copy(cacheSecs = secs)) }
            },
            onTlsVerifyChange = { enabled ->
                AppDataStore.settings.set { it.copy(mpv = it.mpv.copy(tlsVerify = enabled)) }
            },
            onNetworkTimeoutChange = { timeout ->
                AppDataStore.settings.set { it.copy(mpv = it.mpv.copy(networkTimeout = timeout)) }
            },
            onCustomParamsChange = { params ->
                AppDataStore.settings.set { it.copy(mpv = it.mpv.copy(customParams = params)) }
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

/** 无状态 MPV 设置内容：只吃不可变 UiState + 回调。 */
@Composable
fun CouiMpvPlayerSettingsContent(
    state: MpvPlayerSettingsUiState,
    profileOptions: List<Pair<String, String>>,
    hwdecOptions: List<Pair<String, String>>,
    onProfileChange: (String) -> Unit,
    onEnableGpuNextRendererChange: (Boolean) -> Unit,
    onInterpolationChange: (Boolean) -> Unit,
    onDebandChange: (Boolean) -> Unit,
    onFramedropChange: (Boolean) -> Unit,
    onHwdecChange: (String) -> Unit,
    onCacheSecsChange: (Int) -> Unit,
    onTlsVerifyChange: (Boolean) -> Unit,
    onNetworkTimeoutChange: (Int) -> Unit,
    onCustomParamsChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = CouiDimens.PageBottomPadding),
) {
    var dialog by rememberSaveable { mutableIntStateOf(CouiMpvDialog.None.ordinal) }

    SingleChoiceDialog(
        visible = dialog == CouiMpvDialog.Profile.ordinal,
        title = stringResource(R.string.mpv_profile),
        items = profileOptions.map { (label, value) -> CouiSingleChoiceItem(value = value, text = label) },
        selectedValue = state.profile,
        onItemSelected = {
            dialog = CouiMpvDialog.None.ordinal
            onProfileChange(it)
        },
        onDismissRequest = { dialog = CouiMpvDialog.None.ordinal },
    )

    SingleChoiceDialog(
        visible = dialog == CouiMpvDialog.Hwdec.ordinal,
        title = stringResource(R.string.mpv_hwdec),
        items = hwdecOptions.map { (label, value) -> CouiSingleChoiceItem(value = value, text = label) },
        selectedValue = state.hwdec,
        onItemSelected = {
            dialog = CouiMpvDialog.None.ordinal
            onHwdecChange(it)
        },
        onDismissRequest = { dialog = CouiMpvDialog.None.ordinal },
    )

    CouiCustomParamsDialog(
        visible = dialog == CouiMpvDialog.CustomParams.ordinal,
        value = state.customParams,
        onDismiss = { dialog = CouiMpvDialog.None.ordinal },
        onConfirm = {
            dialog = CouiMpvDialog.None.ordinal
            onCustomParamsChange(it)
        },
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        enableItemAnimation = false,
        overscrollEffect = rememberCouiOverscrollEffect(),
    ) {
        item {
            CouiSettingGroup(title = stringResource(R.string.player_settings_quality_performance)) {
                CouiSettingRow(
                    title = stringResource(R.string.mpv_profile),
                    trailing = { CouiSettingValueText(state.profileDisplay) },
                    onClick = { dialog = CouiMpvDialog.Profile.ordinal },
                )
                CouiSettingDivider()
                CouiSettingRow(
                    title = stringResource(R.string.enable_gpu_next),
                    summary = stringResource(R.string.enable_gpu_next_summary),
                    trailing = {
                        Switch(
                            checked = state.enableGpuNextRenderer,
                            onCheckedChange = onEnableGpuNextRendererChange,
                        )
                    },
                )
                CouiSettingDivider()
                CouiSettingRow(
                    title = stringResource(R.string.mpv_interpolation),
                    summary = stringResource(R.string.mpv_interpolation_summary),
                    trailing = {
                        Switch(checked = state.interpolation, onCheckedChange = onInterpolationChange)
                    },
                )
                CouiSettingDivider()
                CouiSettingRow(
                    title = stringResource(R.string.mpv_deband),
                    summary = stringResource(R.string.mpv_deband_summary),
                    trailing = { Switch(checked = state.deband, onCheckedChange = onDebandChange) },
                )
                CouiSettingDivider()
                CouiSettingRow(
                    title = stringResource(R.string.mpv_framedrop),
                    summary = stringResource(R.string.mpv_framedrop_summary),
                    trailing = { Switch(checked = state.framedrop, onCheckedChange = onFramedropChange) },
                )
                CouiSettingDivider()
                CouiSettingRow(
                    title = stringResource(R.string.mpv_hwdec),
                    summary = state.hwdecDisplay,
                    trailing = { CouiSettingValueText(state.hwdec) },
                    onClick = { dialog = CouiMpvDialog.Hwdec.ordinal },
                )
            }
        }
        item {
            val cacheSummaryPrefix = stringResource(R.string.mpv_cache_secs_summary)
            val timeoutSummaryPrefix = stringResource(R.string.mpv_network_timeout_summary)
            CouiSettingGroup(title = stringResource(R.string.player_settings_network_cache)) {
                CouiSettingSliderRow(
                    title = stringResource(R.string.mpv_cache_secs),
                    summary = state.cacheSecsSummary,
                    summaryForValue = { draft -> "$cacheSummaryPrefix ($draft S)" },
                    value = state.cacheSecs,
                    valueRange = 10..120,
                    step = 5,
                    onValueChange = onCacheSecsChange,
                )
                CouiSettingDivider()
                CouiSettingRow(
                    title = stringResource(R.string.mpv_tls_verify),
                    summary = stringResource(R.string.mpv_tls_verify_summary),
                    trailing = { Switch(checked = state.tlsVerify, onCheckedChange = onTlsVerifyChange) },
                )
                CouiSettingDivider()
                CouiSettingSliderRow(
                    title = stringResource(R.string.mpv_network_timeout),
                    summary = state.networkTimeoutSummary,
                    summaryForValue = { draft -> "$timeoutSummaryPrefix ($draft S)" },
                    value = state.networkTimeout,
                    valueRange = 5..30,
                    onValueChange = onNetworkTimeoutChange,
                )
            }
        }
        item {
            CouiSettingGroup(title = stringResource(R.string.advanced)) {
                CouiSettingRow(
                    title = stringResource(R.string.custom_parameters),
                    summary = state.customParams.ifBlank {
                        stringResource(R.string.custom_parameters_summary)
                    },
                    onClick = { dialog = CouiMpvDialog.CustomParams.ordinal },
                )
            }
        }
    }
}

/** 自定义参数输入：COUI [InputDialog] 单字段，确认写回、取消丢弃；常驻组合以保留退场动画。 */
@Composable
private fun CouiCustomParamsDialog(
    visible: Boolean,
    value: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var field by remember { mutableStateOf(TextFieldValue(value)) }
    LaunchedEffect(visible, value) {
        if (visible) {
            field = TextFieldValue(value)
        }
    }
    InputDialog(
        value = field,
        onValueChange = { field = it },
        onDismissRequest = onDismiss,
        confirmAction = CouiDialogAction(
            text = stringResource(R.string.confirm),
            onClick = { onConfirm(field.text) },
            style = CouiDialogActionStyle.Primary,
        ),
        dismissAction = CouiDialogAction(text = stringResource(R.string.cancel), onClick = onDismiss),
        clearContentDescription = stringResource(R.string.clear),
        title = stringResource(R.string.custom_parameters_title),
        placeholder = stringResource(R.string.custom_parameters_example),
        visible = visible,
    )
}

/** 状态装配与 HyperOS 版 buildMpvPlayerSettingsUiState 同源。 */
private fun couiMpvPlayerSettingsState(context: Context): MpvPlayerSettingsUiState {
    val profile = Preferences.mpvProfile
    val hwdec = Preferences.mpvHwdec
    return MpvPlayerSettingsUiState(
        profile = profile,
        profileDisplay = when (profile) {
            "fast" -> context.getString(R.string.profile_fast)
            "gpu-hq" -> context.getString(R.string.profile_gpu_hq)
            else -> profile
        },
        enableGpuNextRenderer = Preferences.enableGPUNextRenderer,
        interpolation = Preferences.mpvInterpolation,
        deband = Preferences.mpvDeband,
        framedrop = Preferences.mpvFramedrop,
        hwdec = hwdec,
        hwdecDisplay = "${context.getString(R.string.mpv_hwdec_summary)} ($hwdec)",
        cacheSecs = Preferences.mpvCacheSecs,
        cacheSecsSummary = "${context.getString(R.string.mpv_cache_secs_summary)} (${Preferences.mpvCacheSecs} S)",
        tlsVerify = Preferences.mpvTlsVerify,
        networkTimeout = Preferences.mpvNetworkTimeout,
        networkTimeoutSummary = "${context.getString(R.string.mpv_network_timeout_summary)} (${Preferences.mpvNetworkTimeout} S)",
        customParams = Preferences.customMpvParams,
    )
}
