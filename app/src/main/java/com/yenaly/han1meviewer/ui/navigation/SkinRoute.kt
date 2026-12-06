// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation3.runtime.NavKey
import com.yenaly.han1meviewer.ui.skin.LocalUiSkin
import com.yenaly.han1meviewer.ui.skin.UiSkin
import kotlin.reflect.KClass

/**
 * ColorOS 皮肤的页面覆盖表；键是路由的 [KClass]。
 *
 * 由 [CouiRegistry] 在 P4 各批次填充，P1 阶段全部为空，缺页面自动回落 HyperOS。
 */
val LocalCouiPages =
    staticCompositionLocalOf<Map<KClass<out NavKey>, @Composable (NavKey) -> Unit>> { emptyMap() }

/**
 * 路由接缝：当前皮肤是 COLOROS 且该路由有 COUI 实现时走 COUI 页面，否则走 HyperOS 实现。
 *
 * 整个仓库只有 MainNavHost 的 29 处调用点依赖这个函数；页面批次只各自新增实现，
 * 不碰 MainNavHost 与 SkinRoute（总计划书 §3.3）。
 */
@Composable
fun SkinRoute(key: NavKey, hyperos: @Composable () -> Unit) {
    val page = if (LocalUiSkin.current == UiSkin.COLOROS) LocalCouiPages.current[key::class] else null
    if (page != null) page(key) else hyperos()
}
