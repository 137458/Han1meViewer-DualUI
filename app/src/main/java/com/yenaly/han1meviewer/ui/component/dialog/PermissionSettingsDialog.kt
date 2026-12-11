package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview

/**
 * 权限被永久拒绝后的引导对话框：说明 + 「前往设置」/「取消」。
 *
 * 弹窗实现按皮肤分派（HyperOS 走 Miuix，ColorOS 走 COUI），对话框自负窗口，不依赖 Scaffold 宿主。
 */
@Composable
fun PermissionSettingsDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    title: String = stringResource(R.string.permission_permanently_denied_title),
    message: String = stringResource(R.string.storage_permission_settings_message),
) {
    // 不做可见性提前退出：保持组合，库才能播放入场 / 退场动画（T-c-12）。
    // 须在父 composition 读窗口高度：对话框正文运行在自己的窗口里，见 DialogBody
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    SkinDialogFrame(
        visible = visible,
        title = title,
        message = message,
        onDismissRequest = onDismiss,
        actions = listOf(
            DialogAction(text = stringResource(R.string.cancel), onClick = onDismiss),
            DialogAction(
                text = stringResource(R.string.go_to_settings),
                onClick = onConfirm,
                primary = true,
            ),
        ),
        windowHeightPx = windowHeightPx,
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun PermissionSettingsDialogPreview() {
    ComponentPreview {
        PermissionSettingsDialog(
            visible = true,
            onDismiss = {},
            onConfirm = {},
        )
    }
}
