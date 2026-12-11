// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.creator

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.CreatorSort
import com.yenaly.han1meviewer.logic.model.CreatorTab
import com.yenaly.han1meviewer.logic.model.MyListItems
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.component.list.PaginationPager
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.component.list.lazy.LoadMoreEffect
import com.yenaly.han1meviewer.ui.component.video.rememberVideoGridColumns
import com.yenaly.han1meviewer.ui.coui.component.CouiAlertDialog
import com.yenaly.han1meviewer.ui.coui.component.CouiChipRow
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.coui.component.CouiTopBarAction
import com.yenaly.han1meviewer.ui.coui.page.library.CouiLoadMoreFooter
import com.yenaly.han1meviewer.ui.coui.page.library.CouiVideoCard
import com.yenaly.han1meviewer.ui.creatorcenter.model.CreatorCenterEvent
import com.yenaly.han1meviewer.ui.creatorcenter.model.CreatorCenterUiState
import com.yenaly.han1meviewer.ui.creatorcenter.screen.CreatorUploadingCard
import com.yenaly.han1meviewer.ui.creatorcenter.viewmodel.CreatorCenterViewModel
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.CreatorCenterRoute
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import kotlinx.coroutines.launch

/** 排序栏顺序：最新 / 热门 / 最旧，与 HyperOS 创作者中心一致。 */
internal val CouiCreatorSorts: List<CreatorSort> = listOf(
    CreatorSort.Latest,
    CreatorSort.Popular,
    CreatorSort.Oldest,
)

/** Tab → 分类栏下标（0 = 已上传，1 = 审核中）。 */
internal fun couiCreatorTabIndex(tab: CreatorTab): Int =
    if (tab == CreatorTab.Uploaded) 0 else 1

/** 分类栏下标 → Tab；越界一律回落到已上传。 */
internal fun couiCreatorTabOf(index: Int): CreatorTab =
    if (index == 1) CreatorTab.Uploading else CreatorTab.Uploaded

/** 排序方式 → 展示文案资源。 */
@StringRes
internal fun couiCreatorSortLabelRes(sort: CreatorSort): Int = when (sort) {
    CreatorSort.Latest -> R.string.sort_by_newest
    CreatorSort.Popular -> R.string.popular
    CreatorSort.Oldest -> R.string.sort_by_oldest
}

/** 排序下标 → 排序方式；越界回落到最新。 */
internal fun couiCreatorSortOf(index: Int): CreatorSort =
    CouiCreatorSorts.getOrElse(index) { CreatorSort.Latest }

/**
 * 创作者中心 ColorOS 入口。
 *
 * 复用 [CreatorCenterViewModel]；Tab、排序栏、三态与分页装配按 COUI 重排。
 * 已上传视频用 COUI 视频卡片 [CouiVideoCard]（ColorOS 下不再复用 HyperOS 的 Miuix 卡片），
 * 审核中仍用 [CreatorUploadingCard]：它承载上传进度与审核态，属流程卡片而非视频卡片。
 *
 * 信息量差异：COUI 卡片当前没有「已看过 / 正在播放 / 点赞数」三项（T-b-16），
 * 补齐口径与产品确认一并登记在该卡，不在此处另造分支。
 */
@Composable
fun CouiCreatorCenterScreen(key: CreatorCenterRoute) {
    val navigator = rememberCouiNavigator()
    val viewModel: CreatorCenterViewModel = hiltViewModel()
    UiEffectHost(effects = viewModel.effects)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var helpVisible by rememberSaveable { mutableStateOf(false) }

    // 当前 Tab 首次进入且无数据时才自动请求，与 HyperOS 侧的分页联动一致。
    LaunchedEffect(uiState.selectedTab) {
        when (uiState.selectedTab) {
            CreatorTab.Uploaded -> if (uiState.uploadedState is PageState.Loading &&
                uiState.uploadedState.dataOrNull == null
            ) {
                viewModel.refreshUploaded(uiState.uploadedSort)
            }

            CreatorTab.Uploading -> if (uiState.uploadingState is PageState.Loading &&
                uiState.uploadingState.dataOrNull == null
            ) {
                viewModel.refreshUploading(uiState.uploadingSort)
            }
        }
    }

    val handleEvent: (CreatorCenterEvent) -> Unit = { event ->
        when (event) {
            CreatorCenterEvent.OnBack -> navigator.couiGoBack()
            is CreatorCenterEvent.OnTabChange -> viewModel.selectTab(event.tab)
            is CreatorCenterEvent.OnSortChange -> when (event.tab) {
                CreatorTab.Uploaded -> viewModel.selectUploadedSort(event.sort)
                CreatorTab.Uploading -> viewModel.selectUploadingSort(event.sort)
            }

            is CreatorCenterEvent.OnLoadMore -> when (event.tab) {
                CreatorTab.Uploaded -> viewModel.loadMoreUploaded()
                CreatorTab.Uploading -> viewModel.loadMoreUploading()
            }

            is CreatorCenterEvent.OnGoToPage -> when (event.tab) {
                CreatorTab.Uploaded -> viewModel.goToPageUploaded(event.page)
                CreatorTab.Uploading -> viewModel.goToPageUploading(event.page)
            }

            is CreatorCenterEvent.OnRefresh -> when (event.tab) {
                CreatorTab.Uploaded -> viewModel.refreshUploaded()
                CreatorTab.Uploading -> viewModel.refreshUploading()
            }

            is CreatorCenterEvent.OnOpenUploadedVideo ->
                navigator?.navigateSafely(VideoRoute(event.item.videoCode))

            is CreatorCenterEvent.OnOpenUploadingVideo ->
                navigator?.navigateSafely(VideoRoute("-1", event.item.remoteVideoUrl))
        }
    }

    CouiScaffold(
        title = stringResource(R.string.creator_center),
        onBack = { navigator.couiGoBack() },
        actions = {
            CouiTopBarAction(
                iconRes = R.drawable.ic_baseline_help_24,
                contentDescription = stringResource(R.string.help),
                onClick = { helpVisible = true },
            )
        },
    ) { padding ->
        CouiCreatorCenterContent(
            uiState = uiState,
            onEvent = handleEvent,
            contentPadding = padding,
            searchPagination = Preferences.searchPagination,
        )
    }

    CouiAlertDialog(
        visible = helpVisible,
        title = stringResource(R.string.help),
        message = stringResource(R.string.creator_center_help),
        confirmText = stringResource(R.string.ok),
        dismissText = stringResource(R.string.close),
        onConfirm = { helpVisible = false },
        onDismiss = { helpVisible = false },
    )
}

/**
 * 创作者中心无状态内容：Tab 分类栏 + 当前 Tab 的排序栏、三态与分页网格。
 *
 * @param uiState 页面 UI 状态
 * @param onEvent 用户交互事件回调
 */
@Composable
fun CouiCreatorCenterContent(
    uiState: CreatorCenterUiState,
    onEvent: (CreatorCenterEvent) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    searchPagination: Boolean = false,
) {
    val tabs = listOf(
        stringResource(R.string.uploaded_videos),
        stringResource(R.string.uploading_videos),
    )
    // 分类栏是固定头，由它让出顶栏高度；网格只承接底部——滚到底时最后一行要浮在浮层底栏之上。
    val gridContentPadding = PaddingValues(
        start = CouiDimens.Space16,
        end = CouiDimens.Space16,
        top = CouiDimens.Space16,
        bottom = contentPadding.calculateBottomPadding() +
            LocalNavigationSuiteBottomInset.current +
            CouiDimens.Space16,
    )
    Column(modifier = modifier.fillMaxSize()) {
        CouiChipRow(
            items = tabs,
            selectedIndex = couiCreatorTabIndex(uiState.selectedTab),
            onSelect = { index -> onEvent(CreatorCenterEvent.OnTabChange(couiCreatorTabOf(index))) },
            modifier = Modifier.padding(
                start = CouiDimens.Space16,
                end = CouiDimens.Space16,
                top = contentPadding.calculateTopPadding() + CouiDimens.Space8,
                bottom = CouiDimens.Space8,
            ),
        )
        when (uiState.selectedTab) {
            CreatorTab.Uploaded -> CouiCreatorTabPage(
                state = uiState.uploadedState,
                sort = uiState.uploadedSort,
                tab = CreatorTab.Uploaded,
                searchPagination = searchPagination,
                gridContentPadding = gridContentPadding,
                emptyHint = stringResource(R.string.creator_uploaded_empty_title) + "\n" +
                    stringResource(R.string.creator_uploaded_empty_description),
                onEvent = onEvent,
                key = { item -> item.videoCode },
            ) { item ->
                CouiVideoCard(
                    video = item,
                    onClick = { onEvent(CreatorCenterEvent.OnOpenUploadedVideo(item)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            CreatorTab.Uploading -> CouiCreatorTabPage(
                state = uiState.uploadingState,
                sort = uiState.uploadingSort,
                tab = CreatorTab.Uploading,
                searchPagination = searchPagination,
                gridContentPadding = gridContentPadding,
                emptyHint = stringResource(R.string.creator_uploading_empty_title) + "\n" +
                    stringResource(R.string.creator_uploading_empty_description),
                onEvent = onEvent,
                key = { item -> item.videoCode },
            ) { item ->
                CreatorUploadingCard(
                    item = item,
                    onClick = { onEvent(CreatorCenterEvent.OnOpenUploadingVideo(item)) },
                )
            }
        }
    }
}

/** 单个 Tab：排序栏 + 三态宿主 + 分页网格。 */
@Composable
private fun <I> CouiCreatorTabPage(
    state: PageState<PagedList<MyListItems<I>>>,
    sort: CreatorSort,
    tab: CreatorTab,
    searchPagination: Boolean,
    gridContentPadding: PaddingValues,
    emptyHint: String,
    onEvent: (CreatorCenterEvent) -> Unit,
    key: (I) -> Any,
    itemContent: @Composable (I) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val sortLabels = CouiCreatorSorts.map { stringResource(couiCreatorSortLabelRes(it)) }

    gridState.LoadMoreEffect(state, enabled = !searchPagination) {
        onEvent(CreatorCenterEvent.OnLoadMore(tab))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CouiChipRow(
            items = sortLabels,
            selectedIndex = CouiCreatorSorts.indexOf(sort),
            onSelect = { index ->
                onEvent(CreatorCenterEvent.OnSortChange(tab, couiCreatorSortOf(index)))
            },
            modifier = Modifier.padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space4),
        )
        CouiPageStateHost(
            state = state,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            emptyHint = emptyHint,
            loadingMessage = stringResource(R.string.loading),
            onRetry = { onEvent(CreatorCenterEvent.OnRefresh(tab)) },
        ) { paged ->
            CouiCreatorGrid(
                paged = paged,
                state = state,
                gridState = gridState,
                searchPagination = searchPagination,
                gridContentPadding = gridContentPadding,
                onEvent = onEvent,
                tab = tab,
                key = key,
                onGoToPage = { page ->
                    onEvent(CreatorCenterEvent.OnGoToPage(tab, page))
                    scope.launch { gridState.scrollToItem(0) }
                },
                itemContent = itemContent,
            )
        }
    }
}

/** 分页网格本体：卡片 + 页脚（加载更多 或 页码条）。 */
@Composable
private fun <I> CouiCreatorGrid(
    paged: PagedList<MyListItems<I>>,
    state: PageState<PagedList<MyListItems<I>>>,
    gridState: LazyGridState,
    searchPagination: Boolean,
    gridContentPadding: PaddingValues,
    onEvent: (CreatorCenterEvent) -> Unit,
    tab: CreatorTab,
    key: (I) -> Any,
    onGoToPage: (Int) -> Unit,
    itemContent: @Composable (I) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(rememberVideoGridColumns()),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = gridContentPadding,
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space16),
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space16),
        enableItemAnimation = false,
    ) {
        items(paged.items.hanimeInfo, key = key) { item -> itemContent(item) }
        if (paged.items.hanimeInfo.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                if (searchPagination) {
                    PaginationPager(
                        currentPage = paged.page.coerceAtLeast(1),
                        totalPages = paged.totalPages,
                        onPageSelected = onGoToPage,
                        modifier = Modifier.padding(vertical = CouiDimens.Space4),
                    )
                } else {
                    CouiLoadMoreFooter(
                        state = state,
                        onRetry = { onEvent(CreatorCenterEvent.OnLoadMore(tab)) },
                    )
                }
            }
        }
    }
}
