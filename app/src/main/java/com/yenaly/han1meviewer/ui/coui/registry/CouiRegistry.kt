// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.registry

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import kotlin.reflect.KClass

/**
 * ColorOS 页面注册表。条目在 P1 一次性写死，P4 各批次只实现自己的桩。
 *
 * 新增页面批次时只改自己的 CouiPagesC*.kt，本文件此后冻结（总计划书 §3.3）。
 */
internal val couiPages: Map<KClass<out NavKey>, @Composable (NavKey) -> Unit> = buildMap {
    putAll(couiPagesC1())
    putAll(couiPagesC2())
    putAll(couiPagesC3())
    putAll(couiPagesC4())
    putAll(couiPagesC5())
}
