// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.registry

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import kotlin.reflect.KClass

/**
 * P4-C3 批次的 ColorOS 页面表。P1 先占位为空，缺失页面自动回落 HyperOS。
 */
internal fun couiPagesC3(): Map<KClass<out NavKey>, @Composable (NavKey) -> Unit> = emptyMap()
