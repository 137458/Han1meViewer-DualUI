// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.subscription

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.Divider
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.MySubscriptions
import com.yenaly.han1meviewer.logic.model.SubscriptionItem
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.logic.state.isPullRefreshing
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.component.list.HanimePullToRefreshBox
import com.yenaly.han1meviewer.ui.component.list.PaginationPager
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyRow
import com.yenaly.han1meviewer.ui.component.list.lazy.occurrenceKeys
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.component.list.lazy.LoadMoreEffect
import com.yenaly.han1meviewer.ui.component.video.RetryableImage
import com.yenaly.han1meviewer.ui.component.video.rememberVideoGridColumns
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiTag
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.coui.page.library.CouiLoadMoreFooter
import com.yenaly.han1meviewer.ui.coui.page.search.CouiVideoTile
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.SearchRoute
import com.yenaly.han1meviewer.ui.navigation.SubscriptionRoute
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import com.yenaly.han1meviewer.ui.subscription.screen.SubscriptionEvent
import com.yenaly.han1meviewer.ui.subscription.viewmodel.MySubscriptionsViewModel
import com.yenaly.han1meviewer.util.clip.copyTextToClipboard
import com.yenaly.han1meviewer.util.getHanimeSearchShareText
import com.yenaly.han1meviewer.util.getHanimeShareText
import kotlinx.coroutines.launch

/**
 * 我的订阅的 ColorOS 实现（P4-C3，A 路线）。
 *
 * 作者横排与视频网格都按 COUI 重排：视频磁贴复用搜索页的 [CouiVideoTile]，
 * 保证同一视觉在两处不漂移。数据仍来自同一个 [MySubscriptionsViewModel]。
 * 订阅是顶层 Tab，因此顶栏不提供返回。
 */
@Composable
fun CouiSubscriptionScreen(key: SubscriptionRoute) {
    val viewModel: MySubscriptionsViewModel = hiltViewModel()
    val navigator = rememberCouiNavigator()
    val copiedText = stringResource(R.string.copy_to_clipboard)

    UiEffectHost(effects = viewModel.effects)
    val state by viewModel.subscriptionsState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        if (state is PageState.Loading && state.dataOrNull == null) viewModel.refresh()
    }

    val onEvent: (SubscriptionEvent) -> Unit = { event ->
        when (event) {
            SubscriptionEvent.OnBack -> Unit
            is SubscriptionEvent.OnClickArtist -> navigator?.navigateSafely(SearchRoute(query = event.artistName))
            is SubscriptionEvent.OnLongClickArtist -> {
                copyTextToClipboard(getHanimeSearchShareText(event.artistName))
                GlobalToasts.show(copiedText, level = GlobalToasts.ToastLevel.INFO)
            }

            is SubscriptionEvent.OnClickVideo -> navigator?.navigateSafely(VideoRoute(event.videoCode))
            is SubscriptionEvent.OnLongClickVideo -> {
                copyTextToClipboard(getHanimeShareText(event.title, event.videoCode))
                GlobalToasts.show(copiedText, level = GlobalToasts.ToastLevel.INFO)
            }

            SubscriptionEvent.OnRefresh -> viewModel.refresh()
            SubscriptionEvent.OnLoadMore -> viewModel.loadMore()
            is SubscriptionEvent.OnGoToPage -> viewModel.goToPage(event.page)
        }
    }

    CouiSubscriptionContent(
        state = state,
        onEvent = onEvent,
        paginationMode = Preferences.searchPagination,
    )
}

/** 订阅页无状态内容：作者横排 + 视频网格 + 三态 + 分页脚，供截图与回归使用。 */
@Composable
fun CouiSubscriptionContent(
    state: PageState<PagedList<MySubscriptions>>,
    onEvent: (SubscriptionEvent) -> Unit,
    modifier: Modifier = Modifier,
    gridState: LazyGridState = rememberLazyGridState(),
    paginationMode: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val videoColumns = rememberVideoGridColumns()
    val paged = state.dataOrNull
    val artists = paged?.items?.subscriptions.orEmpty()
    val videos = paged?.items?.subscriptionsVideos.orEmpty()
    val footerSpan = videoColumns

    gridState.LoadMoreEffect(state, enabled = !paginationMode) { onEvent(SubscriptionEvent.OnLoadMore) }

    CouiScaffold(
        modifier = modifier,
        title = stringResource(R.string.my_subscribe),
        // 顶层 Tab：不提供返回入口，与 HyperOS 订阅页一致。
        onBack = null,
    ) { padding ->
        // 顶栏让位折进网格的 contentPadding：正文从顶栏下缘开始，滚动时从顶栏下方滑过，
        // 顶栏的渐进模糊才有内容可采样。订阅是顶层 Tab，底部还要再叠加浮层底栏高度。
        val topInset = padding.calculateTopPadding()
        val gridContentPadding = PaddingValues(
            start = CouiDimens.PageHorizontalMargin,
            end = CouiDimens.PageHorizontalMargin,
            top = topInset + CouiDimens.PageHorizontalMargin,
            bottom = padding.calculateBottomPadding() +
                LocalNavigationSuiteBottomInset.current +
                CouiDimens.PageBottomPadding,
        )
        HanimePullToRefreshBox(
            isRefreshing = state.isPullRefreshing,
            onRefresh = { onEvent(SubscriptionEvent.OnRefresh) },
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
                onRetry = { onEvent(SubscriptionEvent.OnRefresh) },
            ) { info ->
                LazyVerticalGrid(
                    columns = GridCells.Fixed(videoColumns),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = gridContentPadding,
                    horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
                    verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
                    enableItemAnimation = false,
                ) {
                    if (artists.isNotEmpty() || videos.isNotEmpty()) {
                        item(
                            key = "long_press_copy_hint",
                            span = { GridItemSpan(footerSpan) },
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
                    if (artists.isNotEmpty()) {
                        item(span = { GridItemSpan(footerSpan) }) {
                            CouiArtistRow(
                                artists = artists,
                                onClickArtist = { onEvent(SubscriptionEvent.OnClickArtist(it)) },
                                onLongClickArtist = { onEvent(SubscriptionEvent.OnLongClickArtist(it)) },
                            )
                        }
                        item(span = { GridItemSpan(footerSpan) }) {
                            Divider(modifier = Modifier.padding(vertical = CouiDimens.Space4))
                        }
                    }
                    items(info.items.subscriptionsVideos, key = { it.videoCode }) { video ->
                        CouiVideoTile(
                            video = video,
                            onClick = { onEvent(SubscriptionEvent.OnClickVideo(it)) },
                            onLongClick = { code, title ->
                                onEvent(SubscriptionEvent.OnLongClickVideo(code, title))
                            },
                        )
                    }
                    if (videos.isNotEmpty()) {
                        item(span = { GridItemSpan(footerSpan) }) {
                            if (paginationMode) {
                                PaginationPager(
                                    currentPage = paged?.page?.coerceAtLeast(1) ?: 1,
                                    totalPages = paged?.totalPages ?: 1,
                                    onPageSelected = { page ->
                                        onEvent(SubscriptionEvent.OnGoToPage(page))
                                        scope.launch { gridState.scrollToItem(0) }
                                    },
                                    modifier = Modifier.padding(vertical = CouiDimens.Space4),
                                )
                            } else {
                                CouiLoadMoreFooter(
                                    state = state,
                                    onRetry = { onEvent(SubscriptionEvent.OnLoadMore) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 已订阅作者横排：圆形头像 + 名字，横向滚动。
 *
 * 超出一屏时右侧给出「向右滑动」提示，与原订阅页的溢出提示语义一致。
 */
@Composable
private fun CouiArtistRow(
    artists: List<SubscriptionItem>,
    onClickArtist: (String) -> Unit,
    onLongClickArtist: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CouiText(
                text = stringResource(R.string.subscribed_artists_count, artists.size),
                kind = CouiTextKind.GroupTitle,
                color = CouiTheme.colorScheme.onSurfaceVariant,
            )
            if (artists.size > 4) {
                Box(Modifier.weight(1f))
                CouiTag(text = stringResource(R.string.swipe_more))
            }
        }
        val artistKeys = remember(artists) { artists.occurrenceKeys { it.artistName } }
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
            enableItemAnimation = false,
        ) {
            itemsIndexed(artists, key = { index, _ -> artistKeys[index] }) { index, artist ->
                CouiArtistCell(
                    artist = artist,
                    onClick = { onClickArtist(artist.artistName) },
                    onLongClick = { onLongClickArtist(artist.artistName) },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CouiArtistCell(
    artist: SubscriptionItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(64.dp)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space4),
    ) {
        RetryableImage(
            model = artist.avatar,
            contentDescription = artist.artistName,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(CouiTheme.colorScheme.container),
            placeholder = painterResource(R.drawable.h_chan_loading),
            error = painterResource(R.drawable.h_chan_load_failed),
            contentScale = ContentScale.Crop,
        )
        CouiText(
            text = artist.artistName,
            kind = CouiTextKind.ItemSummary,
            color = CouiTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}