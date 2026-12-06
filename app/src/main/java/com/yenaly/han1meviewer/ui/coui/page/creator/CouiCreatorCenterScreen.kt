// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.creator

import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.effect.couiToolbarFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.CreatorSort
import com.yenaly.han1meviewer.logic.model.CreatorTab
import com.yenaly.han1meviewer.logic.model.MyListItems
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.component.list.LoadMoreFooter
import com.yenaly.han1meviewer.ui.component.list.PaginationPager
import com.yenaly.han1meviewer.ui.component.list.lazy.LoadMoreEffect
import com.yenaly.han1meviewer.ui.component.video.VideoCardItem
import com.yenaly.han1meviewer.ui.component.video.rememberVideoGridColumns
import com.yenaly.han1meviewer.ui.coui.component.CouiAlertDialog
import com.yenaly.han1meviewer.ui.coui.component.CouiChipRow
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.creatorcenter.model.CreatorCenterEvent
import com.yenaly.han1meviewer.ui.creatorcenter.model.CreatorCenterUiState
import com.yenaly.han1meviewer.ui.creatorcenter.screen.CreatorUploadingCard
import com.yenaly.han1meviewer.ui.creatorcenter.viewmodel.CreatorCenterViewModel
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
 * 复用 [CreatorCenterViewModel]；Tab、排序栏、三态与分页装配按 COUI 重排，
 * 视频卡片沿用既有无状态卡片（[VideoCardItem] / [CreatorUploadingCard]）。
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
                CreatorTab.Uploaded -> viewModel.refreshUploaded(event.sort)
                CreatorTab.Uploading -> viewModel.refreshUploading(event.sort)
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
            CouiTopBarIcon(
                drawableRes = R.drawable.ic_baseline_help_24,
                contentDescription = stringResource(R.string.help),
                onClick = { helpVisible = true },
            )
        },
    ) { padding ->
        CouiCreatorCenterContent(
            modifier = Modifier.padding(padding),
            uiState = uiState,
            onEvent = handleEvent,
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
) {
    val tabs = listOf(
        stringResource(R.string.uploaded_videos),
        stringResource(R.string.uploading_videos),
    )
    Column(modifier = modifier.fillMaxSize()) {
        CouiChipRow(
            items = tabs,
            selectedIndex = couiCreatorTabIndex(uiState.selectedTab),
            onSelect = { index -> onEvent(CreatorCenterEvent.OnTabChange(couiCreatorTabOf(index))) },
            modifier = Modifier.padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space8),
        )
        when (uiState.selectedTab) {
            CreatorTab.Uploaded -> CouiCreatorTabPage(
                state = uiState.uploadedState,
                sort = uiState.uploadedSort,
                tab = CreatorTab.Uploaded,
                emptyHint = stringResource(R.string.creator_uploaded_empty_title) + "\n" +
                    stringResource(R.string.creator_uploaded_empty_description),
                onEvent = onEvent,
                key = { item -> item.videoCode },
            ) { item ->
                VideoCardItem(
                    videoItem = item,
                    onClickVideosItem = { onEvent(CreatorCenterEvent.OnOpenUploadedVideo(item)) },
                    onLongClickVideosItem = { _, _ -> },
                )
            }

            CreatorTab.Uploading -> CouiCreatorTabPage(
                state = uiState.uploadingState,
                sort = uiState.uploadingSort,
                tab = CreatorTab.Uploading,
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
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun <I> CouiCreatorTabPage(
    state: PageState<PagedList<MyListItems<I>>>,
    sort: CreatorSort,
    tab: CreatorTab,
    emptyHint: String,
    onEvent: (CreatorCenterEvent) -> Unit,
    key: (I) -> Any,
    itemContent: @Composable (I) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val searchPagination = Preferences.searchPagination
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
        contentPadding = PaddingValues(CouiDimens.Space16),
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space16),
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space16),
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
                    LoadMoreFooter(
                        state = state,
                        onRetry = { onEvent(CreatorCenterEvent.OnLoadMore(tab)) },
                    )
                }
            }
        }
    }
}

/** 顶栏图标按钮：40dp 胶囊热区 + COUI 工具栏按压反馈。 */
@Composable
private fun CouiTopBarIcon(
    drawableRes: Int,
    contentDescription: String,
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
        Image(
            painter = painterResource(drawableRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(CouiDimens.Space24),
            colorFilter = ColorFilter.tint(LocalCouiContentColor.current),
        )
    }
}
