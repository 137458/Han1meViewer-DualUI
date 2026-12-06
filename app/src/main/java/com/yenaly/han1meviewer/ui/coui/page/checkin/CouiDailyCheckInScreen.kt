// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.checkin

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.effect.couiToolbarFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.checkin.model.DailyCheckInEvent
import com.yenaly.han1meviewer.ui.checkin.model.DailyCheckInUiState
import com.yenaly.han1meviewer.ui.checkin.screen.AchievementSection
import com.yenaly.han1meviewer.ui.checkin.screen.CalendarGrid
import com.yenaly.han1meviewer.ui.checkin.screen.CheckInDialog
import com.yenaly.han1meviewer.ui.checkin.screen.ContributionReportDialog
import com.yenaly.han1meviewer.ui.checkin.screen.createCalendarEvent
import com.yenaly.han1meviewer.ui.checkin.screen.updateReportWindowMode
import com.yenaly.han1meviewer.ui.checkin.viewmodel.CheckInCalendarViewModel
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.coui.component.CouiAlertDialog
import com.yenaly.han1meviewer.ui.coui.component.CouiCard
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiTag
import com.yenaly.han1meviewer.ui.coui.component.CouiTextCaption
import com.yenaly.han1meviewer.ui.coui.component.CouiTextSection
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.navigation.DailyCheckInRoute
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import com.yenaly.han1meviewer.ui.widget.CheckInWidgetProvider
import com.yenaly.han1meviewer.util.ext.findActivityOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange

/** 每日最大打卡次数，与 HyperOS 页一致。 */
private const val CouiCheckInMaxPerDay = 20

/**
 * 打卡日历页 ColorOS 入口。
 *
 * 复用 [CheckInCalendarViewModel] 与既有的无状态展示件（月历网格、成就区、录入与报表弹窗），
 * 顶栏、页面底盘与今日/统计卡片按 COUI 重排；三个二选一确认弹窗换成 [CouiAlertDialog]。
 */
@Composable
fun CouiDailyCheckInScreen(key: DailyCheckInRoute) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull<Activity>() }
    val navigator = rememberCouiNavigator()
    val viewModel: CheckInCalendarViewModel = hiltViewModel()
    UiEffectHost(effects = viewModel.effects)

    var reportVisible by rememberSaveable { mutableStateOf(false) }
    var isReportFullscreen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(activity, isReportFullscreen) {
        activity?.updateReportWindowMode(isReportFullscreen)
    }
    DisposableEffect(activity) {
        onDispose { activity?.updateReportWindowMode(false) }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val yearRecords by viewModel.yearRecords.collectAsStateWithLifecycle()
    val yearStats by viewModel.yearStats.collectAsStateWithLifecycle()

    val today = remember { LocalDate.now() }

    var forgotDialogDate by remember { mutableStateOf<LocalDate?>(null) }
    var suckBackDialogDate by remember { mutableStateOf<LocalDate?>(null) }
    var calendarDialogDate by remember { mutableStateOf<LocalDate?>(null) }
    var checkInDialogDate by remember { mutableStateOf<LocalDate?>(null) }
    var easterEggMessage by remember { mutableStateOf("") }
    var eggVisible by remember { mutableStateOf(false) }

    var reportSelectedYear by remember { mutableIntStateOf(today.year) }
    var reportViewMode by remember { mutableStateOf("year") }
    var reportSelectedMonth by remember { mutableIntStateOf(today.monthValue) }

    val anchorMonth = remember { YearMonth.now() }
    val initialPage = Int.MAX_VALUE / 2
    val pagerState = rememberPagerState(initialPage = initialPage) { Int.MAX_VALUE }

    LaunchedEffect(uiState.currentMonth) {
        val monthsDiff = ChronoUnit.MONTHS.between(anchorMonth, uiState.currentMonth).toInt()
        val targetPage = initialPage + monthsDiff
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                val pageMonth = anchorMonth.plusMonths((page - initialPage).toLong())
                if (pageMonth != uiState.currentMonth) {
                    if (pageMonth.isAfter(uiState.currentMonth)) viewModel.nextMonth()
                    else viewModel.previousMonth()
                }
            }
    }

    LaunchedEffect(easterEggMessage) {
        if (easterEggMessage.isNotEmpty()) {
            eggVisible = true
            delay(1500.milliseconds)
            eggVisible = false
        }
    }

    val widgetPinHint = stringResource(R.string.widget_pin_not_supported_manual_add)
    val widgetNotSupported = stringResource(R.string.widget_not_supported)
    val onAddWidget: () -> Unit = {
        val host = activity
        if (host != null) {
            val mgr = AppWidgetManager.getInstance(host)
            GlobalToasts.show(widgetPinHint, level = GlobalToasts.ToastLevel.INFO)
            if (mgr.isRequestPinAppWidgetSupported) {
                mgr.requestPinAppWidget(
                    ComponentName(host, CheckInWidgetProvider::class.java),
                    null, null,
                )
            } else {
                GlobalToasts.show(widgetNotSupported, level = GlobalToasts.ToastLevel.WARNING)
            }
        }
    }

    val handleEvent: (DailyCheckInEvent) -> Unit = { event ->
        when (event) {
            is DailyCheckInEvent.OnDateClick -> {
                when {
                    event.date.isAfter(today) -> calendarDialogDate = event.date
                    event.date.isBefore(today) && (uiState.records[event.date] ?: 0) == 0 ->
                        forgotDialogDate = event.date

                    else -> checkInDialogDate = event.date
                }
            }

            is DailyCheckInEvent.OnDateLongClick -> {
                val count = uiState.records[event.date] ?: 0
                if (count > 0 && event.date.isBefore(today)) {
                    suckBackDialogDate = event.date
                } else if (count > 0) {
                    viewModel.clearCheckIn(event.date)
                }
            }

            DailyCheckInEvent.OnPreviousMonth -> viewModel.previousMonth()
            DailyCheckInEvent.OnNextMonth -> viewModel.nextMonth()
            DailyCheckInEvent.OnTodayCheckIn -> checkInDialogDate = today
            DailyCheckInEvent.OnTodayClear -> viewModel.clearCheckIn(today)
            DailyCheckInEvent.OnShowReport -> reportVisible = true
        }
    }

    CouiScaffold(
        title = stringResource(R.string.has_cum),
        onBack = { navigator.couiGoBack() },
        actions = {
            CouiTopBarIcon(
                icon = { modifier -> CouiTopBarVector(Icons.Filled.DateRange, modifier, stringResource(R.string.checkin_report)) },
                onClick = { reportVisible = true },
            )
            CouiTopBarIcon(
                icon = { modifier -> CouiTopBarVector(Icons.Filled.Add, modifier, stringResource(R.string.add_widget)) },
                onClick = onAddWidget,
            )
        },
    ) { padding ->
        CouiDailyCheckInContent(
            modifier = Modifier.padding(padding),
            uiState = uiState,
            onEvent = handleEvent,
            onNavigateToVideo = { code -> navigator?.navigateSafely(VideoRoute(code)) },
            easterEggMessage = easterEggMessage,
            eggVisible = eggVisible,
            pagerState = pagerState,
            anchorMonth = anchorMonth,
            initialPage = initialPage,
        )
    }

    CouiAlertDialog(
        visible = forgotDialogDate != null,
        title = stringResource(R.string.forgot_title),
        message = forgotDialogDate?.let {
            stringResource(
                R.string.forgot_message,
                it.format(DateTimeFormatter.ofPattern("MM月dd日")),
            )
        } ?: "",
        confirmText = stringResource(R.string.forgot_confirm),
        dismissText = stringResource(R.string.forgot_dismiss),
        onConfirm = {
            forgotDialogDate?.let { checkInDialogDate = it }
            forgotDialogDate = null
        },
        onDismiss = { forgotDialogDate = null },
    )

    CouiAlertDialog(
        visible = calendarDialogDate != null,
        title = stringResource(R.string.calendar_dialog_title),
        message = calendarDialogDate?.let {
            stringResource(
                R.string.calendar_dialog_message,
                it.format(DateTimeFormatter.ofPattern("MM月dd日")),
            )
        } ?: "",
        confirmText = stringResource(R.string.calendar_dialog_confirm),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            calendarDialogDate?.let { createCalendarEvent(context, it) }
            calendarDialogDate = null
        },
        onDismiss = { calendarDialogDate = null },
    )

    CouiAlertDialog(
        visible = suckBackDialogDate != null,
        title = stringResource(R.string.suck_back_title),
        message = suckBackDialogDate?.let {
            stringResource(
                R.string.suck_back_message,
                it.format(DateTimeFormatter.ofPattern("MM月dd日")),
                uiState.records[it] ?: 0,
            )
        } ?: "",
        confirmText = stringResource(R.string.suck_back_confirm),
        dismissText = stringResource(R.string.suck_back_dismiss),
        onConfirm = {
            suckBackDialogDate?.let { viewModel.clearCheckIn(it) }
            suckBackDialogDate = null
        },
        onDismiss = { suckBackDialogDate = null },
    )

    // 录入与报表弹窗交互较重（多表单、图表、全屏切换），沿用既有实现。
    val dialogScope = rememberCoroutineScope()
    checkInDialogDate?.let { date ->
        CheckInDialog(
            date = date,
            onLoadRecords = { d, cb -> dialogScope.launch { cb(viewModel.getRecordsByDate(d)) } },
            onLoadWatchHistory = { limit, cb -> dialogScope.launch { cb(viewModel.getRecentWatchHistory(limit)) } },
            onLoadSideDishCoverMap = { records, cb -> dialogScope.launch { cb(viewModel.getSideDishCoverMap(records)) } },
            onGetCountByDate = { d, cb -> dialogScope.launch { cb(viewModel.getCountByDate(d)) } },
            onAddRecord = { d, time, type, sideDishes, feeling ->
                viewModel.addRecord(d, time, type, sideDishes, feeling)
            },
            onDeleteRecord = { record, onDone ->
                dialogScope.launch {
                    viewModel.deleteRecord(record)
                    onDone()
                }
            },
            onNavigateToVideo = { code -> navigator?.navigateSafely(VideoRoute(code)) },
            onEasterEgg = { msg -> easterEggMessage = msg },
            onDismiss = { checkInDialogDate = null },
        )
    }

    if (reportVisible) {
        ContributionReportDialog(
            selectedYear = reportSelectedYear,
            viewMode = reportViewMode,
            selectedMonth = reportSelectedMonth,
            yearRecords = yearRecords,
            yearStats = yearStats,
            onYearChange = { reportSelectedYear = it },
            onViewModeChange = { reportViewMode = it },
            onMonthChange = { reportSelectedMonth = it },
            onDismiss = {
                reportVisible = false
                isReportFullscreen = false
            },
            isFullscreen = isReportFullscreen,
            onToggleFullscreen = { isReportFullscreen = !isReportFullscreen },
            onLoadYearRecords = { viewModel.loadYearRecords(it) },
        )
    }
}

/**
 * 打卡日历页的无状态内容：今日卡、月度统计、月历网格、成就区。
 *
 * @param uiState 页面 UI 状态
 * @param onEvent 用户交互事件回调
 * @param onNavigateToVideo 跳转视频详情
 * @param easterEggMessage 彩蛋文本（空字符串表示无）
 * @param eggVisible 彩蛋是否可见
 * @param pagerState 月份翻页状态
 * @param anchorMonth 翻页锚点月份
 * @param initialPage 初始页索引
 */
@Composable
fun CouiDailyCheckInContent(
    uiState: DailyCheckInUiState,
    onEvent: (DailyCheckInEvent) -> Unit,
    onNavigateToVideo: (String) -> Unit = {},
    easterEggMessage: String = "",
    eggVisible: Boolean = false,
    pagerState: PagerState = rememberPagerState { 1 },
    anchorMonth: YearMonth = uiState.currentMonth,
    initialPage: Int = 0,
    modifier: Modifier = Modifier,
) {
    val scheme = CouiTheme.colorScheme
    val isMaxed = uiState.todayCount >= CouiCheckInMaxPerDay

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = CouiDimens.Space16),
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
    ) {
        CouiCard(modifier = Modifier.fillMaxWidth().padding(top = CouiDimens.Space8)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.today.format(DateTimeFormatter.ofPattern("MM月dd日 EEEE")),
                        kind = CouiTextKind.ItemTitle,
                    )
                    Spacer(Modifier.height(CouiDimens.Space2))
                    Text(
                        text = if (uiState.todayCount > 0) {
                            stringResource(R.string.today_checked) + " " +
                                uiState.todayCount + "/" + CouiCheckInMaxPerDay + " " +
                                stringResource(R.string.times)
                        } else {
                            stringResource(R.string.not_checked_yet)
                        },
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurfaceVariant,
                    )
                }
                CouiTag(
                    text = if (uiState.todayCount > 0) {
                        stringResource(R.string.view_checkin)
                    } else {
                        stringResource(R.string.checkin)
                    },
                    selected = true,
                    onClick = if (isMaxed) null else ({ onEvent(DailyCheckInEvent.OnTodayCheckIn) }),
                )
            }
            if (uiState.todayCount > 0) {
                Spacer(Modifier.height(CouiDimens.Space8))
                CouiTag(
                    text = stringResource(R.string.clear_checkin),
                    selected = false,
                    onClick = { onEvent(DailyCheckInEvent.OnTodayClear) },
                )
            }
        }

        CouiCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                CouiCheckInStatItem(
                    modifier = Modifier.weight(1f),
                    value = stringResource(R.string.days, uiState.checkedDays),
                    label = stringResource(R.string.this_month_checkin),
                )
                CouiCheckInStatItem(
                    modifier = Modifier.weight(1f),
                    value = stringResource(R.string.counts, uiState.monthlyTotal),
                    label = stringResource(R.string.has_cum_days),
                )
                CouiCheckInStatItem(
                    modifier = Modifier.weight(1f),
                    value = uiState.bestStreakThisMonth.toString() + stringResource(R.string.day_unit),
                    label = stringResource(R.string.best_streak),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CouiTextSection(stringResource(R.string.checkin_calendar))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CouiTag(
                    text = "‹",
                    selected = false,
                    onClick = { onEvent(DailyCheckInEvent.OnPreviousMonth) },
                )
                Text(
                    modifier = Modifier.padding(horizontal = CouiDimens.Space8),
                    text = uiState.currentMonth.format(DateTimeFormatter.ofPattern("yyyy-MM")),
                    kind = CouiTextKind.ItemValue,
                )
                CouiTag(
                    text = "›",
                    selected = false,
                    onClick = { onEvent(DailyCheckInEvent.OnNextMonth) },
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp),
            verticalAlignment = Alignment.Top,
            beyondViewportPageCount = 1,
            key = { page -> page },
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

        if (eggVisible && easterEggMessage.isNotEmpty()) {
            CouiCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = easterEggMessage,
                    kind = CouiTextKind.ItemTitle,
                    color = scheme.accent,
                )
            }
        }

        AchievementSection(
            checkedDays = uiState.checkedDays,
            monthlyTotal = uiState.monthlyTotal,
            bestStreak = uiState.bestStreakThisMonth,
            stats = uiState.monthlyStats,
            todayCount = uiState.todayCount,
            yearMonth = uiState.currentMonth,
            onNavigateToVideo = onNavigateToVideo,
        )

        CouiTextCaption(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(R.string.checkin_tip),
        )

        Spacer(Modifier.height(CouiDimens.Space16))
    }
}

/** 统计列：数值 + 说明，三列等宽。 */
@Composable
private fun CouiCheckInStatItem(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space2),
    ) {
        Text(text = value, kind = CouiTextKind.ItemTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            text = label,
            kind = CouiTextKind.ItemSummary,
            color = CouiTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 顶栏图标按钮：40dp 胶囊热区 + COUI 工具栏按压反馈。 */
@Composable
private fun CouiTopBarIcon(
    icon: @Composable (Modifier) -> Unit,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CouiCapsuleShape)
            .couiToolbarFeedback(CouiTheme.isDark, interaction, enabled = true)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        icon(Modifier)
    }
}

/** 顶栏矢量图标：颜色跟随顶栏内容色。 */
@Composable
private fun CouiTopBarVector(
    image: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier,
    contentDescription: String,
) {
    Image(
        painter = rememberVectorPainter(image),
        contentDescription = contentDescription,
        modifier = modifier.size(CouiDimens.Space24),
        colorFilter = ColorFilter.tint(LocalCouiContentColor.current),
    )
}
