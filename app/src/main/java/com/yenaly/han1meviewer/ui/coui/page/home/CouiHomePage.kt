// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.entity.CheckInType
import com.yenaly.han1meviewer.logic.model.Announcement
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.announcement.AnnouncementDialog
import com.yenaly.han1meviewer.ui.checkin.viewmodel.CheckInCalendarViewModel
import com.yenaly.han1meviewer.ui.component.content.rememberRandomLoadingHint
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.component.list.HanimePullToRefreshBox
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiTripleButtonDialog
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.coui.component.CouiTopBarAction
import com.yenaly.han1meviewer.ui.home.model.HomeData
import com.yenaly.han1meviewer.ui.home.model.HomeUiEvent
import com.yenaly.han1meviewer.ui.home.model.LocalSearchHistoryQuery
import com.yenaly.han1meviewer.ui.home.screen.HomePageContent
import com.yenaly.han1meviewer.ui.navigation.HomeRoute
import com.yenaly.han1meviewer.ui.navigation.PreviewRoute
import com.yenaly.han1meviewer.ui.navigation.SearchRoute
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import com.yenaly.han1meviewer.util.clip.copyTextToClipboard
import com.yenaly.han1meviewer.util.ext.findActivityOrNull
import com.yenaly.han1meviewer.util.getHanimeShareText
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * HomeRoute 的 ColorOS 页面。
 *
 * 首页数据只由宿主 Activity 的 [HomePageViewModel] 提供（MainActivity.viewModel），
 * 因此这里必须取同一实例而不是 hiltViewModel()，否则会与侧边栏头像、登录态刷新的数据源分裂。
 * 组合期间宿主尚未就绪时降级为可读的空态，不抛异常。
 */
@Composable
fun CouiHomeScreen(key: HomeRoute) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull<MainActivity>() }
    if (activity == null) {
        // 宿主 Activity 缺失只可能出现在异常宿装环境：给出可读空态而不是崩溃。
        CouiPageStateHost<HomeData>(
            state = PageState.Empty,
            modifier = Modifier.fillMaxSize(),
            emptyHint = stringResource(R.string.empty_content),
        ) {}
        return
    }
    CouiHomeScreen(activity)
}

@Composable
private fun CouiHomeScreen(activity: MainActivity) {
    val viewModel = activity.viewModel
    val checkInViewModel: CheckInCalendarViewModel = hiltViewModel()
    val navigator = rememberCouiNavigator()
    val pageState by viewModel.homePageFlow.collectAsStateWithLifecycle()
    val loadingHint = rememberRandomLoadingHint()
    var exitDialogVisible by remember { mutableStateOf(false) }
    var announcement by remember { mutableStateOf<Announcement?>(null) }

    UiEffectHost(effects = viewModel.effects)

    LaunchedEffect(Unit) {
        if (pageState !is PageState.Success) viewModel.getHomePage(isRefresh = false)
    }

    val homeLifecycleOwner = LocalLifecycleOwner.current
    BackHandler(enabled = Preferences.showExitConfirm) {
        if (homeLifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            exitDialogVisible = true
        } else {
            // 转场未 settle 时不弹退出确认，交回导航器处理（与 HyperOS 首页一致）。
            navigator?.goBack()
        }
    }

    val copied = stringResource(R.string.copy_to_clipboard)
    CompositionLocalProvider(
        LocalSearchHistoryQuery provides { keyword: String ->
            DatabaseRepo.SearchHistory.loadAll(keyword).first().map { it.query }
        },
    ) {
        CouiHomeContent(
            state = pageState,
            isRefreshing = (pageState as? PageState.Success)?.isRefreshing == true,
            loadingMessage = loadingHint,
            onEvent = { event ->
                when (event) {
                    is HomeUiEvent.NavigateToPreview -> navigator?.navigateSafely(PreviewRoute)
                    is HomeUiEvent.OpenSearchPage ->
                        navigator?.navigateSafely(SearchRoute(query = event.query))

                    is HomeUiEvent.NavigateToSearchAdvanced -> navigator?.navigateSafely(
                        SearchRoute(advancedSearchJson = Json.encodeToString(event.params)),
                    )

                    is HomeUiEvent.OpenVideo ->
                        navigator?.navigateSafely(VideoRoute(event.videoCode))

                    is HomeUiEvent.LongPressVideoCopy -> {
                        copyTextToClipboard(getHanimeShareText(event.videoTitle, event.videoCode))
                        GlobalToasts.show(copied, level = GlobalToasts.ToastLevel.INFO)
                    }

                    is HomeUiEvent.ShowAnnouncementDialog -> announcement = event.announcement
                    is HomeUiEvent.ShowExitDialog -> exitDialogVisible = true
                }
            },
            onCloseAnnouncement = viewModel::dismissAnnouncements,
            onRefresh = { viewModel.getHomePage(isRefresh = true) },
            onRetry = { viewModel.getHomePage(isRefresh = false) },
        )
    }

    CouiTripleButtonDialog(
        visible = exitDialogVisible,
        title = stringResource(R.string.confirm_to_exit),
        message = stringResource(R.string.finished_masturbating),
        negativeText = stringResource(R.string.do_more),
        neutralText = stringResource(R.string.checkout_exit),
        positiveText = stringResource(R.string.exit),
        onNegative = { exitDialogVisible = false },
        onNeutral = {
            checkInViewModel.addRecord(
                LocalDate.now(),
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                CheckInType.MASTURBATION.storeName, "", "",
            )
            activity.finish()
        },
        onPositive = { activity.finish() },
        onDismiss = { exitDialogVisible = false },
    )

    announcement?.let { data ->
        AnnouncementDialog(
            announcementData = data,
            onDismiss = { announcement = null },
        )
    }
}

/**
 * 首页内容（无状态）。
 *
 * 正文沿用 HyperOS 的 [HomePageContent]（轮播、Hero 分栏、分类行、公告卡都是重型复合组件），
 * COUI 只负责外壳与三态：顶栏提供搜索、刷新与新番列表入口。
 */
@Composable
fun CouiHomeContent(
    state: PageState<HomeData>,
    isRefreshing: Boolean,
    onEvent: (HomeUiEvent) -> Unit,
    onCloseAnnouncement: () -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    loadingMessage: String? = null,
) {
    CouiScaffold(
        modifier = modifier,
        title = stringResource(R.string.home_page),
        onBack = null,
        actions = {
            CouiTopBarAction(
                iconRes = R.drawable.ic_baseline_search_24,
                contentDescription = stringResource(R.string.search),
                onClick = { onEvent(HomeUiEvent.OpenSearchPage()) },
            )
            CouiTopBarAction(
                iconRes = R.drawable.ic_baseline_update_24,
                contentDescription = stringResource(R.string.retry),
                enabled = !isRefreshing,
                onClick = onRefresh,
            )
            CouiTopBarAction(
                iconRes = R.drawable.ic_baseline_newspaper_24,
                contentDescription = stringResource(R.string.hanime_list),
                onClick = { onEvent(HomeUiEvent.NavigateToPreview) },
            )
        },
    ) { paddingValues ->
        HanimePullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            // 三态槽没有滚动节点，仍整块让出顶栏；正文把页面壳内边距折进列表 contentPadding，
            // 从而能从顶栏的模糊区下方滚过。
            CouiPageStateHost(
                state = state,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = paddingValues.calculateTopPadding()),
                emptyHint = stringResource(R.string.empty_content),
                loadingMessage = loadingMessage,
                onRetry = onRetry,
            ) { data ->
                HomePageContent(
                    data = data,
                    onEvent = onEvent,
                    onCloseAnnouncement = onCloseAnnouncement,
                    contentPadding = paddingValues,
                )
            }
        }
    }
}
