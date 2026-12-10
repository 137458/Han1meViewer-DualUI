// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos

/**
 * 非可取消对话框的 show 状态。
 *
 * Miuix 的 WindowDialog 在用户完成边缘返回手势时只回调 onDismissRequest。若此时继续拒绝关闭
 * （show 恒为 true），库不会重置手势进度，面板会整体停在屏幕外下沿且无法交互，只能强杀应用（T-00-P0）。
 *
 * 用法：`onDismissRequest` 里拒绝关闭时置 show = false，本 helper 会在两帧后自动恢复显示，
 * 借库的隐藏分支把手势进度归零。可取消的对话框仍直接走 onDismiss，不经过这里。
 */
@Composable
internal fun rememberDismissProofShow(): MutableState<Boolean> {
    val show = remember { mutableStateOf(true) }
    LaunchedEffect(show.value) {
        if (!show.value) {
            // 两帧：先让库进入隐藏/重置分支，再恢复显示，间隔足够短不会产生可见闪烁
            withFrameNanos { }
            withFrameNanos { }
            show.value = true
        }
    }
    return show
}
