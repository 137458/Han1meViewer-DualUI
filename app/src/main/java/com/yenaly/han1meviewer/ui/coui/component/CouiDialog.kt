// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.runtime.Composable
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.Dialog
import com.itos.coui.menu.rememberCouiWindowBackdrop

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
    val backdrop = rememberCouiWindowBackdrop()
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
        // 窗口采样源由宿主页的 CouiWindowBackdrop 提供；没有源时保持纯色表面。
        backdrop = backdrop,
        material = rememberCouiDialogMaterial(backdrop),
    )
}

/**
 * 三按钮弹窗：COUI [Dialog] 的确认 / 中性 / 取消三个动作槽位。
 *
 * 与 [CouiAlertDialog] 一样，[visible] 为 false 时组件仍留在组合中，由库播放退场动画。
 */
@Composable
fun CouiTripleButtonDialog(
    visible: Boolean,
    title: String,
    message: String? = null,
    negativeText: String,
    onNegative: () -> Unit,
    neutralText: String,
    onNeutral: () -> Unit,
    positiveText: String,
    onPositive: () -> Unit,
    onDismiss: () -> Unit,
) {
    val backdrop = rememberCouiWindowBackdrop()
    Dialog(
        onDismissRequest = onDismiss,
        confirmAction = CouiDialogAction(
            text = positiveText,
            onClick = onPositive,
            style = CouiDialogActionStyle.Primary,
        ),
        neutralAction = CouiDialogAction(text = neutralText, onClick = onNeutral),
        dismissAction = CouiDialogAction(text = negativeText, onClick = onNegative),
        title = title,
        message = message,
        visible = visible,
        backdrop = backdrop,
        material = rememberCouiDialogMaterial(backdrop),
    )
}
