// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageColors
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme

/**
 * 设置行的禁用透明度，与 HyperOS 侧 Miuix 行的 DisabledAlpha 同值。
 *
 * COUI [Item] 的 enabled 只关闭点击与按压反馈，不给内容槽调色；[Switch] 自带
 * disabled 配色，而滑块没有禁用配色，因此开关行只调淡文字，滑块行整行调淡。
 */
internal const val CouiSettingDisabledAlpha = 0.38f

/**
 * 设置行的默认内边距：与库 [Item] 的默认值同源（CouiPageDefaults.rowPadding / contentPadding）。
 *
 * 这里显式写出来只为把默认值暴露成参数，取值与库默认完全一致。
 */
private val CouiSettingRowContentPadding = PaddingValues(
    horizontal = CouiPageDefaults.rowPadding,
    vertical = CouiPageDefaults.contentPadding,
)

/**
 * 分组内条目所处位置：多项分组的首项顶部与尾项底部按 COUI 官方规范各增加 2dp 留白与最小高度。
 */
enum class CouiGroupItemPosition {
    Single,
    First,
    Middle,
    Last,
}

private val CouiGroupEdgeExtra = 2.dp

private fun couiGroupContentPadding(position: CouiGroupItemPosition): PaddingValues = when (position) {
    CouiGroupItemPosition.Single, CouiGroupItemPosition.Middle -> CouiSettingRowContentPadding
    CouiGroupItemPosition.First -> PaddingValues(
        start = CouiPageDefaults.rowPadding,
        top = CouiPageDefaults.contentPadding + CouiGroupEdgeExtra,
        end = CouiPageDefaults.rowPadding,
        bottom = CouiPageDefaults.contentPadding,
    )
    CouiGroupItemPosition.Last -> PaddingValues(
        start = CouiPageDefaults.rowPadding,
        top = CouiPageDefaults.contentPadding,
        end = CouiPageDefaults.rowPadding,
        bottom = CouiPageDefaults.contentPadding + CouiGroupEdgeExtra,
    )
}

/**
 * 设置分组：COUI [Group]，标题与页脚由库按 COUI 页面规范排版。
 *
 * [modifier] / [headerActions] / [colors] 一并透传：库的 Group 支持在标题行末端放动作、
 * 并让单组用独立 [CouiPageColors]（不改内容槽内其他组件的主题）。
 */
@Composable
fun CouiSettingGroup(
    title: String? = null,
    footer: String? = null,
    modifier: Modifier = Modifier,
    headerActions: @Composable RowScope.() -> Unit = {},
    colors: CouiPageColors = CouiPageDefaults.themeColors(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Group(
        modifier = modifier,
        title = title,
        footer = footer,
        headerActions = headerActions,
        colors = colors,
        content = content,
    )
}

/**
 * 设置行：COUI [Item]。
 *
 * [onClick] 非空时整行（含留白）参与点击与按压反馈；[trailing] 放开关、箭头等末端内容。
 * [enabled] 为 false 时标题与摘要调淡且整行不再响应点击；末端控件需调用方自行传禁用态，
 * 避免与库内的 disabled 配色叠加成双重调淡。
 *
 * [dark] / [contentPadding] / [iconSize] 透传给库的 [Item]：[dark] 决定按压反馈的明暗基底
 * （默认跟随 [CouiTheme.isDark]），[contentPadding] 与 [iconSize] 的默认值与库保持一致，
 * 调用方只在需要与相邻行不同时才显式传入。
 */
@Composable
fun CouiSettingRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
    enabled: Boolean = true,
    dark: Boolean = CouiTheme.isDark,
    contentPadding: PaddingValues? = null,
    groupPosition: CouiGroupItemPosition = CouiGroupItemPosition.Single,
    iconSize: Dp = CouiPageDefaults.iconSize,
) {
    val resolvedPadding = contentPadding ?: couiGroupContentPadding(groupPosition)
    val resolvedModifier = if (
        contentPadding == null &&
        (groupPosition == CouiGroupItemPosition.First || groupPosition == CouiGroupItemPosition.Last)
    ) {
        Modifier
            .defaultMinSize(minHeight = CouiPageDefaults.rowMinHeight + CouiGroupEdgeExtra)
            .then(modifier)
    } else {
        modifier
    }
    val textAlpha = if (enabled) 1f else CouiSettingDisabledAlpha
    val summarySlot: (@Composable () -> Unit)? = if (summary == null) null else {
        {
            Box(Modifier.alpha(textAlpha)) {
                Text(
                    text = summary,
                    kind = CouiTextKind.ItemSummary,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Item(
        modifier = resolvedModifier,
        icon = icon,
        iconSize = iconSize,
        summary = summarySlot,
        trailing = trailing,
        onClick = if (enabled) onClick else null,
        enabled = enabled,
        dark = dark,
        contentPadding = resolvedPadding,
        title = {
            Box(Modifier.alpha(textAlpha)) {
                Text(text = title, kind = CouiTextKind.ItemTitle)
            }
        },
    )
}

/**
 * 开关设置行：末端 [Switch]，整行点击与开关本身都能切换。
 *
 * 开关的禁用色由库的 [Switch] 提供，行内标题与摘要按 [enabled] 调淡。
 */
@Composable
fun CouiSettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    groupPosition: CouiGroupItemPosition = CouiGroupItemPosition.Single,
) {
    // 与 HyperOS 侧的 Miuix SwitchPreference 一致：整行与开关本身都能切换。
    // 开关是 Item 的末端子节点，它先消费指针事件，不会与本行的点击重复触发。
    val rowClick: (() -> Unit)? = if (enabled) ({ onCheckedChange(!checked) }) else null
    CouiSettingRow(
        title = title,
        modifier = modifier,
        summary = summary,
        enabled = enabled,
        groupPosition = groupPosition,
        onClick = rowClick,
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        },
    )
}

/** 跳转设置行：末端显示当前值（可选）与箭头，整行点击进入下一级。 */
@Composable
fun CouiSettingNavigationRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    valueText: String? = null,
    enabled: Boolean = true,
    groupPosition: CouiGroupItemPosition = CouiGroupItemPosition.Single,
) {
    CouiSettingRow(
        title = title,
        modifier = modifier,
        summary = summary,
        enabled = enabled,
        groupPosition = groupPosition,
        onClick = onClick,
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
            ) {
                if (!valueText.isNullOrBlank()) {
                    Text(
                        text = valueText,
                        kind = CouiTextKind.ItemValue,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Image(
                    imageVector = CouiIcons.Filled.Next,
                    contentDescription = null,
                    modifier = Modifier.size(CouiDimens.Space20),
                    colorFilter = ColorFilter.tint(CouiTheme.colorScheme.onSurfaceVariant),
                )
            }
        },
    )
}

/** 分组内细分隔线。 */
@Composable
fun CouiSettingDivider() {
    Divider()
}
