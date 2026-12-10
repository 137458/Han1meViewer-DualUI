// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.CouiDialogMaterial
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.theme.CouiTheme

/**
 * 窗口级采样源：为 COUI 弹窗（Dialog / SingleChoiceDialog）与底部面板（BottomSheet）
 * 提供可采样的宿主窗口背景。
 *
 * 库侧契约（coui 0.0.1-alpha25，classes.jar 反编译核实）：
 * - `ProvideCouiMenuBackdrop(content: @Composable (Modifier) -> Unit)`
 *   —— 内部 `rememberCouiBackdrop(parent = LocalCouiMenuBackdrop.current)`，
 *   把返回的 modifier 挂到内容根节点，并向子树提供 `LocalCouiMenuBackdrop`；
 * - `rememberCouiWindowBackdrop()` 只是读 `LocalCouiMenuBackdrop.current`，自身**不创建**源，
 *   因此不在这里提供时它恒为 null；
 * - `BottomSheet` 的 `material` 默认值 =
 *   `CouiDialogDefaults.isMaterialSupported() && (backdrop ?: LocalCouiMenuBackdrop.current) != null`，
 *   `Dialog` 的 `material` 默认为 null，需要显式下发。
 *
 * 材质链在 API 33 起才可用，31–32 上不建立采样源：那两档设备既拿不到材质，
 * 也不该为整窗离屏录制付任何绘制成本。
 *
 * [content] 必须把收到的 [Modifier] 挂到需要被采样的内容根节点上，否则源里没有内容，
 * 玻璃会退化成纯色块。库侧 `isolateContent` 保持默认 true：整窗隔离对含透明内容、
 * 缩放或分数位移的页面最安全，代价是空闲时保留绘制指令。
 */
@Composable
fun CouiWindowBackdrop(content: @Composable (Modifier) -> Unit) {
    if (!CouiDialogDefaults.isMaterialSupported()) {
        content(Modifier)
        return
    }
    ProvideCouiMenuBackdrop(content = content)
}

/**
 * 弹窗材质：只在拿到窗口采样源且材质可用时下发，否则返回 null 走纯色表面。
 *
 * `Dialog` / `SingleChoiceDialog` 的 `material` 默认值是 null（与 `BottomSheet` 的智能默认不同），
 * 必须显式下发；没有采样源时硬塞材质会被库的 `checkNotNull` 拦下，所以这里一并判空。
 */
@Composable
fun rememberCouiDialogMaterial(backdrop: CouiBackdrop?): CouiDialogMaterial? {
    val dark = CouiTheme.isDark
    return remember(dark, backdrop) {
        if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
            CouiDialogDefaults.material(dark)
        } else {
            null
        }
    }
}
