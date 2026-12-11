package com.yenaly.han1meviewer.ui.checkin.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.checkin.model.CHECK_IN_MAX_PER_DAY
import com.yenaly.han1meviewer.ui.checkin.model.DailyCheckInEvent
import com.yenaly.han1meviewer.ui.checkin.model.DailyCheckInUiState
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 打卡日历页面的纯 UI Content 层。
 *
 * 只接收 [DailyCheckInUiState] 和 [DailyCheckInEvent] 回调，不持有 ViewModel。
 *
 * @param paddingValues 从 Scaffold 传入的内边距
 * @param uiState 页面 UI 状态
 * @param onEvent 用户交互事件回调
 * @param easterEggMessage 彩蛋文本（空字符串表示无彩蛋）
 * @param eggVisible 彩蛋是否当前可见
 * @param pagerState 月份翻页状态（UI 框架层，不属于业务状态）
 * @param anchorMonth 翻页锚点月份
 * @param initialPage 初始页索引
 * @param modifier 修饰符
 */
@Composable
fun DailyCheckInContent(
    modifier: Modifier = Modifier,
    paddingValues: PaddingValues,
    uiState: DailyCheckInUiState,
    onEvent: (DailyCheckInEvent) -> Unit,
    onNavigateToVideo: (String) -> Unit = {},
    easterEggMessage: String = "",
    eggVisible: Boolean = false,
    pagerState: PagerState,
    anchorMonth: YearMonth,
    initialPage: Int,
) {
    val animatedCheckedDays by animateIntAsState(
        targetValue = uiState.checkedDays, label = "days"
    )
    val animatedMonthlyTotal by animateIntAsState(
        targetValue = uiState.monthlyTotal, label = "total"
    )
    val animatedBestStreak by animateIntAsState(
        targetValue = uiState.bestStreakThisMonth, label = "streak"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
            .padding(paddingValues)
            .padding(horizontal = SpacingMedium, vertical = SpacingMedium)
    ) {
        TodayCheckInCard(
            today = uiState.today,
            count = uiState.todayCount,
            maxCount = CHECK_IN_MAX_PER_DAY,
            onCheckIn = { onEvent(DailyCheckInEvent.OnTodayCheckIn) },
            onClear = { onEvent(DailyCheckInEvent.OnTodayClear) },
        )

        Spacer(modifier = Modifier.height(SpacingMedium))

        StatsCard(
            checkedDays = animatedCheckedDays,
            monthlyTotal = animatedMonthlyTotal,
            bestStreak = animatedBestStreak,
        )

        Spacer(modifier = Modifier.height(SpacingMedium))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.checkin_calendar),
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.Bold,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                HanimeIconButton(onClick = { onEvent(DailyCheckInEvent.OnPreviousMonth) }) {
                    Icon(
                        painter = painterResource(R.drawable.previous_double_arrow_24),
                        contentDescription = stringResource(R.string.previous_month),
                    )
                }
                Text(
                    text = uiState.currentMonth.format(DateTimeFormatter.ofPattern("yyyy-MM")),
                    style = MiuixTheme.textStyles.headline2,
                )
                HanimeIconButton(onClick = { onEvent(DailyCheckInEvent.OnNextMonth) }) {
                    Icon(
                        painter = painterResource(R.drawable.next_double_arrow_24),
                        contentDescription = stringResource(R.string.next_month),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp),
            verticalAlignment = Alignment.Top,
            beyondViewportPageCount = 1,
            key = { page -> page }
        ) { page ->
            val monthForPage = anchorMonth.plusMonths((page - initialPage).toLong())
            CalendarGrid(
                yearMonth = monthForPage,
                records = uiState.records,
                today = uiState.today,
                onDateClick = { onEvent(DailyCheckInEvent.OnDateClick(it)) },
                onDateLongClick = { onEvent(DailyCheckInEvent.OnDateLongClick(it)) },
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        AnimatedVisibility(
            visible = eggVisible,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut()
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
                colors = CardDefaults.defaultColors(
                    color = MiuixTheme.colorScheme.secondaryContainer,
                ),
            ) {
                Text(
                    text = easterEggMessage,
                    modifier = Modifier.padding(8.dp),
                    style = MiuixTheme.textStyles.headline2,
                    color = MiuixTheme.colorScheme.onSecondaryContainer,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        AchievementSection(
            checkedDays = uiState.checkedDays,
            monthlyTotal = uiState.monthlyTotal,
            bestStreak = uiState.bestStreakThisMonth,
            stats = uiState.monthlyStats,
            todayCount = uiState.todayCount,
            yearMonth = uiState.currentMonth,
            onNavigateToVideo = onNavigateToVideo,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.checkin_tip),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * 预览用 Content 样例。
 */
@Preview
@Composable
private fun PreviewDailyCheckInContent() {
    DailyCheckInContent(
        paddingValues = PaddingValues(0.dp),
        uiState = DailyCheckInUiState(),
        onEvent = {},
        pagerState = rememberPagerState { 1 },
        anchorMonth = YearMonth.now(),
        initialPage = 0,
    )
}
