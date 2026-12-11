// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.settings.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.itos.coui.slider.Slider
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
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
    summaryForValue: ((Int) -> String)? = null,
) {
    val clampedValue = value.coerceIn(valueRange.first, valueRange.last)
    // 拖动期间保持与 Slider 一致的原始浮点值避免 motion.syncValue 误判外部改值，
    // 展示与抬手提交时再吸附到整数步进（T-e-57）
    var draftRaw by remember(clampedValue) { mutableFloatStateOf(clampedValue.toFloat()) }
    var hasPendingCommit by remember(clampedValue) { mutableStateOf(false) }
    val draftSnapped = snapToStep(draftRaw, valueRange, step)
    val resolvedSummary = summaryForValue?.invoke(draftSnapped) ?: summary

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space10),
    ) {
        Text(text = title, kind = CouiTextKind.ItemTitle)
        Text(
            text = resolvedSummary,
            kind = CouiTextKind.ItemSummary,
            color = CouiTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            modifier = Modifier.fillMaxWidth().padding(top = CouiDimens.Space4),
            value = draftRaw,
            valueRange = valueRange.first.toFloat()..valueRange.last.toFloat(),
            onValueChange = { raw ->
                draftRaw = raw
                hasPendingCommit = true
            },
            onValueChangeFinished = {
                if (hasPendingCommit) {
                    hasPendingCommit = false
                    val committed = snapToStep(draftRaw, valueRange, step)
                    draftRaw = committed.toFloat()
                    if (committed != clampedValue) {
                        onValueChange(committed)
                    }
                }
            },
        )
    }
}
