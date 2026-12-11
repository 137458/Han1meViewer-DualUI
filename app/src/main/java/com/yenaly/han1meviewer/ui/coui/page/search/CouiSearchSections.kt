// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.search.SearchBar
import com.itos.coui.search.rememberCouiSearchBarState
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.HanimeSearchResult
import com.yenaly.han1meviewer.logic.model.VideoItemType
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.logic.state.isPullRefreshing
import com.yenaly.han1meviewer.ui.component.list.HanimePullToRefreshBox
import com.yenaly.han1meviewer.ui.component.list.PaginationPager
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.component.list.lazy.LoadMoreEffect
import com.yenaly.han1meviewer.ui.component.video.RetryableImage
import com.yenaly.han1meviewer.ui.component.video.rememberVideoGridColumns
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiEmptyState
import com.yenaly.han1meviewer.ui.coui.component.CouiPageCardShape
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiTag
import com.yenaly.han1meviewer.ui.coui.component.CouiTopBarTextAction
import com.yenaly.han1meviewer.ui.coui.page.library.CouiLoadMoreFooter
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.skin.HanimeImageOverlay
import com.yenaly.han1meviewer.util.text.DisplayTextLocalizer

/** 搜索页无状态内容：只吃不可变状态与回调，供截图与回归使用。 */
@Composable
fun CouiSearchContent(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
    onOpenAdvancedSearch: () -> Unit,
    criteria: List<CouiSearchCriterion>,
    onClearCriterion: (CouiSearchCriterionKind) -> Unit,
    onClearAllCriteria: () -> Unit,
    hideWatched: Boolean,
    onToggleHideWatched: () -> Unit,
    submitted: Boolean,
    histories: List<String>,
    onHistoryClick: (String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    state: PageState<PagedList<HanimeSearchResult>>,
    showPlayedIndicator: Boolean,
    paginationMode: Boolean,
    gridState: LazyGridState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onGoToPage: (Int) -> Unit,
    onVideoClick: (String) -> Unit,
    onVideoLongClick: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    CouiScaffold(
        modifier = modifier,
        title = stringResource(R.string.search),
        onBack = onBack,
        actions = {
            CouiTopBarTextAction(
                text = stringResource(R.string.advanced),
                onClick = onOpenAdvancedSearch,
                color = CouiTheme.colorScheme.accent,
            )
        },
    ) { padding ->
        // 搜索栏与条件胶囊是页面自备的固定头，留在顶栏下方；底部的导航栏留白与
        // 浮层底栏占位折进下方滚动节点的 contentPadding，结果网格才能滚到底栏之下。
        Column(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            CouiSearchField(
                query = query,
                onQueryChange = onQueryChange,
                onSearch = onSearch,
                onCancel = onBack,
            )

            if (criteria.isNotEmpty() || submitted) {
                CouiCriteriaRow(
                    criteria = criteria,
                    onClearCriterion = onClearCriterion,
                    onClearAll = onClearAllCriteria,
                    hideWatched = hideWatched,
                    onToggleHideWatched = onToggleHideWatched,
                )
            }

            Box(Modifier.fillMaxSize()) {
                // 两个滚动节点都在固定头下方，只承接底部让位（导航栏 + 浮层底栏）。
                val bottomInset = padding.calculateBottomPadding() +
                    LocalNavigationSuiteBottomInset.current
                when {
                    !submitted -> CouiHistoryList(
                        histories = histories,
                        onHistoryClick = onHistoryClick,
                        onDeleteHistory = onDeleteHistory,
                        contentPadding = PaddingValues(bottom = bottomInset),
                    )

                    else -> CouiSearchResults(
                        state = state,
                        hideWatched = hideWatched,
                        showPlayedIndicator = showPlayedIndicator,
                        paginationMode = paginationMode,
                        gridState = gridState,
                        onRetry = onRetry,
                        onLoadMore = onLoadMore,
                        onGoToPage = onGoToPage,
                        onVideoClick = onVideoClick,
                        onVideoLongClick = onVideoLongClick,
                        contentPadding = PaddingValues(
                            start = CouiDimens.PageHorizontalMargin,
                            end = CouiDimens.PageHorizontalMargin,
                            top = CouiDimens.PageHorizontalMargin,
                            bottom = CouiDimens.PageBottomPadding + bottomInset,
                        ),
                    )
                }
            }
        }
    }
}

/**
 * 搜索输入行：COUI 官方 [SearchBar]，进入页面即为展开态（专用搜索页），
 * 取消胶囊请求退出搜索页，兼容键盘搜索键提交。
 *
 * A2 例外：搜索栏固定于结果网格上方、两者绘制区域不重叠，而库 [SearchBar] 强制要求
 * 非空 [com.itos.coui.backdrop.CouiBackdrop]（按源节点屏幕坐标取样，挂到滚动内容上只会取到空白），
 * 故保留该同色容器底色采样节点，材质表现为页面底色上的磨砂，这是固定头版式的既定表现。
 */
@Composable
private fun CouiSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onCancel: () -> Unit,
) {
    val searchBarState = rememberCouiSearchBarState(expanded = true)
    val backdrop = rememberCouiBackdrop()
    Box(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                .couiBackdrop(backdrop)
                .background(CouiTheme.colorScheme.background)
        )
        SearchBar(
            state = searchBarState,
            query = query,
            onQueryChange = onQueryChange,
            onExpandedChange = { expanded -> if (!expanded) onCancel() },
            placeholder = stringResource(R.string.search_video_hint),
            cancelText = stringResource(R.string.cancel),
            clearDescription = stringResource(R.string.delete),
            backdrop = backdrop,
            onSearch = onSearch,
        )
    }
}

/** 条件胶囊区：逐个条件可点清除，末尾是「重置」；已提交时追加「隐藏已观看」开关。 */
@Composable
private fun CouiCriteriaRow(
    criteria: List<CouiSearchCriterion>,
    onClearCriterion: (CouiSearchCriterionKind) -> Unit,
    onClearAll: () -> Unit,
    hideWatched: Boolean,
    onToggleHideWatched: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
    ) {
        // 条件数量可能很长，横向滚动容纳，不换行挤压结果区。
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
        ) {
            criteria.forEach { criterion ->
                CouiTag(
                    text = criterion.label,
                    selected = false,
                    onClick = { onClearCriterion(criterion.kind) },
                )
            }
            if (criteria.isNotEmpty()) {
                CouiTag(text = stringResource(R.string.reset), onClick = onClearAll)
            }
        }
        CouiTag(
            text = stringResource(if (hideWatched) R.string.show_watched else R.string.hide_watched),
            selected = hideWatched,
            onClick = onToggleHideWatched,
        )
    }
}

/** 未提交时的历史列表：点一条即搜，点右侧「删除」移除该关键词。 */
@Composable
private fun CouiHistoryList(
    histories: List<String>,
    onHistoryClick: (String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    if (histories.isEmpty()) {
        CouiEmptyState(hint = stringResource(R.string.search_no_results))
        return
    }
    Column(Modifier.fillMaxSize()) {
        CouiText(
            text = stringResource(R.string.recent_searches),
            kind = CouiTextKind.GroupTitle,
            color = CouiTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = CouiDimens.PageHorizontalMargin,
                top = CouiDimens.Space12,
                bottom = CouiDimens.Space6,
            ),
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            enableItemAnimation = false,
        ) {
            items(histories.distinct(), key = { it }) { history ->
                val interaction = remember(history) { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .couiButtonFeedback(CouiTheme.isDark, interaction)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                        ) { onHistoryClick(history) }
                        .padding(horizontal = CouiDimens.PageHorizontalMargin, vertical = CouiDimens.Space12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CouiText(
                        text = history,
                        kind = CouiTextKind.ItemTitle,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    CouiTopBarTextAction(
                        text = stringResource(R.string.delete),
                        onClick = { onDeleteHistory(history) },
                        color = CouiTheme.colorScheme.accent,
                    )
                }
            }
        }
    }
}

/** 结果区：三态交给 [CouiPageStateHost]，网格与分页脚按设置切换。 */
@Composable
private fun CouiSearchResults(
    state: PageState<PagedList<HanimeSearchResult>>,
    hideWatched: Boolean,
    showPlayedIndicator: Boolean,
    paginationMode: Boolean,
    gridState: LazyGridState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onGoToPage: (Int) -> Unit,
    onVideoClick: (String) -> Unit,
    onVideoLongClick: (String, String) -> Unit,
    contentPadding: PaddingValues,
) {
    val videos = state.dataOrNull?.items?.list.orEmpty()
    val visible = if (hideWatched) videos.filterNot { it.watched == true } else videos
    // 隐藏已观看后一条不剩时给出专门提示，而不是普通空态。
    if (hideWatched && videos.isNotEmpty() && visible.isEmpty()) {
        CouiEmptyState(hint = stringResource(R.string.search_all_results_watched_hidden))
        return
    }

    val columns = rememberVideoGridColumns()
    gridState.LoadMoreEffect(state, enabled = !paginationMode) { onLoadMore() }

    HanimePullToRefreshBox(
        isRefreshing = state.isPullRefreshing,
        onRefresh = onRetry,
        modifier = Modifier.fillMaxSize(),
    ) {
        CouiPageStateHost(
            state = state,
            modifier = Modifier.fillMaxSize(),
            emptyHint = stringResource(R.string.search_no_results),
            onRetry = onRetry,
        ) { paged ->
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = contentPadding,
                horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
                verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
                enableItemAnimation = false,
            ) {
                if (visible.isNotEmpty()) {
                    item(
                        key = "long_press_copy_hint",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        CouiText(
                            text = stringResource(R.string.long_press_to_copy),
                            kind = CouiTextKind.GroupFooter,
                            color = CouiTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = CouiDimens.Space4),
                        )
                    }
                }
                items(visible, key = { it.videoCode }) { video ->
                    CouiVideoTile(
                        video = video,
                        wideCover = video.itemType == HanimeInfo.NORMAL,
                        isWatched = showPlayedIndicator && video.watched == true,
                        onClick = onVideoClick,
                        onLongClick = onVideoLongClick,
                    )
                }
                if (visible.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        if (paginationMode) {
                            PaginationPager(
                                currentPage = paged.page.coerceAtLeast(1),
                                totalPages = paged.totalPages,
                                onPageSelected = onGoToPage,
                                modifier = Modifier.padding(vertical = CouiDimens.Space4),
                            )
                        } else {
                            CouiLoadMoreFooter(state = state, onRetry = onLoadMore)
                        }
                    }
                }
            }
        }
    }
}

/**
 * COUI 视频磁贴：封面贴卡片上沿、标题与元信息带内边距。
 *
 * 搜索与订阅两处结果网格共用同一磁贴，避免同一视觉在两处漂移。
 * [wideCover] 为 true 用 16:9 横图（普通视频），false 用 3:4 竖图（精简卡片）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CouiVideoTile(
    video: VideoItemType,
    modifier: Modifier = Modifier,
    wideCover: Boolean = true,
    isWatched: Boolean = false,
    onClick: (String) -> Unit,
    onLongClick: (String, String) -> Unit = { _, _ -> },
) {
    val scheme = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .clip(CouiPageCardShape)
            .background(scheme.card)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = { onClick(video.videoCode) },
                onLongClick = { onLongClick(video.videoCode, video.title) },
            ),
    ) {
        Box {
            RetryableImage(
                model = video.coverUrl,
                contentDescription = video.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (wideCover) 16f / 9f else 3f / 4f),
                placeholder = painterResource(R.drawable.h_chan_loading),
                error = painterResource(R.drawable.h_chan_load_failed),
                contentScale = ContentScale.Crop,
            )
            if (isWatched) {
                // 角标压在图片上，遮罩取「图片遮罩色」而不是页面表面色（浅色下后者是近白底）。
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(CouiDimens.Space6)
                        .clip(CouiCapsuleShape)
                        .background(HanimeImageOverlay.Scrim)
                        .padding(horizontal = CouiDimens.Space6, vertical = CouiDimens.Space2),
                ) {
                    CouiText(
                        text = stringResource(R.string.played),
                        kind = CouiTextKind.ItemSummary,
                        color = HanimeImageOverlay.Content,
                    )
                }
            }
            video.duration?.let { duration ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(CouiDimens.Space6)
                        .clip(CouiCapsuleShape)
                        .background(HanimeImageOverlay.Scrim)
                        .padding(horizontal = CouiDimens.Space6, vertical = CouiDimens.Space2),
                ) {
                    CouiText(
                        text = duration,
                        kind = CouiTextKind.ItemSummary,
                        color = HanimeImageOverlay.Content,
                    )
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(CouiDimens.Space10),
            verticalArrangement = Arrangement.spacedBy(CouiDimens.Space2),
        ) {
            CouiText(
                text = video.title,
                kind = CouiTextKind.ItemTitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val artist = video.currentArtist
            if (!artist.isNullOrBlank()) {
                CouiText(
                    text = artist,
                    kind = CouiTextKind.ItemSummary,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                video.views?.let { views ->
                    CouiText(
                        text = DisplayTextLocalizer.localizeViews(views),
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(CouiDimens.Space8))
                }
                Spacer(Modifier.weight(1f))
                video.uploadTime?.let { uploadTime ->
                    CouiText(
                        text = DisplayTextLocalizer.localizeRelativeTime(uploadTime),
                        kind = CouiTextKind.ItemSummary,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
