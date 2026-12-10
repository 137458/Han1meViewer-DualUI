package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton

/** 对话框正文最多占窗口高度的比例，超出部分在正文内部滚动。 */
private const val DIALOG_BODY_MAX_HEIGHT_FRACTION = 0.5f

/** 正文与底部按钮行的间距。 */
private val DialogActionsTopPadding = 12.dp

/** 两个以内按钮并排时的间距。 */
private val DialogActionsHorizontalSpacing = 12.dp

/** 三个及以上按钮纵向堆叠时的间距。 */
private val DialogActionsVerticalSpacing = 8.dp

/**
 * 按 [DIALOG_BODY_MAX_HEIGHT_FRACTION] 由窗口高度像素算出对话框正文限高。
 *
 * 窗口尚未布局（[windowHeightPx] <= 0）或 density 不可用时返回 [Dp.Infinity]，不下发限高。
 *
 * @param windowHeightPx 父 composition 读到的 `LocalWindowInfo.current.containerSize.height`
 * @param density `LocalDensity.current.density`
 */
internal fun dialogBodyMaxHeight(windowHeightPx: Int, density: Float): Dp =
    if (windowHeightPx <= 0 || density <= 0f) {
        Dp.Infinity
    } else {
        (windowHeightPx * DIALOG_BODY_MAX_HEIGHT_FRACTION / density).dp
    }

/**
 * 对话框正文：高度不超过窗口的一半，超出时内部滚动。调用方不要再包 verticalScroll（嵌套会崩）。
 *
 * [windowHeightPx] 须在调用对话框的父 composition 里取 `LocalWindowInfo.current.containerSize.height`：
 * 对话框内容运行在自己的窗口里，那里的 LocalWindowInfo 是 wrap-content 的对话框窗口。
 *
 * @param modifier 作用于正文滚动列；正文需要撑满对话框宽度时传 `Modifier.fillMaxWidth()`
 */
@Composable
internal fun DialogBody(
    windowHeightPx: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val maxHeight = dialogBodyMaxHeight(windowHeightPx, LocalDensity.current.density)
    Column(
        modifier = modifier
            .heightIn(max = maxHeight)
            .verticalScroll(rememberScrollState()),
    ) {
        content()
    }
}

/**
 * 对话框的一个底部按钮。
 *
 * @param primary 主操作按钮（主色填充），其余为次要按钮
 */
internal data class DialogAction(
    val text: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val primary: Boolean = false,
)

/**
 * 对话框底部按钮区：单个 / 双按钮等宽并排，三个及以上按钮纵向堆叠，避免长文案被挤压截断。
 *
 * 传入顺序即显示顺序（从左到右、从上到下）。
 */
@Composable
internal fun DialogActions(actions: List<DialogAction>) {
    if (actions.isEmpty()) return
    val modifier = Modifier
        .fillMaxWidth()
        .padding(top = DialogActionsTopPadding)
    if (actions.size <= 2) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(DialogActionsHorizontalSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            actions.forEach { action ->
                DialogActionButton(action = action, modifier = Modifier.weight(1f))
            }
        }
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(DialogActionsVerticalSpacing),
        ) {
            actions.forEach { action ->
                DialogActionButton(action = action, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun DialogActionButton(action: DialogAction, modifier: Modifier) {
    TextButton(
        text = action.text,
        onClick = action.onClick,
        modifier = modifier,
        enabled = action.enabled,
        colors = if (action.primary) {
            ButtonDefaults.textButtonColorsPrimary()
        } else {
            ButtonDefaults.textButtonColors()
        },
    )
}
