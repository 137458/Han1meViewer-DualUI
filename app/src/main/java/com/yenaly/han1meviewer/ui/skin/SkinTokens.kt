// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.skin

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.Colors

/**
 * 圆角规格。COUI 的卡片/控件圆角与 Miuix 默认值不同，两套皮肤共享这一份数据，
 * 组件只读这里而不是各自写死 dp。
 */
@Immutable
data class SkinShapes(
    val cardCorner: Dp = 16.dp,
    val controlCorner: Dp = 12.dp,
    val capsuleCorner: Dp = 999.dp,
    val useSquircle: Boolean = true,
    val sheetCorner: Dp = 28.dp,
    val dialogCorner: Dp = 28.dp,
)

/** 动效规格。 */
@Immutable
data class SkinMotion(
    val springDamping: Float = 0.7f,
    val springStiffness: Float = 400f,
    val screenTransitionMs: Int = 300,
)

/**
 * 一套皮肤的全部静态令牌。颜色用 Miuix 的 [Colors]（而不是 M3 的 ColorScheme），
 * 这样 ui/skin 不必依赖 material3（见总计划书 §3.4 R2）。
 */
@Immutable
data class SkinTokens(
    val id: UiSkin,
    val lightColors: Colors,
    val darkColors: Colors,
    val shapes: SkinShapes = SkinShapes(),
    val motion: SkinMotion = SkinMotion(),
) {
    fun colors(dark: Boolean): Colors = if (dark) darkColors else lightColors
}

/** 当前生效的皮肤；默认 HYPEROS。 */
val LocalUiSkin = compositionLocalOf { UiSkin.HYPEROS }

/** 当前生效的令牌，未提供时为 null。 */
val LocalSkinTokens = compositionLocalOf<SkinTokens?> { null }
