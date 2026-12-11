// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.home

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.LocalCouiContentColor
import com.itos.coui.topappbar.CouiToolbarStyle
import com.itos.coui.topappbar.CouiTopAppBarButtonDefaults
import com.itos.coui.topappbar.CouiTopAppBarSearchState
import com.itos.coui.topappbar.TopAppBarSearch
import com.itos.coui.topappbar.TopAppBarSearchButton
import com.itos.coui.topappbar.rememberCouiTopAppBarSearchState
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.entity.CheckInType
import com.yenaly.han1meviewer.logic.model.Announcement
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.announcement.AnnouncementDialog
import com.yenaly.han1meviewer.ui.checkin.viewmodel.CheckInCalendarViewModel
import com.yenaly.han1meviewer.ui.component.content.rememberRandomLoadingHint
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.component.list.HanimePullToRefreshBox
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiTopBarTitle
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
 *
 * 搜索与 HyperOS 首页对等：顶栏内联展开输入，提交时把去掉首尾空白的关键词交给
 * [HomeUiEvent.OpenSearchPage]，由宿主构造与 HyperOS 相同的搜索路由（含搜索历史回调）。
 * 内联展开依赖 COUI [TopAppBarSearch]，其为 API 34 起的能力，低于该版本保留「跳转搜索页再输入」的入口。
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
    val title = stringResource(R.string.home_page)
    val placeholders = stringArrayResource(R.array.search_placeholders)
    val searchHint = remember(placeholders) { placeholders.random() }
    val cancelText = stringResource(R.string.cancel)
    val keyboard = LocalSoftwareKeyboardController.current
    var searchQuery by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchFocusPending by remember { mutableStateOf(false) }
    val searchState =
        if (Build.VERSION.SDK_INT >= 34) rememberCouiTopAppBarSearchState(expanded = searchExpanded) else null
    val searchStyle =
        if (Build.VERSION.SDK_INT >= 34) CouiTopAppBarButtonDefaults.style(search = true) else null

    val closeSearch: () -> Unit = {
        searchExpanded = false
        searchQuery = ""
        searchFocusPending = false
        keyboard?.hide()
    }
    val submitSearch: () -> Unit = {
        // 与 HyperOS 首页一致：先收起搜索栏，再用去空白后的关键词进入搜索页。
        val query = searchQuery.trim()
        closeSearch()
        onEvent(HomeUiEvent.OpenSearchPage(query))
    }
    // 内联搜索展开时优先吃掉返回键，收起搜索栏并保留页面。
    BackHandler(enabled = searchExpanded, onBack = closeSearch)

    CouiScaffold(
        modifier = modifier,
        title = title,
        onBack = null,
        titleContent = {
            if (Build.VERSION.SDK_INT >= 34 && searchState != null && searchStyle != null) {
                CouiHomeSearchTitle(
                    state = searchState,
                    style = searchStyle,
                    query = searchQuery,
                    hint = searchHint,
                    cancelText = cancelText,
                    title = title,
                    focusPending = searchFocusPending,
                    onQueryChange = { searchQuery = it },
                    onSearch = submitSearch,
                    onCancel = closeSearch,
                    onFocused = { searchFocusPending = false },
                )
            } else {
                CouiTopBarTitle(title)
            }
        },
        actions = {
            if (Build.VERSION.SDK_INT >= 34 && searchState != null && searchStyle != null) {
                CouiHomeSearchButton(
                    state = searchState,
                    style = searchStyle,
                    contentDescription = stringResource(R.string.search),
                    onClick = {
                        searchExpanded = true
                        searchFocusPending = true
                    },
                )
            } else {
                CouiTopBarAction(
                    iconRes = R.drawable.ic_baseline_search_24,
                    contentDescription = stringResource(R.string.search),
                    onClick = { onEvent(HomeUiEvent.OpenSearchPage()) },
                )
            }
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
        val topInset = paddingValues.calculateTopPadding()
        HanimePullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            indicatorTopPadding = topInset,
            modifier = Modifier.fillMaxSize(),
        ) {
            // 三态槽（非 Success/无数据）没有滚动节点，仍整块让出顶栏；
            // 正文把页面壳内边距折进列表 contentPadding，从而能从顶栏的模糊区下方滚过。
            val hasContent = state is PageState.Success || state.dataOrNull != null
            CouiPageStateHost(
                state = state,
                modifier = if (hasContent) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(top = topInset)
                },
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

/**
 * 顶栏内联搜索的标题槽。
 *
 * 展开/收起由 [TopAppBarSearch] 的共享转场完成，查询、焦点与提交是受控状态，
 * 材质、聚光与按压反馈由库组件持有。参数按 alpha25 的公开签名显式传入。
 */
@RequiresApi(34)
@Composable
private fun CouiHomeSearchTitle(
    state: CouiTopAppBarSearchState,
    style: CouiToolbarStyle,
    query: String,
    hint: String,
    cancelText: String,
    title: String,
    focusPending: Boolean,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onCancel: () -> Unit,
    onFocused: () -> Unit,
) {
    TopAppBarSearch(
        modifier = Modifier,
        state = state,
        style = style,
        query = query,
        onQueryChange = onQueryChange,
        onSearch = onSearch,
        placeholder = hint,
        focusPending = focusPending,
        onFocused = onFocused,
        enabled = true,
        visible = true,
        endPadding = CouiDimens.Space6,
        trailingIcon = {},
        action = {
            Text(
                text = cancelText,
                kind = CouiTextKind.ItemTitle,
                color = LocalCouiContentColor.current,
            )
        },
        onActionClick = onCancel,
        themeTint = Color.Unspecified,
        title = { CouiTopBarTitle(title) },
    )
}

/** 顶栏内联搜索的收起态入口，与展开搜索框共用同一材质样式与搜索状态。 */
@RequiresApi(34)
@Composable
private fun CouiHomeSearchButton(
    state: CouiTopAppBarSearchState,
    style: CouiToolbarStyle,
    contentDescription: String,
    onClick: () -> Unit,
) {
    TopAppBarSearchButton(
        modifier = Modifier,
        state = state,
        style = style,
        onClick = onClick,
        contentDescription = contentDescription,
        enabled = true,
        themeTint = Color.Unspecified,
    )
}
