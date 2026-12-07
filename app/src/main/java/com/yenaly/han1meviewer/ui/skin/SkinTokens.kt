// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.skin

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.Colors

/**
 * 预留的圆角规格结构定义。
 *
 * 当前各皮肤基础件的圆角仍由各自默认规格（Miuix 默认 / COUI Dimens）提供，
 * 本结构保留作为双皮肤静态令牌的统一基线与后续收敛接口（与单测矩阵对齐）。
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

/**
 * 预留的动效规格结构定义。
 *
 * 当前转场与弹簧参数尚未在全局统一注入，本结构保留作令牌模型完整性与单测基线校验。
 */
@Immutable
data class SkinMotion(
    val springDamping: Float = 0.7f,
    val springStiffness: Float = 400f,
    val screenTransitionMs: Int = 300,
)

/**
 * 一套皮肤的全部静态令牌。颜色使用 Miuix 的 [Colors]，
 * 使 ui/skin 不依赖 Material 3（见总计划书 §3.4 R2）；[shapes] 与 [motion] 当前为预留字段。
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
