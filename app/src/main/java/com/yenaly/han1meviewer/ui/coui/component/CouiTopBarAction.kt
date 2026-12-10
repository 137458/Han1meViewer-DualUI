// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import android.content.res.Configuration
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.itos.coui.effect.couiToolbarFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.itos.coui.topappbar.CouiTopAppBarButtonDefaults
import com.itos.coui.topappbar.TopAppBarButton

/** 计数徽标的折叠阈值：超过该值显示 [CouiBadgeOverflowLabel]。 */
private const val CouiBadgeMaxCount = 99

/** 计数徽标的折叠文案。 */
private const val CouiBadgeOverflowLabel = "99+"

/**
 * 徽标字号与行高：COUI 预设里没有 10sp 档位，这是本组件唯一的单点排版尺寸，
 * 收成具名常量后不再散落字面量。用 sp 声明，已随系统字体缩放变化。
 */
private val CouiBadgeFontSize = 10.sp
private val CouiBadgeLineHeight = 12.sp

/** 徽标基准字重（Medium）；系统「粗体文字」在此基础上做补偿。 */
private const val CouiBadgeBaseWeight = 500

/**
 * 计数徽标排版。
 *
 * 字体族与字距沿用 [CouiTextKind.ItemSummary] 的 COUI 预设，只覆盖字号、行高与颜色；
 * 字重按 COUI 自己的补偿算法叠加系统 fontWeightAdjustment，使「粗体文字」开启时徽标跟随加粗。
 */
@Composable
private fun couiBadgeTextStyle(color: Color): TextStyle {
    val adjustment = LocalConfiguration.current.fontWeightAdjustment
    val weight = remember(adjustment) {
        if (adjustment == Configuration.FONT_WEIGHT_ADJUSTMENT_UNDEFINED) {
            CouiBadgeBaseWeight
        } else {
            (CouiBadgeBaseWeight + adjustment).coerceIn(1, 1000)
        }
    }
    return rememberCouiTextStyle(CouiTextKind.ItemSummary).copy(
        color = color,
        fontSize = CouiBadgeFontSize,
        lineHeight = CouiBadgeLineHeight,
        fontWeight = FontWeight(weight),
    )
}

/**
 * COUI 顶栏动作按钮（供 [CouiScaffold] 的 actions 槽使用）。
 *
 * C0 的 CouiScaffold 只内建了返回按钮，其余动作需要页面自备。这里沿用同一套规则：
 * API 34 起用 COUI 浮动顶栏按钮，低于该版本 [TopAppBarButton] 依赖 RuntimeShader 不可用，
 * 退化为同尺寸的实心按钮，保证动作位置、点击语义与无障碍角色一致。
 *
 * @param badgeCount 大于 0 时在图标右上角叠一个强调色计数徽标（如评论数）。
 */
@Composable
fun CouiTopBarAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    badgeCount: Int = 0,
) {
    CouiTopBarActionSlot(
        painter = rememberVectorPainter(icon),
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        badgeCount = badgeCount,
    )
}

/** 位图/矢量资源版本的同一按钮。 */
@Composable
fun CouiTopBarAction(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    badgeCount: Int = 0,
) {
    CouiTopBarActionSlot(
        painter = painterResource(iconRes),
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        badgeCount = badgeCount,
    )
}

/**
 * 顶栏文字操作：API 34 起用 COUI 的文字形态 [TopAppBarButton]（浮动材质 + 聚光 + 按压位移 + 投影），
 * 低于该版本退化成同几何的胶囊按钮。
 *
 * 文字排版仍走 [CouiTextKind.ItemTitle]：库的文字按钮默认 textStyle 是 body（16sp normal），
 * 与顶栏图标的既有字重不一致，这里保留原字重、只借用库的材质与反馈。
 */
@Composable
fun CouiTopBarTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = LocalCouiContentColor.current,
) {
    if (Build.VERSION.SDK_INT >= CouiMaterialTier.FLOATING_MIN_SDK) {
        CouiFloatingTopBarTextAction(text, onClick, modifier, color)
    } else {
        CouiFlatTopBarTextAction(text, onClick, modifier, color)
    }
}

@RequiresApi(34)
@Composable
private fun CouiFloatingTopBarTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    color: Color,
) {
    TopAppBarButton(
        modifier = modifier.defaultMinSize(
            minWidth = CouiDimens.MinTouchTarget,
            minHeight = CouiDimens.MinTouchTarget,
        ),
        onClick = onClick,
        text = true,
        style = CouiTopAppBarButtonDefaults.style().copy(contentColor = color),
    ) {
        Text(text = text, kind = CouiTextKind.ItemTitle, color = color)
    }
}

@Composable
private fun CouiFlatTopBarTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    color: Color,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = CouiDimens.MinTouchTarget, minHeight = CouiDimens.MinTouchTarget)
            .clip(CouiCapsuleShape)
            .couiToolbarFeedback(CouiTheme.isDark, interaction, enabled = true)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = CouiDimens.Space12, vertical = CouiDimens.Space8),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, kind = CouiTextKind.ItemTitle, color = color)
    }
}

@Composable
private fun CouiTopBarActionSlot(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    badgeCount: Int,
) {
    if (Build.VERSION.SDK_INT >= CouiMaterialTier.FLOATING_MIN_SDK) {
        CouiFloatingTopBarAction(painter, contentDescription, onClick, modifier, enabled, badgeCount)
    } else {
        CouiFlatTopBarAction(painter, contentDescription, onClick, modifier, enabled, badgeCount)
    }
}

@RequiresApi(34)
@Composable
private fun CouiFloatingTopBarAction(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    badgeCount: Int,
) {
    TopAppBarButton(
        modifier = modifier.defaultMinSize(
            minWidth = CouiDimens.MinTouchTarget,
            minHeight = CouiDimens.MinTouchTarget,
        ),
        onClick = onClick,
        enabled = enabled,
    ) {
        CouiTopBarActionIcon(painter, contentDescription, enabled, badgeCount)
    }
}

@Composable
private fun CouiFlatTopBarAction(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    badgeCount: Int,
) {
    val interaction = remember { MutableInteractionSource() }
    val dark = CouiTheme.isDark
    Box(
        modifier = modifier
            .defaultMinSize(
                minWidth = CouiDimens.MinTouchTarget,
                minHeight = CouiDimens.MinTouchTarget,
            )
            .clip(CouiCapsuleShape)
            .couiToolbarFeedback(dark, interaction, enabled)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CouiTopBarActionIcon(painter, contentDescription, enabled, badgeCount)
    }
}

/** 图标颜色跟随顶栏内容色（禁用态降为次要内容色）。 */
@Composable
private fun CouiTopBarActionIcon(
    painter: Painter,
    contentDescription: String,
    enabled: Boolean,
    badgeCount: Int,
) {
    val scheme = CouiTheme.colorScheme
    val tint = if (enabled) {
        LocalCouiContentColor.current.takeOrElse { scheme.onSurface }
    } else {
        scheme.onSurfaceVariant
    }
    Box(Modifier.size(CouiDimens.Space40), contentAlignment = Alignment.Center) {
        Image(
            painter = painter,
            contentDescription = contentDescription,
            modifier = Modifier.size(CouiDimens.Space24),
            colorFilter = ColorFilter.tint(tint),
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(CircleShape)
                    .background(scheme.accent)
                    .padding(horizontal = CouiDimens.Space4, vertical = CouiDimens.Space1),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = if (badgeCount > CouiBadgeMaxCount) {
                        CouiBadgeOverflowLabel
                    } else {
                        badgeCount.toString()
                    },
                    style = couiBadgeTextStyle(scheme.onAccent),
                )
            }
        }
    }
}
