package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview

/**
 * 单按钮提示对话框：标题 + 正文（或自定义 [content]）+ 确认。
 *
 * 弹窗实现按皮肤分派（HyperOS 走 Miuix，ColorOS 走 COUI），对话框自负窗口，不依赖 Scaffold 宿主。
 *
 * @param cancelable 为 false 时点外部 / 返回键不关闭
 * @param content 自定义正文（例如带图片的说明），非空时忽略 [message]；高度由 [DialogBody] 限制
 * @param onDismiss 点外部 / 返回键时的回调，默认与确认相同
 */
@Composable
fun InfoDialog(
    visible: Boolean,
    title: String,
    message: String? = null,
    confirmText: String = stringResource(R.string.confirm),
    cancelable: Boolean = true,
    content: (@Composable () -> Unit)? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit = onConfirm,
) {
    // 不做可见性提前退出：保持组合，库才能播放入场 / 退场动画（T-c-12）。
    // 须在父 composition 读，见 DialogBody
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    // show 跟随 visible：关闭时交给库播放退场动画，而不是整棵子树直接离开组合
    SkinDialogFrame(
        visible = visible,
        title = title,
        onDismissRequest = onDismiss,
        cancelable = cancelable,
        message = message,
        content = content,
        actions = listOf(DialogAction(text = confirmText, onClick = onConfirm, primary = true)),
        windowHeightPx = windowHeightPx,
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun InfoDialogPreview() {
    ComponentPreview {
        InfoDialog(
            visible = true,
            title = "注意",
            message = "自定义镜像站地址不合法",
            onConfirm = {},
        )
    }
}
