// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.effect.couiNavigationFeedback
import com.itos.coui.input.CouiHapticFeedback
import com.itos.coui.input.performCouiHapticFeedback
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import kotlin.math.roundToInt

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
 *
 * [visible] 承载显隐：API 34 起交给 COUI [NavigationBar] 的缩放动画，槽位高度保持不变；
 * 降级条整条移出窗口，同样不改测量高度，正文与正文底部留白都不会随显隐重排。
 * [backdrop] 是正文层的采样源句柄（见 [rememberCouiBodyBackdrop]），玻璃材质只采样它，
 * 底栏自身不再铺不透明背景。没有采样源时退到实心条，避免把纯色节点当成采样源
 * （玻璃会退化成纯色块）。
 */
@Composable
fun CouiFloatingBar(
    items: List<CouiBarItem>,
    selectedKey: Any?,
    onSelect: (Any) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    backdrop: CouiBodyBackdropHandle? = null,
) {
    if (items.isEmpty()) return
    val keys = remember(items) { items.map { it.key } }
    val index = couiBarSelectedIndex(keys, selectedKey)
    // COUI 底栏的 selectedIndex 必须在 items 内（库内 require 会直接抛），表达不了「无选中」。
    // selectedKey 未命中时不回落到首项：那会把首页高亮成当前页，与 HyperOS 分支
    // （selected = selectedDestination == destination，无命中则谁都不高亮）行为不一致。
    // 这里改用库的 visible 显隐：整栏缩到最小并停用交互，槽位高度不变，正文不重排。
    val barVisible = visible && index in items.indices
    val selectedIndex = if (index in items.indices) index else 0
    val resolvedBackdrop = backdrop?.backdrop
    if (Build.VERSION.SDK_INT >= CouiMaterialTier.FLOATING_MIN_SDK && resolvedBackdrop != null) {
        CouiFloatingBarFloating(items, selectedIndex, onSelect, barVisible, resolvedBackdrop, modifier)
    } else {
        CouiFloatingBarFlat(items, selectedIndex, onSelect, barVisible, modifier)
    }
}

@RequiresApi(34)
@Composable
private fun CouiFloatingBarFloating(
    items: List<CouiBarItem>,
    selectedIndex: Int,
    onSelect: (Any) -> Unit,
    visible: Boolean,
    backdrop: CouiBackdrop,
    modifier: Modifier,
) {
    val scheme = CouiTheme.colorScheme
    // 选中切换走 COUI 触感通道（ROM 不支持时库内直接返回 false，不抛错）。
    val view = LocalView.current
    NavigationBar(
        modifier = modifier.fillMaxWidth(),
        backdrop = backdrop,
        items = remember(items) {
            items.map { CouiNavigationItem(title = it.label, icon = it.icon) }
        },
        selectedIndex = selectedIndex,
        visible = visible,
        selectedColor = scheme.accent,
        unselectedColor = scheme.onSurfaceVariant,
        onSelection = { index ->
            view.performCouiHapticFeedback(CouiHapticFeedback.Switch, enabled = true)
            onSelect(items[index].key)
        },
    )
}

@Composable
private fun CouiFloatingBarFlat(
    items: List<CouiBarItem>,
    selectedIndex: Int,
    onSelect: (Any) -> Unit,
    visible: Boolean,
    modifier: Modifier,
) {
    val scheme = CouiTheme.colorScheme
    val dark = CouiTheme.isDark
    // 降级条同样给选中切换补 COUI 触感，两档 API 的手感保持一致。
    val view = LocalView.current
    // 实心降级条没有库内显隐动画：隐藏时整条移出窗口底部，只改放置位置、不改测量高度。
    val slideFraction by animateFloatAsState(
        targetValue = if (visible) 0f else 1f,
        label = "couiBottomBarSlide",
    )
    var heightPx by remember { mutableIntStateOf(0) }
    val bottomMargin = if (WindowInsets.tappableElement.getBottom(LocalDensity.current) > 0) {
        0.dp
    } else {
        CouiDimens.Space8
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            // 量在位移之前：位移只改放置，量到的仍是含系统栏留白的完整高度。
            .onSizeChanged { size -> heightPx = size.height }
            .offset { IntOffset(0, (slideFraction * heightPx).roundToInt()) }
            // API 34 以下的实心降级条对齐 COUI NavigationBar 的安全区避让策略（T-a-06）：
            // 按 tappableElement 消费水平与底部安全区；三键导航栏不额外加底距，手势条补 Space8。
            .windowInsetsPadding(
                WindowInsets.tappableElement.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            )
            .padding(
                start = CouiDimens.Space16,
                end = CouiDimens.Space16,
                top = CouiDimens.Space16,
                bottom = CouiDimens.Space16 + bottomMargin,
            )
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
                        onClick = {
                            view.performCouiHapticFeedback(CouiHapticFeedback.Switch, enabled = true)
                            onSelect(item.key)
                        },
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
