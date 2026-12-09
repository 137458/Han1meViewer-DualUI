// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.effect.couiNavigationFeedback
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme

/** 悬浮条项目：key 在同一栏内唯一，图标由调用方提供。 */
data class CouiBarItem(val key: Any, val label: String, val icon: ImageVector)

/** key 列表 → 选中下标；找不到（含 selectedKey 为 null）返回 -1，重复 key 取首个。 */
internal fun couiBarSelectedIndex(keys: List<Any>, selectedKey: Any?): Int =
    keys.indexOfFirst { it == selectedKey }

/**
 * 悬浮胶囊条。
 *
 * API 34 起直接装配 COUI 底栏（玻璃胶囊 + 融球反馈）；低于该版本底栏材质依赖
 * RuntimeShader，降级为同几何的实心胶囊条，选中态仍用强调色。
 * 选中项以 [CouiTheme] 的 accent 着色，未选中项用 onSurfaceVariant。
 */
@Composable
fun CouiFloatingBar(
    items: List<CouiBarItem>,
    selectedKey: Any?,
    onSelect: (Any) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val index = couiBarSelectedIndex(items.map { it.key }, selectedKey)
    // COUI 底栏要求选中下标必须有效，未命中时回落到首项，避免 require 崩溃。
    val selectedIndex = if (index in items.indices) index else 0
    if (Build.VERSION.SDK_INT >= 34) {
        CouiFloatingBarFloating(items, selectedIndex, onSelect, modifier)
    } else {
        CouiFloatingBarFlat(items, selectedIndex, onSelect, modifier)
    }
}

@RequiresApi(34)
@Composable
private fun CouiFloatingBarFloating(
    items: List<CouiBarItem>,
    selectedIndex: Int,
    onSelect: (Any) -> Unit,
    modifier: Modifier,
) {
    // 底栏材质要采样同级不透明源；与分类栏同样自备一块页面底色节点。
    val backdrop = rememberCouiBackdrop()
    val scheme = CouiTheme.colorScheme
    Box(modifier.fillMaxWidth()) {
        Box(Modifier.matchParentSize().couiBackdrop(backdrop).background(scheme.background))
        NavigationBar(
            modifier = Modifier.fillMaxWidth(),
            backdrop = backdrop,
            items = items.map { CouiNavigationItem(title = it.label, icon = it.icon) },
            selectedIndex = selectedIndex,
            selectedColor = scheme.accent,
            unselectedColor = scheme.onSurfaceVariant,
            onSelection = { index -> onSelect(items[index].key) },
        )
    }
}

@Composable
private fun CouiFloatingBarFlat(
    items: List<CouiBarItem>,
    selectedIndex: Int,
    onSelect: (Any) -> Unit,
    modifier: Modifier,
) {
    val scheme = CouiTheme.colorScheme
    val dark = CouiTheme.isDark
    Row(
        modifier = modifier
            .fillMaxWidth()
            // API 34 以下的实心降级条没有 COUI NavigationBar 的内建手势避让，这里补上。
            .navigationBarsPadding()
            .padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space16)
            .shadow(CouiDimens.Space12, CouiCapsuleShape, clip = false)
            .background(scheme.container, CouiCapsuleShape)
            .clip(CouiCapsuleShape)
            .padding(horizontal = CouiDimens.Space12, vertical = CouiDimens.Space6),
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            val interaction = remember(item.key) { MutableInteractionSource() }
            val contentColor = if (selected) scheme.accent else scheme.onSurfaceVariant
            Column(
                modifier = Modifier
                    .weight(1f)
                    // 单项按 48dp 最小触达区排布；图标对 TalkBack 无意义，标签由合并语义报读。
                    .height(CouiDimens.MinTouchTarget)
                    .clip(CouiShape(CouiDimens.Space16, 3f))
                    .couiNavigationFeedback(dark, interaction)
                    .selectable(
                        selected = selected,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(item.key) },
                    )
                    .padding(top = CouiDimens.Space4),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top,
            ) {
                Image(
                    painter = rememberVectorPainter(item.icon),
                    contentDescription = null,
                    modifier = Modifier.size(CouiDimens.Space24),
                    colorFilter = ColorFilter.tint(contentColor),
                )
                Text(
                    text = item.label,
                    kind = CouiTextKind.Search,
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}
