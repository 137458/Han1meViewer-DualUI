package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.settings.SettingChoiceItem
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * 单选列表对话框：选项用 [SettingChoiceItem] 渲染，点选即回调，只有「取消」按钮。
 *
 * 基于 Miuix [WindowDialog]，对话框自负窗口，不依赖 Miuix Scaffold 宿主。
 */
@Composable
fun ChoiceDialog(
    title: String,
    options: List<Pair<String, String>>,
    selectedValue: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    visible: Boolean = true,
) {
    // 不做可见性提前退出：保持组合，库才能播放入场 / 退场动画（T-c-12）。
    // 须在父 composition 读，见 DialogBody
    val windowHeightPx = LocalWindowInfo.current.containerSize.height

    WindowDialog(
        show = visible,
        title = title,
        onDismissRequest = onDismiss,
    ) {
        DialogBody(windowHeightPx, Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (label, value) ->
                    SettingChoiceItem(
                        title = label,
                        selected = selectedValue == value,
                        onClick = { onSelect(value) },
                    )
                }
            }
        }
        DialogActions(
            listOf(DialogAction(text = stringResource(R.string.cancel), onClick = onDismiss)),
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ChoiceDialogPreview() {
    ComponentPreview {
        ChoiceDialog(
            title = "选择播放器",
            options = listOf("ExoPlayer" to "exo", "MPV" to "mpv"),
            selectedValue = "exo",
            onDismiss = {},
            onSelect = {},
            visible = true,
        )
    }
}
