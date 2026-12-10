// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.sheet.BottomSheet
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import top.yukonga.miuix.kmp.window.WindowBottomSheet

/**
 * 底部面板宿主：同一份正文按 [LocalUiSkin] 分派到 Miuix [WindowBottomSheet] 或 COUI
 * [BottomSheet]（库签名 `BottomSheet(modifier, visible: MutableState<Boolean>, onDismissRequest,
 * dismissDescription, dark, sheetHeight: Dp?, draggable, dismissOnClickOutside, colors, backdrop,
 * material, showDragHandle, nestedScrollEnabled, fullPageOverscroll, scrollableContent,
 * leadingButton, titleContent, trailingButton, themeTint, content)`）。
 *
 * 两个库的显隐契约不同：Miuix 用 [visible] 布尔并在退场结束后回调 onDismissFinished；COUI 用
 * `MutableState<Boolean>` 驱动，且没有「退场结束」回调——库在退场动画结束、`mounted` 置 false 之后
 * 才不再组合正文。因此这里用内部 MutableState 承接布尔，并以正文离开组合作为退场完成，回调
 * [onDismissFinished]，调用方按 Miuix 的语义使用即可。
 *
 * [sheetHeight] 只作用于 COUI 分支（null 表示按正文测量）；[scrollableContent] 为 false 表示正文
 * 自带纵向滚动容器（LazyColumn / LazyVerticalGrid），面板不再包一层滚动。
 *
 * [content] 不带 ColumnScope 接收者，与 Miuix 的正文槽一致；需要 `weight` 等 ColumnScope 能力的
 * 正文请自行包一层 Column。
 *
 * 面板材质走库的默认值：`material` 默认为「材质可用且拿到宿主窗口源」才非 null。这里把宿主页
 * （[CouiWindowBackdrop]）提供的窗口源显式传给 `backdrop`，API 33 起面板即出现模糊材质；
 * 31–32 没有采样源，自动退回纯色表面。
 */
@Composable
fun SkinBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetHeight: Dp? = null,
    scrollableContent: Boolean = true,
    onDismissFinished: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    if (LocalUiSkin.current == UiSkin.COLOROS) {
        val couiVisible = remember { mutableStateOf(visible) }
        LaunchedEffect(visible) { couiVisible.value = visible }
        val latestOnDismissFinished by rememberUpdatedState(onDismissFinished)
        BottomSheet(
            modifier = modifier,
            visible = couiVisible,
            onDismissRequest = {
                couiVisible.value = false
                onDismissRequest()
            },
            sheetHeight = sheetHeight,
            backdrop = rememberCouiWindowBackdrop(),
            scrollableContent = scrollableContent,
        ) {
            // 正文离开组合时退场动画已经结束，此时才允许宿主卸载弹层
            DisposableEffect(Unit) { onDispose { latestOnDismissFinished() } }
            content()
        }
    } else {
        WindowBottomSheet(
            show = visible,
            modifier = modifier,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            content = content,
        )
    }
}
