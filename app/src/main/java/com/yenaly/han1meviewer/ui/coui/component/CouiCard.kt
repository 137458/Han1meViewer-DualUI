// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme

/** 页面卡片圆角：与 COUI 页面组件（Group/Item）保持同一组几何。 */
internal val CouiPageCardShape = CouiShape(24.dp, 3f)

/**
 * 页面卡片：COUI 卡片底色 + 页面圆角。
 *
 * [onClick] 非空时安装唯一的点击与按压反馈；为空时只做容器，不建立按钮语义。
 */
@Composable
fun CouiCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val click = if (onClick != null) {
        Modifier.couiButtonFeedback(CouiTheme.isDark, interaction).clickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .clip(CouiPageCardShape)
            .background(CouiTheme.colorScheme.card)
            .then(click)
            .padding(12.dp),
        content = content,
    )
}
