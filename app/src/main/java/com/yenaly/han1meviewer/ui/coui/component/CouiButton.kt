// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme

/**
 * COUI 胶囊按钮：强调色实心主按钮与容器色次按钮。
 *
 * COUI-Kit 没有通用按钮组件（[com.itos.coui.dialog.CouiDialogAction] 只能落在弹窗动作区），
 * 这里按库既有页面的拼装规则复刻同一套几何与按压反馈：胶囊圆角、48dp 最小触达、
 * [couiButtonFeedback] 按压反馈、禁用态降为次要文字色。
 *
 * 供 `ui/coui/` 之外、不能直接引用 `com.itos.coui` 的共享页面在 ColorOS 分支使用（架构测试 R1）。
 */
@Composable
fun CouiButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
) {
    val scheme = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val background = if (primary) scheme.accent else scheme.container
    val contentColor = when {
        !enabled -> scheme.onSurfaceVariant.copy(alpha = 0.4f)
        primary -> scheme.onAccent
        else -> scheme.accent
    }
    Box(
        modifier = modifier
            .defaultMinSize(
                minWidth = CouiDimens.MinTouchTarget,
                minHeight = CouiDimens.MinTouchTarget,
            )
            .clip(CouiCapsuleShape)
            .background(background)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = CouiDimens.Space20, vertical = CouiDimens.Space8),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, kind = CouiTextKind.ItemTitle, color = contentColor)
    }
}
