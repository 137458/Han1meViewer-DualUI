// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.checkin

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import java.time.LocalDate
import java.time.YearMonth

/**
 * COUI 月历网格：展示指定月份的日期格，区分已打卡/今天/未来三种状态。
 *
 * 交互与 HyperOS 版一致（点击录入、长按清除），外观改用 COUI 的强调色与超椭圆圆角。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CouiCalendarGrid(
    yearMonth: YearMonth,
    records: Map<LocalDate, Int>,
    today: LocalDate,
    onDateClick: (LocalDate) -> Unit,
    onDateLongClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = CouiTheme.colorScheme
    val firstDayOfMonth = yearMonth.atDay(1)
    val daysInMonth = yearMonth.lengthOfMonth()
    val firstDayOfWeek = firstDayOfMonth.dayOfWeek.value
    val cellShape = CouiShape(CouiDimens.Space10, 3f)

    LazyVerticalGrid(
        columns = GridCells.Fixed(7),
        userScrollEnabled = false,
        enableItemAnimation = false,
        modifier = modifier.fillMaxWidth(),
    ) {
        item(span = { GridItemSpan(7) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                listOf(
                    stringResource(R.string.mon), stringResource(R.string.tue),
                    stringResource(R.string.wed), stringResource(R.string.thu),
                    stringResource(R.string.fri), stringResource(R.string.sat),
                    stringResource(R.string.sun),
                ).forEach { day ->
                    CouiText(
                        text = day,
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = CouiDimens.Space8),
                    )
                }
            }
        }

        items(firstDayOfWeek - 1, key = { "empty-$it" }) {
            Spacer(modifier = Modifier.size(48.dp))
        }

        items(daysInMonth, key = { "day-${yearMonth.atDay(it + 1)}" }) { day ->
            val date = yearMonth.atDay(day + 1)
            val count = records[date] ?: 0
            val isToday = date == today
            val transition = updateTransition(targetState = count > 0, label = "check")

            val bgColor by transition.animateColor(label = "bg") { checked ->
                when {
                    checked -> scheme.accent.copy(alpha = 0.18f)
                    isToday -> scheme.container
                    else -> Color.Transparent
                }
            }
            val borderColor by transition.animateColor(label = "border") { checked ->
                when {
                    isToday -> scheme.accent
                    checked -> scheme.accent.copy(alpha = 0.4f)
                    else -> scheme.outlineVariant.copy(alpha = 0.4f)
                }
            }

            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .padding(CouiDimens.Space2)
                    .clip(cellShape)
                    .background(bgColor)
                    .border(
                        width = if (isToday) CouiDimens.Space2 else CouiDimens.Space1,
                        color = borderColor,
                        shape = cellShape,
                    )
                    .couiButtonFeedback(CouiTheme.isDark, interaction)
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = { onDateClick(date) },
                        onLongClick = { onDateLongClick(date) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CouiText(
                        text = (day + 1).toString(),
                        kind = CouiTextKind.ItemValue,
                        color = if (isToday || count > 0) scheme.accent else scheme.onSurface,
                    )
                    if (count > 0) {
                        CouiText(
                            text = "x$count",
                            kind = CouiTextKind.ItemSummary,
                            color = scheme.accent.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }
    }
}
