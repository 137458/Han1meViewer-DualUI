// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalView
import com.itos.coui.input.CouiHapticFeedback
import com.itos.coui.input.performCouiHapticFeedback

/**
 * 滚动到边缘时的 COUI 触感（`CouiHapticFeedback.ScrollEdge`）。
 *
 * 只挂触感，不改滚动：连接器把每一个事件都原样放回（[Offset.Zero]），既不消耗位移也不接管
 * 手势，因此不会像 `Modifier.overscroll` 那样抢走边缘处的下拉——面板的拖动关闭、父级
 * nestedScroll 都保持原样。COUI 自己那套「回弹 + 触感」是 [com.itos.coui.scroll.CouiOverscrollEffect]，
 * 与自写 `LazyColumn` 的组合尚未逐页核对，本文件只取其中无风险的那一半。
 *
 * 触发条件：用户手指拖动时出现「没有被任何人消费」的纵向位移（即已经顶到边缘还在拉）。
 * [armed] 是单次锁存，一次边缘拉扯只响一次，回弹离开边缘后重新武装，避免逐帧连续震动。
 */
@Composable
fun Modifier.couiScrollEdgeHaptic(enabled: Boolean = true): Modifier {
    val view = LocalView.current
    val connection = remember(view, enabled) { ScrollEdgeHapticConnection(view, enabled) }
    return nestedScroll(connection)
}

private class ScrollEdgeHapticConnection(
    private val view: View,
    private val enabled: Boolean,
) : NestedScrollConnection {

    private var armed = true

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (!enabled || source != NestedScrollSource.UserInput) return Offset.Zero
        if (available.y == 0f) {
            // 位移被消费完 = 已经离开边缘，下一次顶到边缘再响一次。
            armed = true
            return Offset.Zero
        }
        if (armed) {
            armed = false
            view.performCouiHapticFeedback(CouiHapticFeedback.ScrollEdge, enabled = true)
        }
        return Offset.Zero
    }
}
