// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import com.yenaly.han1meviewer.ui.coui.component.CouiDialogButton
import com.yenaly.han1meviewer.ui.coui.component.CouiDialogFrame
import com.yenaly.han1meviewer.ui.coui.component.isCouiDialogExpressible
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * 交给 Miuix 对话框 summary 槽的最大正文长度（字符）。
 *
 * summary 不可滚动，库在小屏也不会限高，因此超过该阈值或含换行的正文仍走 [DialogBody]。
 */
private const val DIALOG_SUMMARY_MAX_LENGTH = 200

/** 正文能否走 [WindowDialog] 的 summary 槽：短单段文本 = 居中 body1 + 12dp 下边距。 */
private fun isShortSummary(message: String): Boolean =
    message.length <= DIALOG_SUMMARY_MAX_LENGTH && !message.contains('\n')

/**
 * 弹窗骨架：同一份正文与底部动作按 [LocalUiSkin] 分派到 Miuix [WindowDialog] 或 COUI [Dialog]。
 *
 * 两个分支只共享正文与动作声明，窗口尺寸、圆角、按钮排布由所属库的令牌决定，这里不写裸 dp。
 *
 * [content] 非空时忽略 [message]（与既有调用点语义一致）。Miuix 分支把 [content] 原样交给调用方
 * 自行滚动；COUI 分支的正文落在库自带的滚动区里，[content] 只额外获得一个与 [DialogBody] 同源的
 * 限高，避免自带纵向滚动的正文在无限高约束下崩溃。
 *
 * [cancelable] 为 false 时两个分支都拒绝关闭请求：Miuix 分支沿用隐藏再显示的复位手法
 * （[rememberDismissProofShow]，库需要该回落才能重置边缘返回手势），COUI 分支直接不响应。
 *
 * [windowHeightPx] 须在调用方的 composition 读取 `LocalWindowInfo.current.containerSize.height`，
 * 弹窗内容运行在自己的窗口里，那里的窗口高度是 wrap-content 的。
 */
@Composable
internal fun SkinDialogFrame(
    visible: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    actions: List<DialogAction>,
    message: String? = null,
    summary: String? = null,
    content: (@Composable () -> Unit)? = null,
    cancelable: Boolean = true,
    maxWidth: Dp? = null,
    windowHeightPx: Int = LocalWindowInfo.current.containerSize.height,
) {
    val couiButtons = actions.map { action ->
        CouiDialogButton(
            text = action.text,
            primary = action.primary,
            enabled = action.enabled,
            onClick = action.onClick,
        )
    }
    if (LocalUiSkin.current == UiSkin.COLOROS && isCouiDialogExpressible(couiButtons)) {
        CouiDialogFrame(
            visible = visible,
            title = title,
            onDismissRequest = { if (cancelable) onDismissRequest() },
            buttons = couiButtons,
            message = message,
            summary = summary,
            content = content,
            bodyMaxHeight = dialogBodyMaxHeight(windowHeightPx, LocalDensity.current.density),
        )
    } else {
        val dismissProof = rememberDismissProofShow()
        // 显式传入 summary 时（如带副标题的表单/网格弹窗）优先展示；否则短纯文本正文走 summary 槽。
        val resolvedSummary = summary ?: if (content == null) message?.takeIf(::isShortSummary) else null
        val dialogContent: @Composable () -> Unit = {
            val body: (@Composable () -> Unit)? = content ?: message
                ?.takeIf { resolvedSummary == null }
                ?.let { text ->
                    { DialogBody(windowHeightPx) { Text(text = text) } }
                }
            body?.invoke()
            DialogActions(actions)
        }
        if (maxWidth != null) {
            WindowDialog(
                show = visible && dismissProof.value,
                title = title,
                summary = resolvedSummary,
                maxWidth = maxWidth,
                onDismissRequest = { if (cancelable) onDismissRequest() else dismissProof.value = false },
                content = dialogContent,
            )
        } else {
            WindowDialog(
                show = visible && dismissProof.value,
                title = title,
                summary = resolvedSummary,
                onDismissRequest = { if (cancelable) onDismissRequest() else dismissProof.value = false },
                content = dialogContent,
            )
        }
    }
}

