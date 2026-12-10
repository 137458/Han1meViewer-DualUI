// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.component.layout

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass

/**
 * 平板/折叠屏展开态（Material 的 expanded 宽度档）下界。
 *
 * 直接引用 window-core 的常量，不在这里另写数值：断点只有一处定义，首页 Hero 等
 * 已按 [WindowSizeClass] 判宽度的调用点与本文件不会漂移。
 */
val WindowWidthExpandedLowerBound: Dp = WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND.dp

/** 中等宽度（Material 的 medium 宽度档）下界：达到即从底部导航切到导航轨。 */
val WindowWidthMediumLowerBound: Dp = WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND.dp

/**
 * 当前窗口宽度（dp）。
 *
 * 取 `LocalWindowInfo` 的容器尺寸而不是 `LocalConfiguration.screenWidthDp`：折叠、分屏、
 * 多窗口下窗口尺寸会变而 Activity 不一定重建，前者能随组合一起刷新。
 */
@Composable
fun rememberWindowWidthDp(): Dp = with(LocalDensity.current) {
    LocalWindowInfo.current.containerSize.width.toDp()
}

/** 当前窗口宽度是否达到 [minWidth]。 */
@Composable
fun rememberIsWidthAtLeast(minWidth: Dp): Boolean = rememberWindowWidthDp() >= minWidth
