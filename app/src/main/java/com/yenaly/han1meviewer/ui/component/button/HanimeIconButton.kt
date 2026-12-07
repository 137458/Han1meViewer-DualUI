package com.yenaly.han1meviewer.ui.component.button

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.IconButtonDefaults

/** 禁用态透明度，与项目开关及 Material 规范的禁用视觉一致。 */
private const val DisabledAlpha = 0.38f

/**
 * 带禁用态灰化表现的 [IconButton] 包装组件。
 *
 * Miuix 原生 [IconButton] 在 `enabled = false` 时仅移除点击语义而不降低背景与图标对比度；
 * 这里在禁用态下统一叠加透明度，确保可用与禁用状态在视觉上明确区分。
 */
@Composable
fun HanimeIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    holdDownState: Boolean = false,
    backgroundColor: Color = Color.Unspecified,
    cornerRadius: Dp = IconButtonDefaults.CornerRadius,
    minHeight: Dp = IconButtonDefaults.MinHeight,
    minWidth: Dp = IconButtonDefaults.MinWidth,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = if (enabled) modifier else modifier.alpha(DisabledAlpha),
        enabled = enabled,
        holdDownState = holdDownState,
        backgroundColor = backgroundColor,
        cornerRadius = cornerRadius,
        minHeight = minHeight,
        minWidth = minWidth,
        content = content,
    )
}
