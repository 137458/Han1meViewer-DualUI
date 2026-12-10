// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.component

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.chip.ChipTabRow
import com.itos.coui.chip.CouiChipTabItem
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.input.CouiHapticFeedback
import com.itos.coui.input.performCouiHapticFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme

/** 胶囊最小宽度：保证单字标签也有足够的点击宽度。 */
private val CouiChipMinWidth = 52.dp

/**
 * 分类栏选中下标归一化：[ChipTabRow] 要求选中项必须属于当前列表，
 * 越界或空列表会导致 require 崩溃，因此这里先做一次纯计算。
 */
internal fun couiChipSelectedIndex(size: Int, requested: Int): Int = when {
    size <= 0 -> -1
    requested in 0 until size -> requested
    else -> 0
}

/**
 * 单行受控单选分类栏。
 *
 * API 34 起使用 COUI 玻璃分类栏；低于该版本 [ChipTabRow] 依赖 RuntimeShader，
 * 降级为同几何的实心胶囊行（见 CouiChipPill），选中/回调语义保持一致。
 *
 * [backdrop] 必须是分类栏之外的真实采样源（页面正文节点）。玻璃只采样它，分类栏不再自铺
 * 一层不透明背景——那既挡住正文，又只给玻璃一个纯色。没有采样源时退到实心胶囊行，
 * 与 [CouiTag] 的理由一致：宁可实心，也不让玻璃退化成纯色块。
 */
@Composable
fun CouiChipRow(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: CouiBackdrop? = null,
) {
    if (items.isEmpty()) return
    val index = couiChipSelectedIndex(items.size, selectedIndex)
    if (Build.VERSION.SDK_INT >= CouiMaterialTier.FLOATING_MIN_SDK && backdrop != null) {
        CouiChipRowFloating(items, index, onSelect, backdrop, modifier)
    } else {
        CouiChipRowFlat(items, index, onSelect, modifier)
    }
}

@RequiresApi(34)
@Composable
private fun CouiChipRowFloating(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: CouiBackdrop,
    modifier: Modifier,
) {
    // 选中态显式传强调色：库默认 null = 保留中性玻璃，会和 API < 34 的强调色实心胶囊、
    // 以及底栏 CouiFloatingBar 的选中色对不上。
    val scheme = CouiTheme.colorScheme
    // 分类切换走 COUI 触感通道，与底栏 CouiFloatingBar 同一条反馈。
    val view = LocalView.current
    ChipTabRow(
        modifier = modifier.fillMaxWidth(),
        items = remember(items) {
            items.mapIndexed { index, label -> CouiChipTabItem(index, label) }
        },
        selectedKey = selectedIndex,
        onSelectedKeyChange = { key ->
            (key as? Int)?.let { index ->
                view.performCouiHapticFeedback(CouiHapticFeedback.Switch, enabled = true)
                onSelect(index)
            }
        },
        backdrop = backdrop,
        selectedColor = scheme.accent,
        selectedContentColor = scheme.onAccent,
    )
}

@Composable
private fun CouiChipRowFlat(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = CouiDimens.Space8),
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
    ) {
        items.forEachIndexed { index, label ->
            CouiChipPill(
                label = label,
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
            )
        }
    }
}

/**
 * 标签：COUI 胶囊几何 + 主题色；[onClick] 非空时才是可点的单选标签。
 *
 * API 34 起 COUI 的 ChipTab 需要背景采样源，单标签通常叠在任意内容上，
 * 没有可靠的不透明源，因此这里统一用实心胶囊，避免玻璃材质退化成纯色块。
 */
@Composable
fun CouiTag(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    CouiChipPill(label = text, selected = selected, modifier = modifier, onClick = onClick)
}

/** 实心胶囊：分类项与标签共用同一几何（48dp 触达高度、胶囊圆角、强调色选中）。 */
@Composable
private fun CouiChipPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val scheme = CouiTheme.colorScheme
    val view = LocalView.current
    // selectable 已带选中语义，但不可点标签（纯展示）同样要能报读选中态，这里统一补一次。
    val selectedState = selected
    val click = if (onClick != null) {
        Modifier
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = {
                    // 可点胶囊（分类降级行 / 可选标签）的切换触感，与浮动分类栏同一条反馈。
                    view.performCouiHapticFeedback(CouiHapticFeedback.Switch, enabled = true)
                    onClick()
                },
            )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            // 触达区不低于 48dp：可点胶囊与纯展示标签共用同一几何，避免出现两种高度。
            .defaultMinSize(minWidth = CouiChipMinWidth, minHeight = CouiDimens.MinTouchTarget)
            .clip(CouiCapsuleShape)
            .background(if (selected) scheme.accent else scheme.container)
            .then(click)
            // 限定接收者：外层同名参数 selected 会遮蔽 SemanticsPropertyReceiver.selected
            .semantics { this.selected = selectedState }
            .padding(horizontal = CouiDimens.Space12, vertical = CouiDimens.Space6),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            kind = CouiTextKind.Search,
            color = if (selected) scheme.onAccent else scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
