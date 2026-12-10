// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.skin

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.Colors

/**
 * 双皮肤共用的圆角规格。
 *
 * 各皮肤基础件的圆角仍由自身默认规格（Miuix 默认 / COUI Dimens）提供；本结构作为静态令牌，
 * 供业务组件在 HyperOS 与 ColorOS 下取到同一套圆角基线。
 */
@Immutable
data class SkinShapes(
    val cardCorner: Dp = 16.dp,
    val controlCorner: Dp = 12.dp,
    val capsuleCorner: Dp = 999.dp,
    val useSquircle: Boolean = true,
    val sheetCorner: Dp = 28.dp,
    val dialogCorner: Dp = 28.dp,
    val extraSmallCorner: Dp = 4.dp,
    val smallCorner: Dp = 8.dp,
    /** 卡片内小药丸（角标、正在播放标识）的圆角。 */
    val pillCorner: Dp = 20.dp,
    /** 列表行内缩略图、次要卡片的紧圆角。 */
    val tightCorner: Dp = 14.dp,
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
 * 使 ui/skin 不依赖 Material 3（见总计划书 §3.4 R2）；[shapes] 已作为业务组件圆角令牌消费，
 * [motion] 当前仍为预留字段。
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

/** 预览等未注入令牌的环境统一回落的默认规格。 */
private val DefaultSkinShapes = SkinShapes()

/** 组合期内读取当前皮肤的圆角令牌，未注入时回落到默认规格。 */
@Composable
@ReadOnlyComposable
fun currentSkinShapes(): SkinShapes = LocalSkinTokens.current?.shapes ?: DefaultSkinShapes

/**
 * 当前皮肤是否使用超椭圆圆角。
 *
 * 只有 HyperOS 皮肤启用；COUI 保持系统自有的圆角表现。[useSquircle] 为皮肤级开关，
 * 供需要按皮肤选择形状的绘制代码读取。
 */
@Composable
@ReadOnlyComposable
private fun useSquircleShapes(): Boolean =
    LocalUiSkin.current == UiSkin.HYPEROS && currentSkinShapes().useSquircle

/**
 * 按皮肤绘制「填充 + 裁剪」的表面，等价于 `.clip(RoundedCornerShape(corner)).background(color)`。
 *
 * HyperOS 用超椭圆，其余皮肤用圆角矩形；API 33 以下由 Miuix 自动降级为圆角矩形。
 */
@Composable
fun Modifier.skinSurface(color: Color, corner: Dp): Modifier =
    if (useSquircleShapes()) squircleSurface(color, corner)
    else clip(RoundedCornerShape(corner)).background(color)

/**
 * 图片（封面 / 头像 / 示例图）上的遮罩与内容色。
 *
 * 遮罩必须与图片内容比对比度，而不是与页面表面色比对：两套皮肤沿用同一视觉语言（黑底白字）。
 * 两套皮肤当前取值差 0.03（COUI 页面 0.62、HyperOS 视频卡片 0.65），本轮各自保留原值以免引入
 * 视觉回归；跨皮肤统一取值仍在待办（见 ui-audit T-b-10）。禁止再往图片上叠 `colorScheme.surface`：
 * 那会把「页面表面色」当「图片遮罩色」用，浅色下变成近白底（T-b-10 根因）。
 */
object HanimeImageOverlay {
    /** COUI 页面图片遮罩。 */
    val Scrim = Color.Black.copy(alpha = 0.62f)

    /** HyperOS 视频卡片图片遮罩（沿用原 0.65 取值）。 */
    val CardScrim = Color.Black.copy(alpha = 0.65f)

    /** 正在播放遮罩：整块封面压暗。 */
    val PlayingScrim = Color.Black.copy(alpha = 0.5f)

    /** 遮罩上的文字与图标色。 */
    val Content = Color.White
}

