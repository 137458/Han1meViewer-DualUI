// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiNavigationFeedback
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme

/** 折叠宽度取 Miuix 导航轨的 MinWidth（80dp），切换皮肤时正文可用宽度不跳变。 */
private val CollapsedRailWidth = 80.dp

/** 展开宽度取 Miuix 导航轨的 ExpandedWidth（240dp），同上。 */
private val ExpandedRailWidth = 240.dp

/**
 * 宽屏侧轨（ColorOS 皮肤）。
 *
 * COUI 0.0.1-alpha25 只提供底部 [com.itos.coui.navigation.NavigationBar]，没有侧向导航组件，
 * 这里用 COUI 令牌拼一条等价的薄侧轨：项目色板自 [CouiTheme] 读取，选中项的内容色、
 * 选中表面与触感反馈都沿用底栏那套语义（选中项 accent 内容色 + container 底色胶囊，
 * 未选中项 onSurfaceVariant），图标与标签来自导航套件的 [CouiBarItem]。
 *
 * 宽度只由 [expanded] 决定（调用方按窗口宽度传入），侧轨自身不持有展开状态：
 * COUI 没有库内展开/收起控件，不复制 Miuix 导航轨的手动收起按钮。
 *
 * 外壳 Scaffold 的 `contentWindowInsets` 取零，因此侧轨自己避让系统栏与挖孔；
 * 底色取 COUI 的页面底色 `background`，与正文底色同源，切换皮肤时不出现色带。
 *
 * @param items 侧轨项目，key 在同一轨内唯一
 * @param selectedKey 当前选中项的 key；未命中时不标记任何一项
 * @param onSelect 点击回调，参数为被点项目的 key
 * @param expanded 是否展开标签（中等宽度折叠、展开宽度显示标签）
 */
@Composable
fun CouiNavigationRail(
    items: List<CouiBarItem>,
    selectedKey: Any?,
    onSelect: (Any) -> Unit,
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val scheme = CouiTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(if (expanded) ExpandedRailWidth else CollapsedRailWidth)
            .background(scheme.background)
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .padding(horizontal = CouiDimens.Space12, vertical = CouiDimens.Space24),
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space4),
    ) {
        items.forEach { item ->
            CouiNavigationRailItem(
                item = item,
                selected = item.key == selectedKey,
                expanded = expanded,
                onSelect = { onSelect(item.key) },
            )
        }
    }
}

/**
 * 单个侧轨项目。展开态是图标 + 标签的水平行，折叠态是图标在上、标签在下；
 * 两态共用同一块选中胶囊，选中语义与底栏一致（Role.Tab + Selected）。
 */
@Composable
private fun CouiNavigationRailItem(
    item: CouiBarItem,
    selected: Boolean,
    expanded: Boolean,
    onSelect: () -> Unit,
) {
    val scheme = CouiTheme.colorScheme
    val dark = CouiTheme.isDark
    val contentColor = if (selected) scheme.accent else scheme.onSurfaceVariant
    val interaction = remember(item.key) { MutableInteractionSource() }
    val railItemModifier = Modifier
        .fillMaxWidth()
        .clip(CouiShape(CouiDimens.Space16, 3f))
        .background(if (selected) scheme.container else Color.Transparent)
        .couiNavigationFeedback(dark, interaction)
        .selectable(
            selected = selected,
            interactionSource = interaction,
            indication = null,
            role = Role.Tab,
            onClick = onSelect,
        )
    if (expanded) {
        Row(
            modifier = railItemModifier
                .heightIn(min = CouiDimens.MinTouchTarget)
                .padding(horizontal = CouiDimens.Space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CouiRailIcon(item.icon, contentColor)
            Spacer(Modifier.width(CouiDimens.Space12))
            Text(
                text = item.label,
                kind = CouiTextKind.ItemTitle,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        Column(
            modifier = railItemModifier.padding(vertical = CouiDimens.Space8),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CouiDimens.Space4),
        ) {
            CouiRailIcon(item.icon, contentColor)
            Text(
                text = item.label,
                kind = CouiTextKind.GroupTitle,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 图标无条件跟随项目内容色着色；标签已承载语义，图标对 TalkBack 不单独报读。 */
@Composable
private fun CouiRailIcon(icon: ImageVector, color: Color) {
    Image(
        painter = rememberVectorPainter(icon),
        contentDescription = null,
        modifier = Modifier.size(CouiDimens.Space24),
        colorFilter = ColorFilter.tint(color),
    )
}
