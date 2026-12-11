// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.MyListItems
import com.yenaly.han1meviewer.logic.model.OnlineWatchHistorySort
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.logic.state.isPullRefreshing
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.component.list.HanimePullToRefreshBox
import com.yenaly.han1meviewer.ui.component.list.PaginationPager
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.component.list.lazy.LoadMoreEffect
import com.yenaly.han1meviewer.ui.component.video.RetryableImage
import com.yenaly.han1meviewer.ui.component.video.rememberVideoGridColumns
import com.yenaly.han1meviewer.ui.coui.component.CouiAlertDialog
import com.yenaly.han1meviewer.ui.coui.component.CouiChipRow
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiEmptyState
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.coui.component.CouiTopBarAction
import com.yenaly.han1meviewer.ui.home.viewmodel.HomePageViewModel
import com.yenaly.han1meviewer.ui.library.viewmodel.OnlineWatchHistoryViewModel
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.WatchHistoryRoute
import com.yenaly.han1meviewer.ui.skin.HanimeImageOverlay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 本地 / 在线两个 Tab 的下标，与 [CouiChipRow] 的顺序一致。 */
private const val CouiHistoryTabLocal = 0
private const val CouiHistoryTabOnline = 1

private val CouiHistoryCoverShape = CouiShape(CouiDimens.Space12, 3f)

/**
 * WatchHistoryRoute 的 ColorOS 页面。
 *
 * 两个 ViewModel 与 HyperOS 侧保持一致：本地历史复用 [HomePageViewModel] 的数据库查询，
 * 在线历史用 [OnlineWatchHistoryViewModel] 的分页器；两者都以 hiltViewModel() 取同一实例。
 */
@Composable
fun CouiWatchHistoryScreen(key: WatchHistoryRoute) {
    val localViewModel: HomePageViewModel = hiltViewModel()
    val onlineViewModel: OnlineWatchHistoryViewModel = hiltViewModel()
    UiEffectHost(effects = onlineViewModel.effects)
    val localFlow = remember(localViewModel) { localViewModel.loadAllWatchHistories() }
    val localHistories by localFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val onlineState by onlineViewModel.state.collectAsStateWithLifecycle()
    val onlineSort by onlineViewModel.selectedSort.collectAsStateWithLifecycle()
    val navigator = rememberCouiNavigator()
    var selectedTab by rememberSaveable { mutableIntStateOf(CouiHistoryTabLocal) }
    CouiDeleteFeedback(onlineViewModel.deleteFlow)
    CouiWatchHistoryContent(
        localHistories = localHistories,
        onlineState = onlineState,
        onlineSort = onlineSort,
        selectedTab = selectedTab,
        onTabSelected = { index ->
            selectedTab = index
            // 首次切到在线 Tab 且还没有数据时补一次首屏加载，与 HyperOS 的 Tab 懒加载一致。
            if (index == CouiHistoryTabOnline && onlineState is PageState.Loading) {
                onlineViewModel.refresh(onlineSort)
            }
        },
        onBack = { navigator.couiGoBack() },
        onOpenLocalVideo = { history -> navigator.openCouiVideo(history.videoCode) },
        onDeleteLocalHistory = localViewModel::deleteWatchHistory,
        onDeleteAllLocalHistories = localViewModel::deleteAllWatchHistories,
        onOpenOnlineVideo = { video -> navigator.openCouiVideo(video.videoCode) },
        onDeleteOnlineVideo = onlineViewModel::deleteItem,
        onRefreshOnline = onlineViewModel::refresh,
        onLoadMoreOnline = onlineViewModel::loadNextPage,
        onGoToPageOnline = onlineViewModel::goToPage,
        paginationMode = Preferences.searchPagination,
    )
}

/**
 * 观看历史（无状态）：本地历史列表 + 在线历史网格，两个 Tab 用 COUI 分类栏切换。
 *
 * 删除确认、帮助与清空全部走 COUI 弹窗；删除结果反馈由装配层收集 Flow 后弹全局提示。
 */
@Composable
fun CouiWatchHistoryContent(
    localHistories: List<WatchHistoryEntity>,
    onlineState: PageState<PagedList<MyListItems<HanimeInfo>>>,
    onlineSort: OnlineWatchHistorySort,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onBack: () -> Unit,
    onOpenLocalVideo: (WatchHistoryEntity) -> Unit,
    onDeleteLocalHistory: (WatchHistoryEntity) -> Unit,
    onDeleteAllLocalHistories: () -> Unit,
    onOpenOnlineVideo: (HanimeInfo) -> Unit,
    onDeleteOnlineVideo: (HanimeInfo) -> Unit,
    onRefreshOnline: (OnlineWatchHistorySort) -> Unit,
    onLoadMoreOnline: () -> Unit,
    onGoToPageOnline: (Int) -> Unit,
    modifier: Modifier = Modifier,
    paginationMode: Boolean = false,
) {
    var helpVisible by rememberSaveable { mutableStateOf(false) }
    var clearAllVisible by rememberSaveable { mutableStateOf(false) }
    var pendingLocalDelete by remember { mutableStateOf<WatchHistoryEntity?>(null) }
    var pendingOnlineDelete by remember { mutableStateOf<HanimeInfo?>(null) }
    val onlineTab = selectedTab == CouiHistoryTabOnline
    val helpMessage = if (onlineTab) {
        stringResource(R.string.watch_history_online_help)
    } else {
        stringResource(R.string.long_press_to_delete_all_histories)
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
        visible = clearAllVisible,
        title = stringResource(R.string.watch_history_delete_all_title),
        message = stringResource(R.string.sure_to_delete_all_histories),
        confirmText = stringResource(R.string.watch_history_clear_all),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            onDeleteAllLocalHistories()
            clearAllVisible = false
        },
        onDismiss = { clearAllVisible = false },
    )
    CouiAlertDialog(
        visible = pendingLocalDelete != null,
        title = stringResource(R.string.delete_history),
        message = stringResource(R.string.sure_to_delete_s, pendingLocalDelete?.title.orEmpty()),
        confirmText = stringResource(R.string.delete),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            pendingLocalDelete?.let(onDeleteLocalHistory)
            pendingLocalDelete = null
        },
        onDismiss = { pendingLocalDelete = null },
    )
    CouiAlertDialog(
        visible = pendingOnlineDelete != null,
        title = stringResource(R.string.delete_history),
        message = stringResource(R.string.sure_to_delete_s, pendingOnlineDelete?.title.orEmpty()),
        confirmText = stringResource(R.string.delete),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            pendingOnlineDelete?.let(onDeleteOnlineVideo)
            pendingOnlineDelete = null
        },
        onDismiss = { pendingOnlineDelete = null },
    )

    CouiScaffold(
        modifier = modifier,
        title = stringResource(R.string.watch_history),
        onBack = onBack,
        actions = {
            CouiTopBarAction(
                iconRes = R.drawable.ic_baseline_help_24,
                contentDescription = stringResource(R.string.help),
                onClick = { helpVisible = true },
            )
            if (!onlineTab) {
                CouiTopBarAction(
                    iconRes = R.drawable.ic_baseline_delete_24,
                    contentDescription = stringResource(R.string.watch_history_clear_all),
                    enabled = localHistories.isNotEmpty(),
                    onClick = { clearAllVisible = true },
                )
            }
        },
    ) { paddingValues ->
        // 分类栏是固定头，顶栏让位落在它身上；底部留白折进两个列表的 contentPadding，
        // 列表才能滚到浮层底栏之下，而不会被导航栏区截断。
        val bottomInset = paddingValues.calculateBottomPadding() +
            LocalNavigationSuiteBottomInset.current
        Column(modifier = Modifier.fillMaxSize()) {
            CouiChipRow(
                items = listOf(
                    stringResource(R.string.local),
                    stringResource(R.string.online),
                ),
                selectedIndex = selectedTab,
                onSelect = onTabSelected,
                modifier = Modifier.padding(
                    start = CouiDimens.Space16,
                    end = CouiDimens.Space16,
                    top = paddingValues.calculateTopPadding() + CouiDimens.Space8,
                    bottom = CouiDimens.Space8,
                ),
            )
            if (onlineTab) {
                CouiOnlineHistoryPane(
                    state = onlineState,
                    sort = onlineSort,
                    paginationMode = paginationMode,
                    onOpenVideo = onOpenOnlineVideo,
                    onDeleteVideo = { pendingOnlineDelete = it },
                    onRefresh = onRefreshOnline,
                    onLoadMore = onLoadMoreOnline,
                    onGoToPage = onGoToPageOnline,
                    bottomInset = bottomInset,
                )
            } else {
                CouiLocalHistoryPane(
                    histories = localHistories,
                    onOpenVideo = onOpenLocalVideo,
                    onDeleteHistory = { pendingLocalDelete = it },
                    bottomInset = bottomInset,
                )
            }
        }
    }
}

@Composable
private fun CouiLocalHistoryPane(
    histories: List<WatchHistoryEntity>,
    onOpenVideo: (WatchHistoryEntity) -> Unit,
    onDeleteHistory: (WatchHistoryEntity) -> Unit,
    bottomInset: Dp,
) {
    if (histories.isEmpty()) {
        CouiEmptyState(
            hint = stringResource(R.string.watch_history_empty_title),
            subHint = stringResource(R.string.watch_history_empty_description),
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = CouiDimens.PageHorizontalMargin,
            end = CouiDimens.PageHorizontalMargin,
            top = CouiDimens.Space4,
            bottom = bottomInset + CouiDimens.PageBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space10),
        enableItemAnimation = false,
    ) {
        item {
            Text(
                modifier = Modifier.padding(start = CouiDimens.Space4, top = CouiDimens.Space4),
                text = stringResource(R.string.watch_history_total_count, histories.size),
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(histories.size, key = { index -> histories[index].id }) { index ->
            val history = histories[index]
            CouiHistoryRow(
                history = history,
                onClick = { onOpenVideo(history) },
                onDelete = { onDeleteHistory(history) },
            )
        }
    }
}

/** 单条本地历史：封面 + 标题 + 观看/发布时刻 + 进度角标 + 删除入口。
 * 可见性为 internal 供无障碍抽样测试直接测量行卡点击区。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CouiHistoryRow(
    history: WatchHistoryEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val scheme = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val watchDate = remember(history.watchDate) {
        formatter.format(Date(couiHistoryTimestampMillis(history.watchDate)))
    }
    val releaseDate = remember(history.releaseDate) {
        formatter.format(Date(couiHistoryTimestampMillis(history.releaseDate)))
    }
    val progressMinutes = remember(history.progress) {
        couiHistoryProgressMinutes(history.progress)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CouiHistoryCardShape)
            .background(scheme.card)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onDelete,
            )
            .padding(CouiDimens.Space10),
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
    ) {
        Box(
            modifier = Modifier
                .size(width = 120.dp, height = 68.dp)
                .clip(CouiHistoryCoverShape),
        ) {
            RetryableImage(
                model = history.coverUrl,
                contentDescription = history.title,
                modifier = Modifier.fillMaxSize(),
                placeholder = painterResource(R.drawable.h_chan_loading),
                error = painterResource(R.drawable.h_chan_load_failed),
                contentScale = ContentScale.Crop,
            )
            if (progressMinutes > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .clip(CouiHistoryCoverShape)
                        .background(HanimeImageOverlay.Scrim)
                        .padding(horizontal = CouiDimens.Space4, vertical = CouiDimens.Space1),
                ) {
                    Text(
                        text = stringResource(
                            R.string.watch_history_minutes_short,
                            progressMinutes,
                        ),
                        kind = CouiTextKind.ItemSummary,
                        color = HanimeImageOverlay.Content,
                        maxLines = 1,
                    )
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(CouiDimens.Space2),
        ) {
            Text(
                text = history.title,
                kind = CouiTextKind.ItemTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.watch_history_watched_at, watchDate),
                kind = CouiTextKind.ItemSummary,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.watch_history_released_at, releaseDate),
                kind = CouiTextKind.ItemSummary,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        CouiHistoryDeleteAction(onDelete = onDelete)
    }
}

/** 行尾删除按钮：按 48dp 最小触达区排布（图标仍为 18dp），图标跟随 COUI 次要内容色。 */
@Composable
private fun CouiHistoryDeleteAction(onDelete: () -> Unit) {
    val scheme = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(CouiDimens.MinTouchTarget)
            .clip(CouiHistoryCardShape)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onDelete,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_baseline_delete_24),
            contentDescription = stringResource(R.string.delete_history),
            modifier = Modifier.size(CouiDimens.Space18),
            colorFilter = ColorFilter.tint(scheme.onSurfaceVariant),
        )
    }
}

@Composable
private fun CouiOnlineHistoryPane(
    state: PageState<PagedList<MyListItems<HanimeInfo>>>,
    sort: OnlineWatchHistorySort,
    paginationMode: Boolean,
    onOpenVideo: (HanimeInfo) -> Unit,
    onDeleteVideo: (HanimeInfo) -> Unit,
    onRefresh: (OnlineWatchHistorySort) -> Unit,
    onLoadMore: () -> Unit,
    onGoToPage: (Int) -> Unit,
    bottomInset: Dp,
) {
    val sortLabels = listOf(
        stringResource(R.string.sort_by_newest),
        stringResource(R.string.popular),
        stringResource(R.string.sort_by_oldest),
    )
    Column(modifier = Modifier.fillMaxSize()) {
        CouiChipRow(
            items = sortLabels,
            selectedIndex = couiOnlineSortIndex(sort),
            onSelect = { index ->
                val target = couiOnlineSortAt(index)
                if (target != sort) onRefresh(target)
            },
            modifier = Modifier.padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space4),
        )
        HanimePullToRefreshBox(
            isRefreshing = state.isPullRefreshing,
            onRefresh = { onRefresh(sort) },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = CouiDimens.Space4),
        ) {
            CouiPageStateHost(
                state = state,
                modifier = Modifier.fillMaxSize(),
                emptyHint = stringResource(R.string.watch_history_empty_title),
                onRetry = { onRefresh(sort) },
            ) { paged ->
                CouiOnlineHistoryGrid(
                    paged = paged,
                    pagingState = state,
                    paginationMode = paginationMode,
                    onOpenVideo = onOpenVideo,
                    onDeleteVideo = onDeleteVideo,
                    onLoadMore = onLoadMore,
                    onGoToPage = onGoToPage,
                    bottomInset = bottomInset,
                )
            }
        }
    }
}

@Composable
private fun CouiOnlineHistoryGrid(
    paged: PagedList<MyListItems<HanimeInfo>>,
    pagingState: PageState<PagedList<MyListItems<HanimeInfo>>>,
    paginationMode: Boolean,
    onOpenVideo: (HanimeInfo) -> Unit,
    onDeleteVideo: (HanimeInfo) -> Unit,
    onLoadMore: () -> Unit,
    onGoToPage: (Int) -> Unit,
    bottomInset: Dp,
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
        contentPadding = PaddingValues(
            start = CouiDimens.PageHorizontalMargin,
            end = CouiDimens.PageHorizontalMargin,
            top = CouiDimens.Space8,
            bottom = bottomInset + CouiDimens.PageBottomPadding,
        ),
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
        enableItemAnimation = false,
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                modifier = Modifier.padding(start = CouiDimens.Space4, bottom = CouiDimens.Space4),
                text = stringResource(R.string.watch_history_total_count, items.size),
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

/** 本地历史卡片圆角。 */
private val CouiHistoryCardShape = CouiShape(CouiDimens.Space18, 3f)