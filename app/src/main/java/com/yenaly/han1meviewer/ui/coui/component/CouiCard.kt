// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiTheme

/** 页面卡片圆角：直接复用 COUI 页面组件（Group/Item）的形状，避免两套几何漂移。 */
internal val CouiPageCardShape = CouiPageDefaults.shape

/** 缩略图 / 图标底托的圆角：ui/coui 内 14dp 圆角的唯一来源（封面、示例图、入口图标共用）。 */
internal val CouiMediaThumbShape = CouiShape(CouiDimens.Space14, 3f)

/**
 * 页面卡片：COUI 卡片底色 + 页面圆角。
 *
 * [onClick] 非空时安装唯一的点击与按压反馈；为空时只做容器，不建立按钮语义。
 * 可点时整卡按 48dp 最小触达区兜底：内容偏矮的卡片仍能被可靠点中，内容更高时尺寸不变。
 */
@Composable
fun CouiCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(CouiPageDefaults.rowPadding),
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val minTouchSize = if (onClick != null) {
        Modifier.defaultMinSize(
            minWidth = CouiDimens.MinTouchTarget,
            minHeight = CouiDimens.MinTouchTarget,
        )
    } else {
        Modifier
    }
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
            .then(minTouchSize)
            .clip(CouiPageCardShape)
            .background(CouiTheme.colorScheme.card)
            .then(click)
            .padding(contentPadding),
        content = content,
    )
}
