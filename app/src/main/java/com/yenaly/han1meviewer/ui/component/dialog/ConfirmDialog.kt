package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.Preview
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview

/**
 * 确认对话框组件。
 *
 * 弹窗实现按皮肤分派（HyperOS 走 Miuix，ColorOS 走 COUI），控制显示隐藏和双按钮回调。
 *
 * @param visible 是否显示对话框
 * @param title 标题文本
 * @param message 内容文本，为 null 时不显示正文（例如只有标题的退出确认）
 * @param content 自定义正文（例如带图片的说明），非空时忽略 [message]
 * @param confirmText 确认按钮文本
 * @param dismissText 取消按钮文本
 * @param onConfirm 确认回调
 * @param onDismiss 取消回调
 * @param cancelable 为 false 时点外部 / 返回键不触发 [onDismiss]
 * @sample ConfirmDialogPreview
 */
@Composable
fun ConfirmDialog(
    visible: Boolean,
    title: String,
    message: String?,
    // 任一按钮文案为 null 时不显示该按钮，用于只有「取消」的选择列表类对话框
    confirmText: String?,
    dismissText: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    cancelable: Boolean = true,
    confirmEnabled: Boolean = true,
    content: (@Composable () -> Unit)? = null,
) {
    // 不做可见性提前退出：保持组合，库才能播放入场 / 退场动画，
    // 关闭后再打开时组件内部状态也不会丢（T-c-12）。
    // 须在父 composition 读，见 DialogBody
    val windowHeightPx = LocalWindowInfo.current.containerSize.height

    // 对话框自带独立窗口，不依赖 Scaffold 宿主；窗口与按钮排布按皮肤交给所属库
    SkinDialogFrame(
        visible = visible,
        title = title,
        onDismissRequest = onDismiss,
        cancelable = cancelable,
        message = message,
        content = content,
        actions = buildList {
            dismissText?.let { add(DialogAction(text = it, onClick = onDismiss)) }
            confirmText?.let {
                add(DialogAction(text = it, onClick = onConfirm, enabled = confirmEnabled, primary = true))
            }
        },
        windowHeightPx = windowHeightPx,
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ConfirmDialogPreview() {
    ComponentPreview {
        ConfirmDialog(
            visible = true,
            title = "删除历史记录",
            message = "确定要删除这条记录吗？",
            confirmText = "删除",
            dismissText = "取消",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
