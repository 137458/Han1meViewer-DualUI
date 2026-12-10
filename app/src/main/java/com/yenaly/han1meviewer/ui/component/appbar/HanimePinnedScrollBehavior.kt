package com.yenaly.han1meviewer.ui.component.appbar

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.basic.TopAppBarState
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState

/**
 * 与 Miuix 的 `MiuixScrollBehavior` 同签名，只修正 `contentOffset` 的归零。
 *
 * Miuix 的 `onPostScroll` 只累加 `consumed`，归零只发生在惯性到顶（`onPostFling` 且
 * `available.y > 0`）时，慢拖回到顶部顶栏就回不到 `surface`。两个来源：
 * - 纯列表页：到顶后继续下拉，`available.y > 0` 但 Miuix 不处理，浮点累加留下残值；
 * - pull-to-refresh 页：它作为内层连接在 post-scroll 里先吃掉下拉余量，并折进 `consumed`
 *   传给外层，`contentOffset` 会被加成正数（下拉距离），比残值严重得多。
 * 对应处理：`available.y > 0` 直接归零；累加结果钳在 ≤ 0。
 *
 * 双皮肤共享同一条 `nestedScrollConnection`：它既驱动顶栏 tint 动画，也交给
 * `HanimePullToRefreshBox` 协调下拉手势。
 */
class PinnedAppBarScrollBehavior(
    override val state: TopAppBarState,
) : ScrollBehavior {

    override val isPinned: Boolean = true
    override val snapAnimationSpec: AnimationSpec<Float>? = null
    override val flingAnimationSpec: DecayAnimationSpec<Float>? = null

    override val nestedScrollConnection: NestedScrollConnection =
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val updated = (state.contentOffset + consumed.y).coerceAtMost(0f)
                // 按已消费位移平滑钳制：仅当列表真正回到顶部附近且未发生逆向消费时才清零浮点残差，
                // 避免嵌套可滚区域轻微向上溢出时瞬间抹掉顶栏染色。
                state.contentOffset = if (available.y > 0f && consumed.y >= 0f && updated > -50f) {
                    0f
                } else {
                    updated
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (available.y > 0f) state.contentOffset = 0f
                return Velocity.Zero
            }
        }
}

@Composable
fun rememberPinnedAppBarScrollBehavior(
    state: TopAppBarState = rememberTopAppBarState(),
): ScrollBehavior {
    // 库的 overlappedFraction 以 heightOffsetLimit 为分母归一化，limit 保持默认的 -Float.MAX_VALUE
    // 时该比值恒约为 0，顶栏染色永远不触发。固定顶栏不折叠，limit 在这里只作归一化基准，
    // 因此显式写入折叠高度的负值。密度可被设置页覆盖，故每次组合后校验一次。
    val limit = pinnedAppBarHeightOffsetLimit(LocalDensity.current)
    SideEffect {
        if (state.heightOffsetLimit != limit) state.heightOffsetLimit = limit
    }
    return remember(state) { PinnedAppBarScrollBehavior(state) }
}

/**
 * 固定顶栏的 heightOffsetLimit：取折叠高度的负值，使顶栏染色比例在内容滚过一个折叠高度后达到 1。
 */
internal fun pinnedAppBarHeightOffsetLimit(density: Density): Float =
    with(density) { -TopAppBarDefaults.CollapsedHeight.toPx() }
