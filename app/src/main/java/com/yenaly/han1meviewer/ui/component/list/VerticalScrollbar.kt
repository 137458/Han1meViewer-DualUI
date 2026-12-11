package com.yenaly.han1meviewer.ui.component.list

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.ScrollBarColors
import top.yukonga.miuix.kmp.basic.verticalScrollBar as miuixVerticalScrollBar
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.theme.LocalContentColor

/**
 * 给列表挂一条竖向滚动条，视觉与交互由 Miuix ScrollBar 提供：
 * 静止细条、拖拽加粗、停手后自动淡出。
 *
 * 本函数只做参数适配，滚动位置、尺寸估算等全部交给 Miuix 的滚动条实现。
 *
 * @param state 列表状态，同时作为滚动条的滚动源
 * @param width 滚动条静止时的宽度
 * @param color 滑块颜色；[Color.Unspecified] 时取 Miuix 内容色并降到 40% 不透明度
 */
@Composable
@OptIn(ExperimentalScrollBarApi::class)
fun Modifier.verticalScrollbar(
    state: LazyListState,
    width: Dp = 4.dp,
    color: Color = Color.Unspecified,
): Modifier {
    val resolvedColor = if (color == Color.Unspecified)
        LocalContentColor.current.copy(alpha = 0.4f)
    else color

    return miuixVerticalScrollBar(
        state = state,
        colors = ScrollBarColors(
            thumbColor = resolvedColor,
            trackColor = Color.Unspecified,
        ),
        thumbWidth = width,
        isFadeEnabled = true,
        interactive = true,
    )
}
