package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.Preview
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * 通用三按钮对话框：正向（确认）/ 反向（取消）/ 中性（第三种操作，例如「转到官方」「重置」）。
 *
 * 基于 Miuix [WindowDialog]，对话框自负窗口，不依赖 Miuix Scaffold 宿主。任一按钮文案为 null
 * 即不显示该按钮；[content] 为自定义正文（自行决定滚动），为空时展示 [message]（限高见 [DialogBody]）。
 */
@Composable
fun TripleButtonDialog(
    visible: Boolean,
    title: String,
    message: String? = null,
    positiveText: String? = null,
    negativeText: String? = null,
    neutralText: String? = null,
    onPositive: () -> Unit = {},
    onNegative: () -> Unit = {},
    onNeutral: () -> Unit = {},
    onDismiss: () -> Unit,
    cancelable: Boolean = true,
    positiveEnabled: Boolean = true,
    content: (@Composable () -> Unit)? = null,
) {
    if (!visible) return
    // 须在父 composition 读，见 DialogBody
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    val body: (@Composable () -> Unit) = content ?: message?.let { text ->
        { DialogBody(windowHeightPx) { Text(text = text) } }
    } ?: {}

    WindowDialog(
        show = true,
        title = title,
        onDismissRequest = { if (cancelable) onDismiss() },
    ) {
        body()
        // 顺序与 Material 版一致：中性 → 反向 → 正向
        DialogActions(
            buildList {
                neutralText?.let { add(DialogAction(text = it, onClick = onNeutral)) }
                negativeText?.let { add(DialogAction(text = it, onClick = onNegative)) }
                positiveText?.let {
                    add(DialogAction(text = it, onClick = onPositive, enabled = positiveEnabled, primary = true))
                }
            },
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun TripleButtonDialogPreview() {
    ComponentPreview {
        TripleButtonDialog(
            visible = true,
            title = "这是标题",
            message = "这是信息",
            negativeText = "取消并关闭",
            neutralText = "恢复默认下载目录",
            positiveText = "选择自定义下载文件夹",
            onNegative = { },
            onNeutral = { },
            onPositive = { },
            onDismiss = { },
        )
    }
}
