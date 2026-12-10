// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop

/**
 * 正文玻璃采样源的句柄。
 *
 * 玻璃底栏只能采样不透明的正文节点；把 COUI 的 [CouiBackdrop] 收在本包内，
 * 主外壳（`ui/main`）只传句柄，不直接依赖 COUI 类型（架构测试 R1）。
 */
class CouiBodyBackdropHandle internal constructor(internal val backdrop: CouiBackdrop?)

/**
 * 为正文建立采样源。
 *
 * [enabled] 为 false 或系统低于 API 34 时返回空句柄：玻璃底栏据此退回实心条，
 * 正文也不必白记一帧离屏图层。
 */
@Composable
fun rememberCouiBodyBackdrop(
    enabled: Boolean,
    diagnosticName: String = "main.body",
): CouiBodyBackdropHandle {
    if (!enabled || Build.VERSION.SDK_INT < CouiMaterialTier.FLOATING_MIN_SDK) {
        return CouiBodyBackdropHandle(null)
    }
    return CouiBodyBackdropHandle(rememberBackdropSource(diagnosticName))
}

@RequiresApi(34)
@Composable
private fun rememberBackdropSource(diagnosticName: String): CouiBackdrop =
    rememberCouiBackdrop(diagnosticName = diagnosticName)

/**
 * 把采样源挂到正文节点上。采样源必须排在底色之前：玻璃要采到的正是页面底色
 * 与滚到它下面的内容。
 */
fun Modifier.couiBodyBackdrop(handle: CouiBodyBackdropHandle): Modifier {
    val backdrop = handle.backdrop ?: return this
    return couiBackdrop(backdrop)
}
