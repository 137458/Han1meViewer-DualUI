package com.yenaly.han1meviewer.ui.checkin.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import java.time.LocalDate
import java.time.YearMonth
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * GitHub 风格年度热力图。
 *
 * @param year 目标年份
 * @param records 各日期打卡记录数
 * @param today 今天的日期
 * @param onYearChange 年份切换回调
 */
@Composable
internal fun YearContributionView(
    year: Int,
    records: Map<LocalDate, Int>,
    today: LocalDate,
    onYearChange: (Int) -> Unit,
) {
    val weeks = remember(year) { buildYearWeeks(year) }
    val monthFormat = stringResource(R.string.report_month_format)
    val monthLabels = remember(year) { buildMonthLabels(year, weeks, monthFormat) }
    val dayLabels = listOf(
        stringResource(R.string.mon), stringResource(R.string.tue),
        stringResource(R.string.wed), stringResource(R.string.thu),
        stringResource(R.string.fri), stringResource(R.string.sat),
        stringResource(R.string.sun)
    )
    val cellSize = 14.dp
    val cellPadding = 1.dp
    val columnWidth = cellSize + cellPadding * 2
    val labelColWidth = 24.dp
    val scrollState = rememberScrollState()

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HanimeIconButton(onClick = { onYearChange(year - 1) }) {
                Icon(
                    painterResource(R.drawable.previous_double_arrow_24),
                    stringResource(R.string.previous_year)
                )
            }
            Text(
                text = stringResource(R.string.report_year_format, year),
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.Bold
            )
            HanimeIconButton(
                onClick = { onYearChange(year + 1) },
                enabled = year < today.year
            ) {
                Icon(
                    painterResource(R.drawable.next_double_arrow_24),
                    stringResource(R.string.next_year)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(modifier = Modifier.horizontalScroll(scrollState)) {
            Row(
                modifier = Modifier.height(20.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Spacer(modifier = Modifier.width(labelColWidth))
                Box(modifier = Modifier.width(columnWidth * weeks.size)) {
                    monthLabels.forEach { (label, weekIdx) ->
                        Text(
                            text = label,
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier
                                .offset(x = columnWidth * weekIdx)
                                .width(columnWidth * 4)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            for (dayIdx in 0..6) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dayLabels[dayIdx],
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.width(labelColWidth),
                        textAlign = TextAlign.Center
                    )
                    weeks.forEach { week ->
                        val date = week.getOrNull(dayIdx)
                        val count = date?.let { records[it] } ?: 0
                        val level = getContributionLevel(count)
                        val isToday = date == today
                        Box(
                            modifier = Modifier
                                .size(cellSize)
                                .padding(cellPadding)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (count > 0) contributionColors()[level]
                                    else MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.25f)
                                )
                                .then(
                                    if (isToday) Modifier.border(
                                        1.5.dp,
                                        MiuixTheme.colorScheme.primary,
                                        RoundedCornerShape(2.dp)
                                    ) else Modifier
                                )
                        )
                    }
                }
            }
        }
    }
}

/**
 * 月度打卡网格视图。
 *
 * @param year 目标年份
 * @param month 目标月份
 * @param records 各日期打卡记录数
 * @param today 今天的日期
 * @param onYearChange 年份切换回调
 * @param onMonthChange 月份切换回调
 */
@Composable
internal fun MonthContributionView(
    year: Int,
    month: Int,
    records: Map<LocalDate, Int>,
    today: LocalDate,
    onYearChange: (Int) -> Unit,
    onMonthChange: (Int) -> Unit,
) {
    val yearMonth = YearMonth.of(year, month)
    val daysInMonth = yearMonth.lengthOfMonth()
    val firstDayOfWeek = yearMonth.atDay(1).dayOfWeek.value
    val dayLabels = listOf(
        stringResource(R.string.mon), stringResource(R.string.tue),
        stringResource(R.string.wed), stringResource(R.string.thu),
        stringResource(R.string.fri), stringResource(R.string.sat),
        stringResource(R.string.sun)
    )

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HanimeIconButton(onClick = {
                if (month == 1) {
                    onYearChange(year - 1)
                    onMonthChange(12)
                } else {
                    onMonthChange(month - 1)
                }
            }) {
                Icon(
                    painterResource(R.drawable.previous_double_arrow_24),
                    stringResource(R.string.previous_month)
                )
            }
            Text(
                text = stringResource(R.string.report_year_month_format, year, month),
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.Bold
            )
            HanimeIconButton(
                onClick = {
                    val now = YearMonth.now()
                    val current = YearMonth.of(year, month)
                    if (current.isBefore(now)) {
                        if (month == 12) {
                            onYearChange(year + 1)
                            onMonthChange(1)
                        } else {
                            onMonthChange(month + 1)
                        }
                    }
                },
                enabled = YearMonth.of(year, month).isBefore(YearMonth.now())
            ) {
                Icon(
                    painterResource(R.drawable.next_double_arrow_24),
                    stringResource(R.string.next_month)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            dayLabels.forEach { day ->
                Text(
                    text = day,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            userScrollEnabled = false,
            enableItemAnimation = false,
            modifier = Modifier
                .fillMaxWidth()
                .height(((firstDayOfWeek - 1 + daysInMonth + 6) / 7 * 52).dp)
        ) {
            items(firstDayOfWeek - 1, key = { "empty-$it" }) {
                Spacer(modifier = Modifier.size(48.dp))
            }
            items(daysInMonth, key = { "day-${yearMonth.atDay(it + 1)}" }) { day ->
                val date = yearMonth.atDay(day + 1)
                val count = records[date] ?: 0
                val level = getContributionLevel(count)
                val isToday = date == today
                val cellBg = if (count > 0) contributionColors()[level]
                else MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.25f)

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .padding(3.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(cellBg)
                        .then(
                            if (isToday) Modifier.border(
                                2.dp,
                                MiuixTheme.colorScheme.primary,
                                RoundedCornerShape(8.dp)
                            ) else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = (day + 1).toString(),
                            style = MiuixTheme.textStyles.footnote1,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (count > 0)
                                MiuixTheme.colorScheme.onPrimaryContainer
                            else
                                MiuixTheme.colorScheme.onSurface
                        )
                        if (count > 0) {
                            Text(
                                text = stringResource(R.string.checkin_count_format, count),
                                fontSize = 10.sp,
                                color = MiuixTheme.colorScheme.primary.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 热力图图例，展示颜色与打卡次数的对应关系。
 */
@Composable
internal fun ContributionLegend() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.report_legend_less),
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
        Spacer(modifier = Modifier.width(4.dp))
        contributionColors().forEach { color ->
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .padding(1.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (color == Color.Transparent)
                            MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.25f)
                        else color
                    )
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.report_legend_more),
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}

@Preview
@Composable
private fun PreviewContributionLegend() {
    ContributionLegend()
}
