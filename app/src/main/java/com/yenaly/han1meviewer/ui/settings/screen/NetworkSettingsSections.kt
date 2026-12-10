package com.yenaly.han1meviewer.ui.settings.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.network.DohConfig
import com.yenaly.han1meviewer.ui.component.dialog.ChoiceDialog
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.settings.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import com.yenaly.han1meviewer.ui.theme.hanimeSemanticColors
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun NetworkChoiceDialog(
    title: String,
    selectedValue: String,
    options: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    ChoiceDialog(
        title = title,
        options = options,
        selectedValue = selectedValue,
        onDismiss = onDismiss,
        onSelect = onSelect,
    )
}

@Composable
internal fun ProxyDialog(
    initialType: Int,
    initialIp: String,
    initialPort: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, String, Int) -> Unit,
) {
    var selectedType by rememberSaveable(initialType) {
        mutableStateOf(
            ProxyTypeOption.entries.firstOrNull { it.value == initialType }
                ?: ProxyTypeOption.System
        )
    }
    var ip by rememberSaveable(initialIp) { mutableStateOf(initialIp) }
    var portText by rememberSaveable(initialPort) {
        mutableStateOf(initialPort.takeIf { it >= 0 }?.toString().orEmpty())
    }

    ConfirmDialog(
        visible = true,
        title = stringResource(R.string.proxy),
        message = null,
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
                    onConfirm(selectedType.value, ip, portText.toIntOrNull() ?: -1)
                },
        onDismiss = { onDismiss() },
        cancelable = true,
        content = {
            // 键盘弹出时把内容顶起来，避免 IP / 端口输入框被遮挡（T-e-14）
            Column(
                modifier = Modifier.imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ProxyTypeOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selectedType == option,
                                onClick = { selectedType = option },
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // 单选组统一用 RadioButton：本组是「四选一」，Checkbox 会把单选语义
                        // 报读成可多选的复选框；本文件其余布尔开关仍用 Checkbox。
                        RadioButton(
                            selected = selectedType == option,
                            onClick = null,
                        )
                        Text(
                            when (option) {
                                ProxyTypeOption.Direct -> stringResource(R.string.direct)
                                ProxyTypeOption.System -> stringResource(R.string.system_proxy)
                                ProxyTypeOption.Http -> stringResource(R.string.http)
                                ProxyTypeOption.Socks -> stringResource(R.string.socks)
                            }
                        )
                    }
                }
                val editable =
                    selectedType == ProxyTypeOption.Http || selectedType == ProxyTypeOption.Socks
                SettingsTextField(
                    value = ip,
                    onValueChange = { ip = it },
                    enabled = editable,
                    label = stringResource(R.string.host_or_ipv4),
                    modifier = Modifier.fillMaxWidth(),
                )
                SettingsTextField(
                    value = portText,
                    onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                    enabled = editable,
                    label = stringResource(R.string.port),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}

@Composable
internal fun DelayTestDialog(
    currentHost: String,
    results: List<DelayResultUi>,
    errorMessage: String?,
    onDismiss: () -> Unit,
) {
    val semanticColors = hanimeSemanticColors()
    ConfirmDialog(
        visible = true,
        title = stringResource(R.string.current_node_latency),
        message = null,
        confirmText = stringResource(R.string.confirm),
        dismissText = null,
        onConfirm = { onDismiss() },
        onDismiss = { onDismiss() },
        cancelable = true,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = currentHost,
                    style = MiuixTheme.textStyles.body1,
                )
                // 解析失败时给出错误态，否则弹窗只剩一张永远为空的列表（T-e-31）
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.error,
                    )
                }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(results, key = { it.ip }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(item.ip)
                            Text(
                                text = if (item.delay >= 0) "${item.delay} ms" else stringResource(R.string.network_timeout_text),
                                // 超时（delay < 0）单列一档：原实现与「慢节点」同为 latencySlow，
                                // 用户无法区分「没测出结果」与「测出来很慢」。
                                color = when {
                                    item.delay < 0 -> semanticColors.latencyTimeout
                                    item.delay < 100 -> semanticColors.latencyFast
                                    item.delay <= 500 -> semanticColors.latencyMedium
                                    else -> semanticColors.latencySlow
                                },
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
internal fun DohTestDialog(
    currentHost: String,
    results: List<DohTestResultUi>,
    onDismiss: () -> Unit,
) {
    val semanticColors = hanimeSemanticColors()
    ConfirmDialog(
        visible = true,
        title = stringResource(R.string.doh_test_result),
        message = null,
        confirmText = stringResource(R.string.confirm),
        dismissText = null,
        onConfirm = { onDismiss() },
        onDismiss = { onDismiss() },
        cancelable = true,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = currentHost,
                    style = MiuixTheme.textStyles.body1,
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(results, key = { it.host }) { item ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(item.host)
                            Text(
                                text = item.message.ifBlank {
                                    if (item.delay >= 0) {
                                        "${item.delay} ms"
                                    } else {
                                        stringResource(R.string.network_timeout_text)
                                    }
                                },
                                // 与 DelayTestDialog 同口径：超时单列一档，不再与慢节点同色。
                                color = when {
                                    item.delay < 0 -> semanticColors.latencyTimeout
                                    item.delay < 100 -> semanticColors.latencyFast
                                    item.delay <= 500 -> semanticColors.latencyMedium
                                    else -> semanticColors.latencySlow
                                },
                            )
                            if (item.ips.isNotEmpty()) {
                                Text(
                                    text = item.ips.joinToString(),
                                    style = MiuixTheme.textStyles.footnote1,
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}

@Composable
internal fun DohDialog(
    enabled: Boolean,
    preset: String,
    customUrl: String,
    bootstrapIps: String,
    timeoutSeconds: Int,
    onDismiss: () -> Unit,
    onConfirm: (Boolean, String, String, String, Int) -> Unit,
) {
    var dohEnabled by rememberSaveable(enabled) { mutableStateOf(enabled) }
    // 预设选择框是该对话框内部唯一的子对话框，沿用页面级 sealed 状态
    var presetDialog by rememberSaveable { mutableStateOf<NetworkEditDialog?>(null) }
    var presetValue by rememberSaveable(preset) {
        mutableStateOf(preset.ifBlank { DohConfig.presets.first().key })
    }
    var customValue by rememberSaveable(customUrl) { mutableStateOf(customUrl) }
    var bootstrapValue by rememberSaveable(bootstrapIps) { mutableStateOf(bootstrapIps) }
    var timeoutValue by rememberSaveable(timeoutSeconds) { mutableStateOf(timeoutSeconds.toString()) }

    if (presetDialog == NetworkEditDialog.Preset) {
        NetworkChoiceDialog(
            title = stringResource(R.string.doh_preset),
            selectedValue = presetValue,
            options = DohConfig.presets.map { it.title to it.key } + (stringResource(R.string.custom) to "custom"),
            onDismiss = { presetDialog = null },
            onSelect = {
                presetValue = it
                presetDialog = null
            },
        )
    }

    ConfirmDialog(
        visible = true,
        title = stringResource(R.string.doh_settings),
        message = null,
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
                onConfirm(
                    dohEnabled,
                    presetValue,
                    customValue.trim(),
                    bootstrapValue.trim(),
                    timeoutValue.toIntOrNull()?.coerceIn(1, 60) ?: 10,
                )
            },
        onDismiss = { onDismiss() },
        cancelable = true,
        content = {
            // 键盘弹出时把内容顶起来，避免 DoH 各输入框被遮挡（T-e-14）
            Column(
                modifier = Modifier.imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(selected = dohEnabled, onClick = { dohEnabled = !dohEnabled })
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Checkbox(state = ToggleableState(dohEnabled), onClick = null)
                    Text(stringResource(R.string.use_doh))
                }

                SettingNavigationItem(
                    title = stringResource(R.string.doh_preset),
                    valueText = DohConfig.presets.firstOrNull { it.key == presetValue }?.title
                        ?: stringResource(R.string.custom),
                    iconRes = R.drawable.baseline_domain_24,
                    onClick = { presetDialog = NetworkEditDialog.Preset },
                )

                SettingsTextField(
                    value = customValue,
                    onValueChange = { customValue = it },
                    label = stringResource(R.string.doh_custom_url),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                SettingsTextField(
                    value = bootstrapValue,
                    onValueChange = { bootstrapValue = it },
                    label = stringResource(R.string.doh_bootstrap_ips),
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = stringResource(R.string.doh_bootstrap_ips_summary),
                )

                SettingsTextField(
                    value = timeoutValue,
                    onValueChange = { timeoutValue = it.filter(Char::isDigit).take(2) },
                    label = stringResource(R.string.doh_timeout_seconds),
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = stringResource(R.string.doh_timeout_seconds_summary),
                    singleLine = true,
                )
            }
        },
    )
}

@Composable
internal fun CustomHostsDialog(
    currentData: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by rememberSaveable(currentData) { mutableStateOf(currentData) }

    ConfirmDialog(
        visible = true,
        title = stringResource(R.string.custom_hosts),
        message = null,
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        onConfirm = { onConfirm(text.trim()) },
        onDismiss = { onDismiss() },
        cancelable = true,
        content = {
            // 键盘弹出时把内容顶起来，避免 hosts 输入框被遮挡（T-e-14）
            Column(
                modifier = Modifier.imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingsTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = stringResource(R.string.host_or_ipv4),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    supportingText = stringResource(R.string.custom_hosts_format),
                )
            }
        },
    )
}

@Composable
internal fun CustomMirrorSiteDialog(
    enabled: Boolean,
    currentUrl: String,
    appendPath: Boolean,
    testResult: String?,
    isTesting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Boolean, String, Boolean) -> Unit,
    onTest: (String, Boolean) -> Unit,
) {
    var customEnabled by rememberSaveable(enabled) { mutableStateOf(enabled) }
    var text by rememberSaveable(currentUrl) { mutableStateOf(currentUrl) }
    var appendPathToApi by rememberSaveable(appendPath) { mutableStateOf(appendPath) }

    ConfirmDialog(
        visible = true,
        title = stringResource(R.string.custom_mirror_site),
        message = null,
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        onConfirm = { onConfirm(customEnabled, text.trim(), appendPathToApi) },
        onDismiss = { onDismiss() },
        cancelable = true,
        content = {
            Column(
                modifier = Modifier
                    .heightIn(max = 520.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(selected = customEnabled, onClick = { customEnabled = !customEnabled })
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Checkbox(state = ToggleableState(customEnabled), onClick = null)
                    Text(stringResource(R.string.enable_custom_mirror_site))
                }

                SettingsTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = stringResource(R.string.custom_mirror_site),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    supportingText = stringResource(R.string.custom_mirror_site_hint),
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.custom_mirror_api_path_mode),
                        style = MiuixTheme.textStyles.body1,
                    )
                    CustomMirrorPathModeOption(
                        selected = appendPathToApi,
                        title = stringResource(R.string.custom_mirror_api_path_follow_home),
                        summary = stringResource(R.string.custom_mirror_api_path_follow_home_summary),
                        onClick = { appendPathToApi = true },
                    )
                    CustomMirrorPathModeOption(
                        selected = !appendPathToApi,
                        title = stringResource(R.string.custom_mirror_api_path_root),
                        summary = stringResource(R.string.custom_mirror_api_path_root_summary),
                        onClick = { appendPathToApi = false },
                    )
                }

                Button(
                    enabled = text.isNotBlank() && !isTesting,
                    onClick = { onTest(text.trim(), appendPathToApi) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.test_connection))
                }

                if (isTesting) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), progress = null)
                }

                testResult?.let {
                    Text(
                        text = it,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        },
    )
}

@Composable
private fun CustomMirrorPathModeOption(
    selected: Boolean,
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RadioButton(
            selected = selected,
            onClick = null
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title)
            Text(
                text = summary,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun SettingsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    singleLine: Boolean = false,
    supportingText: String? = null,
) {
    val textState = rememberSyncedTextFieldState(value, onValueChange)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        MiuixTextField(
            state = textState,
            modifier = Modifier.fillMaxWidth(),
            label = label,
            enabled = enabled,
            lineLimits = if (singleLine) {
                TextFieldLineLimits.SingleLine
            } else {
                TextFieldLineLimits.Default
            },
        )
        supportingText?.let {
            Text(
                text = it,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DelayTestDialogPreview() {
    ComponentPreview {
        DelayTestDialog(
            currentHost = "https://hanime1.me/",
            results = listOf(
                DelayResultUi("1.1.1.1", 82),
                DelayResultUi("8.8.8.8", 164),
                DelayResultUi("9.9.9.9", -1),
            ),
            errorMessage = null,
            onDismiss = { }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ProxyDialogPreview() {
    ComponentPreview {
        ProxyDialog(
            initialType = 1,
            initialIp = "1.1.1.1",
            initialPort = 8080,
            onDismiss = { },
            onConfirm = { _, _, _ -> },
        )
    }
}
