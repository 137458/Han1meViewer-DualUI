// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme

/** 设置分组：COUI [Group]，标题与页脚由库按 COUI 页面规范排版。 */
@Composable
fun CouiSettingGroup(
    title: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Group(title = title, footer = footer, content = content)
}

/**
 * 设置行：COUI [Item]。
 *
 * [onClick] 非空时整行（含留白）参与点击与按压反馈；[trailing] 放开关、箭头等末端内容。
 */
@Composable
fun CouiSettingRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val summarySlot: (@Composable () -> Unit)? = if (summary == null) null else {
        {
            Text(
                text = summary,
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    Item(
        modifier = modifier,
        icon = icon,
        summary = summarySlot,
        trailing = trailing,
        onClick = onClick,
        title = { Text(text = title, kind = CouiTextKind.ItemTitle) },
    )
}

/** 分组内细分隔线。 */
@Composable
fun CouiSettingDivider() {
    Divider()
}
