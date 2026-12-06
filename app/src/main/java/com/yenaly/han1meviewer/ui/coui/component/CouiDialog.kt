// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.runtime.Composable
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.Dialog

/**
 * 确认弹窗：COUI [Dialog] 的两按钮（确认 + 可选取消）薄封装。
 *
 * [visible] 为 false 时组件仍留在组合中，由库自行播放退场窗口，调用方不要用
 * if 条件包住它。取消按钮存在时两按钮横排，否则确认按钮独占一行。
 */
@Composable
fun CouiAlertDialog(
    visible: Boolean,
    title: String,
    message: String? = null,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String? = null,
    onDismiss: (() -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = { onDismiss?.invoke() },
        confirmAction = CouiDialogAction(
            text = confirmText,
            onClick = onConfirm,
            style = CouiDialogActionStyle.Primary,
        ),
        dismissAction = dismissText?.let { text ->
            CouiDialogAction(text = text, onClick = { onDismiss?.invoke() })
        },
        title = title,
        message = message,
        visible = visible,
    )
}
