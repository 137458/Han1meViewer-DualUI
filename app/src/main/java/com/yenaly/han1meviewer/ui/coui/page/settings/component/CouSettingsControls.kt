// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.settings.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.itos.coui.effect.couiToolbarFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.slider.Slider
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import kotlin.math.roundToInt

/**
 * 整数档位吸附：把滑块的浮点值落到 [step] 的整数倍并夹在区间内。
 *
 * 抽成纯函数是为了脱离组合环境做单测；COUI Slider 本身只提供浮点坐标。
 */
internal fun snapToStep(value: Float, range: IntRange, step: Int): Int {
    if (range.isEmpty()) return range.first
    val safeStep = step.coerceAtLeast(1)
    val snapped = (value / safeStep).roundToInt() * safeStep
    return snapped.coerceIn(range.first, range.last)
}

/** 顶栏文字操作：COUI 未提供顶栏文字按钮，按其胶囊几何 + 工具栏反馈拼装。 */
@Composable
fun CouiTopBarTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = CouiDimens.MinTouchTarget, minHeight = CouiDimens.MinTouchTarget)
            .clip(CouiCapsuleShape)
            .couiToolbarFeedback(CouiTheme.isDark, interaction, enabled = true)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = CouiDimens.Space12, vertical = CouiDimens.Space8),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, kind = CouiTextKind.ItemTitle, color = LocalCouiContentColor.current)
    }
}

/** 列表行末端的当前值文字，语义与 COUI 设置页一致。 */
@Composable
fun CouiSettingValueText(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier,
        text = text,
        kind = CouiTextKind.ItemValue,
        color = CouiTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * 带整数滑块的设置行。
 *
 * COUI 的 [com.itos.coui.layout.Item] 末端槽位太窄放不下滑块，因此这里按同一组
 * 行内留白（横向 16dp、纵向 10dp）自绘标题 + 说明 + 全宽滑块，几何与 [Item] 对齐。
 */
@Composable
fun CouiSettingSliderRow(
    title: String,
    summary: String,
    value: Int,
    valueRange: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    step: Int = 1,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space10),
    ) {
        Text(text = title, kind = CouiTextKind.ItemTitle)
        Text(
            text = summary,
            kind = CouiTextKind.ItemSummary,
            color = CouiTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            modifier = Modifier.fillMaxWidth().padding(top = CouiDimens.Space4),
            value = value.coerceIn(valueRange.first, valueRange.last).toFloat(),
            valueRange = valueRange.first.toFloat()..valueRange.last.toFloat(),
            onValueChange = { onValueChange(snapToStep(it, valueRange, step)) },
        )
    }
}
