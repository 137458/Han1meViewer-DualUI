// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.checkin

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.checkin.viewmodel.MonthlyStats
import com.yenaly.han1meviewer.ui.coui.component.CouiCard
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiTopBarAction
import com.yenaly.han1meviewer.ui.coui.component.CouiTopBarTextAction
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.logic.entity.CheckInType
import com.yenaly.han1meviewer.ui.checkin.screen.buildMonthLabels
import com.yenaly.han1meviewer.ui.checkin.screen.buildYearWeeks
import com.yenaly.han1meviewer.ui.checkin.screen.contributionColors
import com.yenaly.han1meviewer.ui.checkin.screen.getContributionLevel
import com.yenaly.han1meviewer.ui.checkin.screen.typeEmoji
import java.time.LocalDate
import java.time.YearMonth

/**
 * COUI 贡献报表弹窗：年/月热力图、区间统计与类型分布。
 *
 * 数据、年份加载与全屏切换沿用 HyperOS 版；渲染换成 COUI 顶栏、卡片与网格。
 */
@Composable
fun CouiContributionReportDialog(
    selectedYear: Int,
    viewMode: String,
    selectedMonth: Int,
    yearRecords: Map<LocalDate, Int>,
    yearStats: MonthlyStats,
    yearMonthlyStats: Map<Int, MonthlyStats>,
    onYearChange: (Int) -> Unit,
    onViewModeChange: (String) -> Unit,
    onMonthChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    isFullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
    onLoadYearRecords: (Int) -> Unit,
) {
    val today = LocalDate.now()
    val scheme = CouiTheme.colorScheme

    LaunchedEffect(selectedYear) {
        onLoadYearRecords(selectedYear)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // 独立窗口页面：CouiScaffold 的顶栏自带 windowInsetsPadding(systemBars ∪ displayCutout)，
        // 返回的 padding top 已含状态栏高度，正文再让出这段 padding 即可，
        // 页面无需也不应再写 statusBarsPadding（同一子树重复让出只会得到 0）。
        CouiScaffold(
            modifier = Modifier.fillMaxSize(),
            title = stringResource(R.string.checkin_report),
            onBack = onDismiss,
            actions = {
                CouiTopBarTextAction(
                    text = stringResource(R.string.report_year),
                    onClick = { onViewModeChange("year") },
                    color = if (viewMode == "year") scheme.accent else scheme.onSurface,
                )
                CouiTopBarTextAction(
                    text = stringResource(R.string.report_month),
                    onClick = { onViewModeChange("month") },
                    color = if (viewMode == "month") scheme.accent else scheme.onSurface,
                )
                CouiTopBarAction(
                    iconRes = R.drawable.baseline_screen_rotation_24,
                    contentDescription = if (isFullscreen) {
                        stringResource(R.string.report_portrait)
                    } else {
                        stringResource(R.string.report_landscape)
                    },
                    onClick = onToggleFullscreen,
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = CouiDimens.PageHorizontalMargin),
            ) {
                if (viewMode == "year") {
                    CouiYearContributionView(
                        year = selectedYear,
                        records = yearRecords,
                        today = today,
                        onYearChange = onYearChange,
                    )
                } else {
                    CouiMonthContributionView(
                        year = selectedYear,
                        month = selectedMonth,
                        records = yearRecords,
                        today = today,
                        onYearChange = onYearChange,
                        onMonthChange = onMonthChange,
                    )
                }

                Spacer(Modifier.height(CouiDimens.Space16))

                val filteredRecords = if (viewMode == "year") {
                    yearRecords.filterKeys { it.year == selectedYear }
                } else {
                    yearRecords.filterKeys {
                        it.year == selectedYear && it.monthValue == selectedMonth
                    }
                }
                val totalCount = filteredRecords.values.sum()
                val totalDays = filteredRecords.count { it.value > 0 }
                val maxDay = filteredRecords.maxByOrNull { it.value }?.value ?: 0

                if (totalDays > 0) {
                    CouiCard(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            CouiReportStat(
                                label = stringResource(R.string.report_total),
                                value = totalCount.toString(),
                            )
                            CouiReportStat(
                                label = stringResource(R.string.report_days),
                                value = totalDays.toString(),
                            )
                            CouiReportStat(
                                label = stringResource(R.string.report_max_day),
                                value = maxDay.toString(),
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.height(CouiDimens.Space24))
                    CouiText(
                        text = stringResource(R.string.report_no_data),
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }

                // 月视图只展示所选月份的类型分布，全年统计会让分布与上方按月过滤的总数对不上
                val stats = if (viewMode == "year") {
                    yearStats
                } else {
                    yearMonthlyStats[selectedMonth] ?: MonthlyStats()
                }
                if (stats.typeCounts.isNotEmpty()) {
                    Spacer(Modifier.height(CouiDimens.Space12))
                    CouiCard(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            stats.typeCounts.entries
                                .sortedByDescending { it.value }
                                .take(5)
                                .forEach { (type, count) ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CouiText(text = typeEmoji(type), kind = CouiTextKind.ItemTitle)
                                        CouiText(text = count.toString(), kind = CouiTextKind.ItemValue)
                                        CouiText(
                                            text = stringResource(
                                                CheckInType.fromDisplayName(type).displayNameRes
                                            ),
                                            kind = CouiTextKind.ItemSummary,
                                            color = scheme.onSurfaceVariant,
                                        )
                                    }
                                }
                        }
                    }
                }

                Spacer(Modifier.height(CouiDimens.Space12))
                CouiContributionLegend()
                Spacer(Modifier.height(CouiDimens.Space24))
            }
        }
    }
}

/** GitHub 风格年度热力图。 */
@Composable
private fun CouiYearContributionView(
    year: Int,
    records: Map<LocalDate, Int>,
    today: LocalDate,
    onYearChange: (Int) -> Unit,
) {
    val scheme = CouiTheme.colorScheme
    val weeks = remember(year) { buildYearWeeks(year) }
    val monthFormat = stringResource(R.string.report_month_format)
    val monthLabels = remember(year) { buildMonthLabels(year, weeks, monthFormat) }
    val dayLabels = listOf(
        stringResource(R.string.mon), stringResource(R.string.tue),
        stringResource(R.string.wed), stringResource(R.string.thu),
        stringResource(R.string.fri), stringResource(R.string.sat),
        stringResource(R.string.sun),
    )
    val cellSize = CouiDimens.Space14
    val cellPadding = CouiDimens.Space1
    val columnWidth = cellSize + cellPadding * 2
    val labelColWidth = CouiDimens.Space24
    val scrollState = rememberScrollState()

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CouiArrowButton(
                iconRes = R.drawable.previous_double_arrow_24,
                contentDescription = stringResource(R.string.previous_year),
                onClick = { onYearChange(year - 1) },
            )
            CouiText(text = stringResource(R.string.report_year_format, year), kind = CouiTextKind.ItemTitle)
            CouiArrowButton(
                iconRes = R.drawable.next_double_arrow_24,
                contentDescription = stringResource(R.string.next_year),
                enabled = year < today.year,
                onClick = { onYearChange(year + 1) },
            )
        }

        Spacer(Modifier.height(CouiDimens.Space12))

        Column(modifier = Modifier.horizontalScroll(scrollState)) {
            Row(modifier = Modifier.height(CouiDimens.Space20), verticalAlignment = Alignment.Bottom) {
                Spacer(Modifier.width(labelColWidth))
                Box(modifier = Modifier.width(columnWidth * weeks.size)) {
                    monthLabels.forEach { (label, weekIdx) ->
                        CouiText(
                            text = label,
                            kind = CouiTextKind.ItemSummary,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Start,
                            modifier = Modifier
                                .offset(x = columnWidth * weekIdx)
                                .width(columnWidth * 4),
                        )
                    }
                }
            }

            Spacer(Modifier.height(CouiDimens.Space4))

            for (dayIdx in 0..6) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CouiText(
                        text = dayLabels[dayIdx],
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.width(labelColWidth),
                        textAlign = TextAlign.Center,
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
                                .clip(CouiShape(CouiDimens.Space2, 3f))
                                .background(
                                    if (count > 0) contributionColors()[level]
                                    else scheme.container.copy(alpha = 0.5f)
                                )
                                .then(
                                    if (isToday) {
                                        Modifier.border(1.5.dp, scheme.accent, CouiShape(CouiDimens.Space2, 3f))
                                    } else {
                                        Modifier
                                    }
                                ),
                        )
                    }
                }
            }
        }
    }
}

/** 月度热力图。 */
@Composable
private fun CouiMonthContributionView(
    year: Int,
    month: Int,
    records: Map<LocalDate, Int>,
    today: LocalDate,
    onYearChange: (Int) -> Unit,
    onMonthChange: (Int) -> Unit,
) {
    val scheme = CouiTheme.colorScheme
    val yearMonth = YearMonth.of(year, month)
    val daysInMonth = yearMonth.lengthOfMonth()
    val firstDayOfWeek = yearMonth.atDay(1).dayOfWeek.value
    val dayLabels = listOf(
        stringResource(R.string.mon), stringResource(R.string.tue),
        stringResource(R.string.wed), stringResource(R.string.thu),
        stringResource(R.string.fri), stringResource(R.string.sat),
        stringResource(R.string.sun),
    )

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CouiArrowButton(
                iconRes = R.drawable.previous_double_arrow_24,
                contentDescription = stringResource(R.string.previous_month),
                onClick = {
                    if (month == 1) {
                        onYearChange(year - 1)
                        onMonthChange(12)
                    } else {
                        onMonthChange(month - 1)
                    }
                },
            )
            CouiText(
                text = stringResource(R.string.report_year_month_format, year, month),
                kind = CouiTextKind.ItemTitle,
            )
            CouiArrowButton(
                iconRes = R.drawable.next_double_arrow_24,
                contentDescription = stringResource(R.string.next_month),
                enabled = YearMonth.of(year, month).isBefore(YearMonth.now()),
                onClick = {
                    val now = YearMonth.now()
                    if (YearMonth.of(year, month).isBefore(now)) {
                        if (month == 12) {
                            onYearChange(year + 1)
                            onMonthChange(1)
                        } else {
                            onMonthChange(month + 1)
                        }
                    }
                },
            )
        }

        Spacer(Modifier.height(CouiDimens.Space12))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            dayLabels.forEach { day ->
                CouiText(
                    text = day,
                    kind = CouiTextKind.ItemSummary,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = CouiDimens.Space4),
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            userScrollEnabled = false,
            enableItemAnimation = false,
            modifier = Modifier
                .fillMaxWidth()
                .height(((firstDayOfWeek - 1 + daysInMonth + 6) / 7 * 52).dp),
        ) {
            items(firstDayOfWeek - 1, key = { "empty-$it" }) {
                Spacer(modifier = Modifier.size(48.dp))
            }
            items(daysInMonth, key = { "day-${yearMonth.atDay(it + 1)}" }) { day ->
                val date = yearMonth.atDay(day + 1)
                val count = records[date] ?: 0
                val level = getContributionLevel(count)
                val isToday = date == today
                val cellBg = if (count > 0) contributionColors()[level] else scheme.container.copy(alpha = 0.5f)
                val shape = CouiShape(CouiDimens.Space8, 3f)

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .padding(CouiDimens.Space3)
                        .clip(shape)
                        .background(cellBg)
                        .then(
                            if (isToday) Modifier.border(CouiDimens.Space2, scheme.accent, shape) else Modifier
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CouiText(
                            text = (day + 1).toString(),
                            kind = CouiTextKind.ItemSummary,
                            color = if (isToday || count > 0) scheme.accent else scheme.onSurface,
                        )
                        if (count > 0) {
                            CouiText(
                                text = stringResource(R.string.checkin_count_format, count),
                                kind = CouiTextKind.ItemSummary,
                                color = scheme.accent.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 热力图图例。 */
@Composable
private fun CouiContributionLegend() {
    val scheme = CouiTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CouiText(
            text = stringResource(R.string.report_legend_less),
            kind = CouiTextKind.ItemSummary,
            color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(CouiDimens.Space4))
        contributionColors().forEach { color ->
            Box(
                modifier = Modifier
                    .size(CouiDimens.Space14)
                    .padding(CouiDimens.Space1)
                    .clip(CouiShape(CouiDimens.Space2, 3f))
                    .background(
                        if (color == Color.Transparent) scheme.container.copy(alpha = 0.5f) else color
                    ),
            )
        }
        Spacer(Modifier.width(CouiDimens.Space4))
        CouiText(
            text = stringResource(R.string.report_legend_more),
            kind = CouiTextKind.ItemSummary,
            color = scheme.onSurfaceVariant,
        )
    }
}

/** 统计列：数值 + 说明。 */
@Composable
private fun CouiReportStat(label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space2),
    ) {
        CouiText(text = value, kind = CouiTextKind.ItemTitle)
        CouiText(
            text = label,
            kind = CouiTextKind.ItemSummary,
            color = CouiTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 年/月切换箭头：COUI 胶囊按压反馈，禁用时降低不透明度。 */
@Composable
private fun CouiArrowButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(CouiDimens.MinTouchTarget)
            .clip(CouiCapsuleShape)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(CouiDimens.Space24),
            colorFilter = ColorFilter.tint(
                CouiTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f)
            ),
        )
    }
}
