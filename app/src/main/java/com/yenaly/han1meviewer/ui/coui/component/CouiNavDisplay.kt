// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import com.itos.coui.navigation3.CouiBackPreset
import com.itos.coui.navigation3.PredictiveBackNavDisplay
import com.itos.coui.theme.CouiTheme

/**
 * ColorOS 皮肤下的官方页面转场容器（封装 COUI-Kit [PredictiveBackNavDisplay]）。
 *
 * 隔离在 `ui/coui/component/` 内以遵守架构守卫 R1（主导航宿主不直接引用 `com.itos.coui`）
 * 与 R6（无状态封装，不访问 ViewModel 或持久化存储）。
 */
@Composable
fun CouiPredictiveNavDisplay(
    entries: List<NavEntry<NavKey>>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    usePredictiveTransition: (from: Scene<NavKey>, to: Scene<NavKey>) -> Boolean = { _, _ -> true },
) {
    PredictiveBackNavDisplay(
        modifier = modifier,
        entries = entries,
        preset = CouiBackPreset.AOSP,
        backgroundColor = CouiTheme.colorScheme.background,
        contentColor = CouiTheme.colorScheme.onSurface,
        usePredictiveTransition = usePredictiveTransition,
        onBack = onBack,
    )
}
