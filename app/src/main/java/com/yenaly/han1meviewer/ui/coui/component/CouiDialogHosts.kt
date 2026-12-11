// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.Dialog
import com.itos.coui.dialog.LoadingDialog
import com.itos.coui.dialog.SingleChoiceDialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R

/**
 * COUI 弹窗的底部按钮声明。
 *
 * 共享弹窗组件（`ui/component/dialog`）只声明按钮与正文，具体窗口与排布由这里交给库，
 * 使 `com.itos.coui` 的引用保持在 `ui/coui/` 内（架构测试 R1）。
 */
data class CouiDialogButton(
    val text: String,
    val primary: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/** COUI 单选项：展示文案与业务值分离，值必须唯一。 */
data class CouiChoiceOption(
    val label: String,
    val value: String,
)

/** 库 `Dialog(actionRows)` 接受的动作行上限。 */
private const val COUI_DIALOG_MAX_ACTION_ROWS = 4

/** 库侧能否表达这组底部按钮：无动作、文案空白或超过行数上限时都不能。 */
fun isCouiDialogExpressible(buttons: List<CouiDialogButton>): Boolean =
    buttons.isNotEmpty() &&
        buttons.size <= COUI_DIALOG_MAX_ACTION_ROWS &&
        buttons.none { it.text.isBlank() }

/** 库侧能否表达这组单选项：空列表、值重复或文案空白都不行（库会抛 [IllegalArgumentException]）。 */
fun isCouiSingleChoiceExpressible(options: List<CouiChoiceOption>): Boolean =
    options.isNotEmpty() &&
        options.distinctBy { it.value }.size == options.size &&
        options.none { it.label.isBlank() }

/**
 * COUI 弹窗骨架：底部动作交给库的 `actionRows`，正文落在库自带的滚动区里。
 *
 * [content] 非空时忽略 [message]。[bodyMaxHeight] 由调用方按窗口高度算好，避免自带纵向滚动的
 * 正文在无限高约束下崩溃。
 */
@Composable
fun CouiDialogFrame(
    visible: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    buttons: List<CouiDialogButton>,
    message: String? = null,
    summary: String? = null,
    content: (@Composable () -> Unit)? = null,
    bodyMaxHeight: Dp? = null,
) {
    val backdrop = rememberCouiWindowBackdrop()
    Dialog(
        onDismissRequest = onDismissRequest,
        actionRows = buttons.toCouiActionRows(),
        title = title,
        message = summary ?: if (content == null) message else null,
        visible = visible,
        backdrop = backdrop,
        material = rememberCouiDialogMaterial(backdrop),
    ) {
        if (content != null) {
            val modifier = if (bodyMaxHeight != null) {
                Modifier.fillMaxWidth().heightIn(max = bodyMaxHeight)
            } else {
                Modifier.fillMaxWidth()
            }
            Column(modifier) { content() }
        }
    }
}

/** 单选列表弹窗：选项渲染成库的单选行，只有「取消」一个动作。 */
@Composable
fun CouiSingleChoiceDialog(
    visible: Boolean,
    title: String,
    options: List<CouiChoiceOption>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val backdrop = rememberCouiWindowBackdrop()
    SingleChoiceDialog(
        visible = visible,
        title = title,
        items = options.map { CouiSingleChoiceItem(value = it.value, text = it.label) },
        selectedValue = selectedValue,
        onItemSelected = onSelect,
        onDismissRequest = onDismiss,
        actionRows = listOf(
            listOf(CouiDialogAction(text = stringResource(R.string.cancel), onClick = onDismiss)),
        ),
        // 窗口采样源由宿主页的 CouiWindowBackdrop 提供；没有源时保持纯色表面。
        backdrop = backdrop,
        material = rememberCouiDialogMaterial(backdrop),
    )
}

/**
 * 无按钮的加载弹窗：库自带的循环转圈 + 单行提示。
 *
 * 库对提示文案有非空要求（`require(message.isNotBlank())`），调用方必须传入非空文案。
 * [onDismissRequest] 为 null 时返回键与外部点击都不会关闭窗口，对应不可取消的导入 / 导出进度；
 * 传入回调时返回键会请求宿主关闭，外部点击仍需库的 `dismissOnClickOutside`（默认关闭）。
 *
 * 库没有确定进度形态，进度只能用 [message] 文案表达（见 T-F-14）。
 */
@Composable
fun CouiLoadingDialog(
    visible: Boolean,
    message: String,
    onDismissRequest: (() -> Unit)? = null,
) {
    LoadingDialog(
        visible = visible,
        message = message,
        onDismissRequest = onDismissRequest,
    )
}

/** 弹窗内链接色：取 COUI 强调色，与 COUI 按钮强调色同源。 */
@Composable
fun couiLinkColor(): Color = CouiTheme.colorScheme.accent

/**
 * 按钮映射成库的动作行，排布与共享 `DialogActions` 一致：两个及以内并排一行，三个及以上各占一行。
 */
private fun List<CouiDialogButton>.toCouiActionRows(): List<List<CouiDialogAction>> {
    val mapped = map { button ->
        CouiDialogAction(
            text = button.text,
            onClick = button.onClick,
            enabled = button.enabled,
            style = if (button.primary) {
                CouiDialogActionStyle.Primary
            } else {
                CouiDialogActionStyle.Secondary
            },
        )
    }
    return if (mapped.size <= 2) listOf(mapped) else mapped.map { listOf(it) }
}
