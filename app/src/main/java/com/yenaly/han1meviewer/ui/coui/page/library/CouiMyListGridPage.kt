// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.MyListItems
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.logic.state.isPullRefreshing
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.component.list.HanimePullToRefreshBox
import com.yenaly.han1meviewer.ui.component.list.PaginationPager
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.component.list.lazy.LoadMoreEffect
import com.yenaly.han1meviewer.ui.component.video.rememberVideoGridColumns
import com.yenaly.han1meviewer.ui.coui.component.CouiAlertDialog
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.coui.component.CouiTopBarAction
import com.yenaly.han1meviewer.ui.library.viewmodel.FavSubViewModel
import com.yenaly.han1meviewer.ui.library.viewmodel.WatchLaterSubViewModel
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.MyFavVideoRoute
import com.yenaly.han1meviewer.ui.navigation.MyWatchLaterRoute
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * MyFavVideoRoute 的 ColorOS 页面。
 *
 * ViewModel 与 HyperOS 侧同为 hiltViewModel()：同一 NavBackStackEntry 拿到同一实例，
 * 收藏列表的分页状态与删除结果流不会因为换皮肤而重建。
 */
@Composable
fun CouiMyFavVideoScreen(key: MyFavVideoRoute) {
    val viewModel: FavSubViewModel = hiltViewModel()
    UiEffectHost(effects = viewModel.effects)
    val state by viewModel.favVideoStateFlow.collectAsStateWithLifecycle()
    val navigator = rememberCouiNavigator()
    CouiDeleteFeedback(viewModel.deleteMyFavVideoFlow)
    CouiMyListGridScreen(
        title = stringResource(R.string.fav_video),
        helpMessage = stringResource(R.string.long_press_to_cancel_fav),
        deleteTitle = stringResource(R.string.delete_fav),
        state = state,
        paginationMode = Preferences.searchPagination,
        onBack = { navigator.couiGoBack() },
        onOpenVideo = { video -> navigator.openCouiVideo(video.videoCode) },
        onDeleteVideo = { video -> viewModel.deleteMyFavVideo(video.videoCode) },
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        onGoToPage = viewModel::goToPage,
    )
}

/** MyWatchLaterRoute 的 ColorOS 页面。 */
@Composable
fun CouiMyWatchLaterScreen(key: MyWatchLaterRoute) {
    val viewModel: WatchLaterSubViewModel = hiltViewModel()
    UiEffectHost(effects = viewModel.effects)
    val state by viewModel.watchLaterStateFlow.collectAsStateWithLifecycle()
    val navigator = rememberCouiNavigator()
    CouiDeleteFeedback(viewModel.deleteMyWatchLaterFlow)
    CouiMyListGridScreen(
        title = stringResource(R.string.watch_later),
        helpMessage = stringResource(R.string.long_press_to_cancel_watch_later),
        deleteTitle = stringResource(R.string.delete_watch_later),
        state = state,
        paginationMode = Preferences.searchPagination,
        onBack = { navigator.couiGoBack() },
        onOpenVideo = { video -> navigator.openCouiVideo(video.videoCode) },
        onDeleteVideo = { video -> viewModel.deleteMyWatchLater(video.videoCode) },
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        onGoToPage = viewModel::goToPage,
    )
}

/** 收藏列表（无状态）：供截图与回归直接渲染。 */
@Composable
fun CouiMyFavVideoContent(
    state: PageState<PagedList<MyListItems<HanimeInfo>>>,
    onBack: () -> Unit,
    onOpenVideo: (HanimeInfo) -> Unit,
    onDeleteVideo: (HanimeInfo) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onGoToPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
    paginationMode: Boolean = false,
) {
    CouiMyListGridBody(
        title = stringResource(R.string.fav_video),
        state = state,
        onBack = onBack,
        onOpenVideo = onOpenVideo,
        onDeleteVideo = onDeleteVideo,
        onRefresh = onRefresh,
        onLoadMore = onLoadMore,
        onGoToPage = onGoToPage,
        modifier = modifier,
        paginationMode = paginationMode,
    )
}

/** 稍后观看列表（无状态）。 */
@Composable
fun CouiMyWatchLaterContent(
    state: PageState<PagedList<MyListItems<HanimeInfo>>>,
    onBack: () -> Unit,
    onOpenVideo: (HanimeInfo) -> Unit,
    onDeleteVideo: (HanimeInfo) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onGoToPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
    paginationMode: Boolean = false,
) {
    CouiMyListGridBody(
        title = stringResource(R.string.watch_later),
        state = state,
        onBack = onBack,
        onOpenVideo = onOpenVideo,
        onDeleteVideo = onDeleteVideo,
        onRefresh = onRefresh,
        onLoadMore = onLoadMore,
        onGoToPage = onGoToPage,
        modifier = modifier,
        paginationMode = paginationMode,
    )
}

/** 删除结果 → 全局提示；收藏、稍后观看与在线历史共用同一条反馈规则。 */
@Composable
internal fun CouiDeleteFeedback(deleteStateFlow: Flow<PageState<Boolean>>) {
    val failedText = stringResource(R.string.delete_failed)
    val successText = stringResource(R.string.delete_success)
    LaunchedEffect(deleteStateFlow, failedText, successText) {
        deleteStateFlow.collect { deleteState ->
            when (deleteState) {
                is PageState.Error -> GlobalToasts.show(failedText, level = GlobalToasts.ToastLevel.ERROR)
                is PageState.Success -> GlobalToasts.show(successText, level = GlobalToasts.ToastLevel.SUCCESS)
                PageState.Loading, PageState.Empty, PageState.NoMoreData -> Unit
            }
        }
    }
}

/** 打开视频详情：导航器缺失（首帧未注入）时静默不动作，不抛异常。 */
internal fun Navigator?.openCouiVideo(videoCode: String) {
    this?.navigateSafely(VideoRoute(videoCode))
}

/**
 * 收藏 / 稍后观看共用的 COUI 网格页：顶栏 + 三态 + 视频网格 + 分页 + 删除确认。
 *
 * 两个路由的差异只有文案与 ViewModel，版式与交互完全一致，因此合并成一处实现；
 * 对话框状态留在 [CouiMyListGridScreen]（有状态装配层），[CouiMyListGridBody] 保持无状态。
 */
@Composable
private fun CouiMyListGridScreen(
    title: String,
    helpMessage: String,
    deleteTitle: String,
    state: PageState<PagedList<MyListItems<HanimeInfo>>>,
    paginationMode: Boolean,
    onBack: () -> Unit,
    onOpenVideo: (HanimeInfo) -> Unit,
    onDeleteVideo: (HanimeInfo) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onGoToPage: (Int) -> Unit,
) {
    var helpVisible by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<HanimeInfo?>(null) }
    LaunchedEffect(Unit) {
        if (state is PageState.Loading) onRefresh()
    }
    CouiAlertDialog(
        visible = helpVisible,
        title = stringResource(R.string.help),
        message = helpMessage,
        confirmText = stringResource(R.string.ok),
        dismissText = stringResource(R.string.close),
        onConfirm = { helpVisible = false },
        onDismiss = { helpVisible = false },
    )
    CouiAlertDialog(
        visible = pendingDelete != null,
        title = deleteTitle,
        message = stringResource(R.string.sure_to_delete_s, pendingDelete?.title.orEmpty()),
        confirmText = stringResource(R.string.delete),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            pendingDelete?.let(onDeleteVideo)
            pendingDelete = null
        },
        onDismiss = { pendingDelete = null },
    )
    CouiMyListGridBody(
        title = title,
        state = state,
        onBack = onBack,
        onOpenVideo = onOpenVideo,
        onDeleteVideo = { pendingDelete = it },
        onRefresh = onRefresh,
        onLoadMore = onLoadMore,
        onGoToPage = onGoToPage,
        paginationMode = paginationMode,
        showHelpAction = true,
        onHelpClick = { helpVisible = true },
    )
}

@Composable
private fun CouiMyListGridBody(
    title: String,
    state: PageState<PagedList<MyListItems<HanimeInfo>>>,
    onBack: () -> Unit,
    onOpenVideo: (HanimeInfo) -> Unit,
    onDeleteVideo: (HanimeInfo) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onGoToPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
    paginationMode: Boolean = false,
    showHelpAction: Boolean = false,
    onHelpClick: () -> Unit = {},
) {
    CouiScaffold(
        modifier = modifier,
        title = title,
        onBack = onBack,
        actions = {
            if (showHelpAction) {
                CouiTopBarAction(
                    iconRes = R.drawable.ic_baseline_help_24,
                    contentDescription = stringResource(R.string.help),
                    onClick = onHelpClick,
                )
            }
        },
    ) { paddingValues ->
        // 顶栏让位折进网格的 contentPadding：正文从顶栏下缘开始，滚动时从顶栏下方滑过，
        // 顶栏的渐进模糊才有内容可采样。底部再叠加浮层底栏高度，最后一行才能浮到底栏之上。
        val topInset = paddingValues.calculateTopPadding()
        val gridContentPadding = PaddingValues(
            start = CouiDimens.Space16,
            end = CouiDimens.Space16,
            top = topInset + CouiDimens.Space16,
            bottom = paddingValues.calculateBottomPadding() +
                LocalNavigationSuiteBottomInset.current +
                CouiDimens.Space16,
        )
        HanimePullToRefreshBox(
            isRefreshing = state.isPullRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
            // 容器不让位，改由指示器自身让出顶栏高度，否则正文到不了顶栏下方。
            indicatorTopPadding = topInset,
        ) {
            val hasContent = state is PageState.Success || state.dataOrNull != null
            CouiPageStateHost(
                state = state,
                // 加载/空态/纯错误没有滚动节点可承接让位，仍直接让出顶栏高度，避免被顶栏压住。
                modifier = if (hasContent) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(top = topInset)
                },
                emptyHint = stringResource(R.string.empty_content),
                onRetry = onRefresh,
            ) { paged ->
                CouiMyListVideoGrid(
                    paged = paged,
                    pagingState = state,
                    paginationMode = paginationMode,
                    onOpenVideo = onOpenVideo,
                    onDeleteVideo = onDeleteVideo,
                    onLoadMore = onLoadMore,
                    onGoToPage = onGoToPage,
                    contentPadding = gridContentPadding,
                )
            }
        }
    }
}

@Composable
private fun CouiMyListVideoGrid(
    paged: PagedList<MyListItems<HanimeInfo>>,
    pagingState: PageState<PagedList<MyListItems<HanimeInfo>>>,
    paginationMode: Boolean,
    onOpenVideo: (HanimeInfo) -> Unit,
    onDeleteVideo: (HanimeInfo) -> Unit,
    onLoadMore: () -> Unit,
    onGoToPage: (Int) -> Unit,
    contentPadding: PaddingValues,
) {
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val items = paged.items.hanimeInfo
    gridState.LoadMoreEffect(
        state = pagingState,
        enabled = !paginationMode,
        onLoadMore = onLoadMore,
    )
    LazyVerticalGrid(
        columns = GridCells.Fixed(rememberVideoGridColumns()),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
        enableItemAnimation = false,
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                modifier = Modifier.padding(start = CouiDimens.Space4, bottom = CouiDimens.Space4),
                text = stringResource(R.string.video_count, items.size),
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(items.size, key = { index -> items[index].videoCode }) { index ->
            val video = items[index]
            CouiVideoCard(
                video = video,
                onClick = { onOpenVideo(video) },
                onLongClick = { onDeleteVideo(video) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (items.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                if (paginationMode) {
                    PaginationPager(
                        currentPage = paged.page.coerceAtLeast(1),
                        totalPages = paged.totalPages,
                        onPageSelected = { page ->
                            onGoToPage(page)
                            scope.launch { gridState.scrollToItem(0) }
                        },
                        modifier = Modifier.padding(vertical = CouiDimens.Space4),
                    )
                } else {
                    CouiLoadMoreFooter(state = pagingState, onRetry = onLoadMore)
                }
            }
        }
    }
}
