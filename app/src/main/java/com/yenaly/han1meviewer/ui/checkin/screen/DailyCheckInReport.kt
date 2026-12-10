package com.yenaly.han1meviewer.ui.checkin.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.CheckInType
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.checkin.viewmodel.MonthlyStats
import java.time.LocalDate
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 贡献报表弹窗。以日历热力图形式展示年/月打卡分布。
 *
 * @param selectedYear 当前选择的年份
 * @param viewMode 视图模式 "year" 或 "month"
 * @param selectedMonth 当前选择的月份
 * @param yearRecords 年度打卡记录
 * @param yearStats 年度统计数据
 * @param yearMonthlyStats 按月份拆分的年度统计，月视图用它避免显示全年类型分布
 * @param onYearChange 年份变更回调
 * @param onViewModeChange 视图模式变更回调
 * @param onMonthChange 月份变更回调
 * @param onDismiss 关闭弹窗回调
 * @param isFullscreen 是否全屏显示
 * @param onToggleFullscreen 全屏切换回调
 * @param onLoadYearRecords 加载指定年份记录的回调
 */
@Composable
fun ContributionReportDialog(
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

    LaunchedEffect(selectedYear) {
        onLoadYearRecords(selectedYear)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        HanimeScaffold(
            modifier = Modifier.fillMaxSize(),
            title = stringResource(R.string.checkin_report),
            onBack = onDismiss,
            actions = {
                TextButton(
                    text = stringResource(R.string.report_year),
                    onClick = { onViewModeChange("year") },
                    colors = ButtonDefaults.textButtonColors(
                        color = Color.Transparent,
                        textColor = if (viewMode == "year") MiuixTheme.colorScheme.primary
                        else MiuixTheme.colorScheme.onSurface,
                    ),
                    textStyle = MiuixTheme.textStyles.button.copy(
                        fontWeight = if (viewMode == "year") FontWeight.Bold else FontWeight.Normal,
                    ),
                )
                TextButton(
                    text = stringResource(R.string.report_month),
                    onClick = { onViewModeChange("month") },
                    colors = ButtonDefaults.textButtonColors(
                        color = Color.Transparent,
                        textColor = if (viewMode == "month") MiuixTheme.colorScheme.primary
                        else MiuixTheme.colorScheme.onSurface,
                    ),
                    textStyle = MiuixTheme.textStyles.button.copy(
                        fontWeight = if (viewMode == "month") FontWeight.Bold else FontWeight.Normal,
                    ),
                )
                HanimeIconButton(
                    onClick = onToggleFullscreen,
                    backgroundColor = MiuixTheme.colorScheme.primary,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.baseline_screen_rotation_24),
                        contentDescription = if (isFullscreen)
                            stringResource(R.string.report_portrait)
                        else
                            stringResource(R.string.report_landscape),
                        modifier = Modifier.size(24.dp),
                        tint = MiuixTheme.colorScheme.onPrimary,
                    )
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp)
            ) {
                if (viewMode == "year") {
                    YearContributionView(
                        year = selectedYear,
                        records = yearRecords,
                        today = today,
                        onYearChange = onYearChange
                    )
                } else {
                    MonthContributionView(
                        year = selectedYear,
                        month = selectedMonth,
                        records = yearRecords,
                        today = today,
                        onYearChange = onYearChange,
                        onMonthChange = onMonthChange
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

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
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatItem(
                                icon = Icons.Filled.DateRange,
                                label = stringResource(R.string.report_total),
                                value = totalCount.toString()
                            )
                            VerticalDivider(
                                modifier = Modifier.height(48.dp),
                                thickness = 1.dp,
                            )
                            StatItem(
                                icon = Icons.Filled.Star,
                                label = stringResource(R.string.report_days),
                                value = totalDays.toString()
                            )
                            VerticalDivider(
                                modifier = Modifier.height(48.dp),
                                thickness = 1.dp,
                            )
                            StatItem(
                                icon = Icons.Filled.Favorite,
                                label = stringResource(R.string.report_max_day),
                                value = maxDay.toString()
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = stringResource(R.string.report_no_data),
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                val stats = if (viewMode == "year") {
                    yearStats
                } else {
                    yearMonthlyStats[selectedMonth] ?: MonthlyStats()
                }
                if (stats.typeCounts.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            stats.typeCounts.entries
                                .sortedByDescending { it.value }
                                .take(5)
                                .forEach { (type, count) ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(text = typeEmoji(type), fontSize = 20.sp)
                                        Text(
                                            text = count.toString(),
                                            style = MiuixTheme.textStyles.subtitle,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = stringResource(
                                                CheckInType.fromDisplayName(type).displayNameRes
                                            ),
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                        )
                                    }
                                }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                ContributionLegend()

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
