package com.yenaly.han1meviewer.ui.subscription.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.MySubscriptions
import com.yenaly.han1meviewer.logic.model.SubscriptionItem
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.ui.component.list.LoadMoreFooter
import com.yenaly.han1meviewer.ui.component.list.PaginationPager
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyRow
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.component.list.lazy.LoadMoreEffect
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeArtists
import com.yenaly.han1meviewer.ui.component.preview.fakeVideos
import com.yenaly.han1meviewer.ui.component.video.ArtistItem
import com.yenaly.han1meviewer.ui.component.video.VideoCardItem
import com.yenaly.han1meviewer.ui.component.video.rememberVideoGridColumns
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.theme.ArtistIconSize
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import com.yenaly.han1meviewer.ui.theme.SpacingNormal
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 订阅页面 Content 层。纯 UI，不持有 ViewModel。
 *
 * 直接消费分页页状态：数据、页码、刷新 / 加载更多进行中都在 [state] 里。
 *
 * @param state 分页页状态
 * @param onEvent 用户事件回调
 * @param gridState LazyGrid 滚动状态（UI 框架层）
 */
@Composable
fun SubscriptionContent(
    state: PageState<PagedList<MySubscriptions>>,
    onEvent: (SubscriptionEvent) -> Unit,
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
    searchPagination: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val paged = state.dataOrNull ?: return
    val artists = paged.items.subscriptions
    val videos = paged.items.subscriptionsVideos
    val videoColumns = rememberVideoGridColumns()
    val artistRows = 3
    val scope = rememberCoroutineScope()
    gridState.LoadMoreEffect(state, enabled = !searchPagination) { onEvent(SubscriptionEvent.OnLoadMore) }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(videoColumns),
            modifier = Modifier.fillMaxSize(),
            // 外层 HanimeScaffold 的顶部与底部系统栏由 contentPadding 折入，浮层底栏占位高度另经
            // LocalNavigationSuiteBottomInset 下发，两者相加才让最后一行浮到底栏之上。
            contentPadding = PaddingValues(
                start = SpacingMedium,
                top = contentPadding.calculateTopPadding() + SpacingMedium,
                end = SpacingMedium,
                bottom = contentPadding.calculateBottomPadding() +
                    LocalNavigationSuiteBottomInset.current +
                    SpacingMedium,
            ),
            horizontalArrangement = Arrangement.spacedBy(SpacingMedium),
            verticalArrangement = Arrangement.spacedBy(SpacingMedium)
        ) {
            if (artists.isNotEmpty() || videos.isNotEmpty()) {
                item(
                    key = "long_press_copy_hint",
                    span = { GridItemSpan(videoColumns) },
                ) {
                    Text(
                        text = stringResource(R.string.long_press_to_copy),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                    )
                }
            }
            item(span = { GridItemSpan(videoColumns) }) {
                ArtistListSection(
                    artists = artists,
                    artistRows = artistRows,
                    onClickArtist = {
                        onEvent(SubscriptionEvent.OnClickArtist(it))
                    },
                    onLongClickArtist = {
                        onEvent(SubscriptionEvent.OnLongClickArtist(it))
                    },
                )
            }

            item(span = { GridItemSpan(videoColumns) }) {
                HorizontalDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SpacingMedium),
                    thickness = 1.dp,
                    color = MiuixTheme.colorScheme.dividerLine
                )
            }

            items(
                items = videos,
                key = { it.videoCode }
            ) { video ->
                Box(
                    modifier = Modifier.animateItem()
                ) {
                    VideoCardItem(
                        videoItem = video,
                        onClickVideosItem = {
                            onEvent(
                                SubscriptionEvent.OnClickVideo(video.videoCode)
                            )
                        },
                        onLongClickVideosItem = { code, title ->
                            onEvent(SubscriptionEvent.OnLongClickVideo(code, title))
                        },
                    )
                }
            }
            if (videos.isNotEmpty()) {
                item(span = { GridItemSpan(videoColumns) }) {
                    if (searchPagination) {
                        PaginationPager(
                            currentPage = paged.page.coerceAtLeast(1),
                            totalPages = paged.totalPages,
                            onPageSelected = { page ->
                                onEvent(SubscriptionEvent.OnGoToPage(page))
                                scope.launch { gridState.scrollToItem(0) }
                            },
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    } else {
                        LoadMoreFooter(
                            state = state,
                            onRetry = { onEvent(SubscriptionEvent.OnLoadMore) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * 已订阅作者横向列表区域。
 */
@Composable
private fun ArtistListSection(
    artists: List<SubscriptionItem>,
    artistRows: Int,
    onClickArtist: (String) -> Unit,
    onLongClickArtist: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    val artistColumnCount = maxOf(1, (artists.size + artistRows - 1) / artistRows)
    val showArtistOverflowHint by remember(listState) {
        derivedStateOf { listState.canScrollForward }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.subscribed_artists_count, artists.size),
                style = MiuixTheme.textStyles.title3,
                color = MiuixTheme.colorScheme.onSurface,
            )
            AnimatedVisibility(visible = showArtistOverflowHint) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.swipe_more),
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_arrow_forward_24),
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.width(16.dp)
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            LazyRow(
                state = listState,
                enableItemAnimation = false,
                contentPadding = PaddingValues(end = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(SpacingNormal),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
            ) {
                items(
                    count = artistColumnCount,
                    key = { columnIndex ->
                        val firstArtist = artists.getOrNull(columnIndex * artistRows)?.artistName
                        "artist-col-$columnIndex-${firstArtist.orEmpty()}"
                    },
                ) { columnIndex ->
                    Column(
                        modifier = Modifier.width(ArtistIconSize),
                        verticalArrangement = Arrangement.spacedBy(SpacingNormal)
                    ) {
                        repeat(artistRows) { rowIndex ->
                            val itemIndex = columnIndex * artistRows + rowIndex
                            val artist = artists.getOrNull(itemIndex)
                            if (artist != null) {
                                ArtistItem(
                                    artist = artist,
                                    onClickArtist = { onClickArtist(artist.artistName) },
                                    onLongClickArtist = { onLongClickArtist(artist.artistName) },
                                )
                            } else {
                                Spacer(modifier = Modifier.width(ArtistIconSize))
                            }
                        }
                    }
                }
            }
            if (showArtistOverflowHint) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(32.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MiuixTheme.colorScheme.surface,
                                )
                            )
                        )
                )
            }
        }
    }
}

@Preview(device = "spec:width=411dp,height=891dp", showBackground = true)
@Composable
private fun PreviewSubscriptionContent() {
    ComponentPreview {
        SubscriptionContent(
            state = PageState.Success(
                PagedList(MySubscriptions(fakeArtists, fakeVideos, maxPage = 1), page = 1, hasMore = false)
            ),
            onEvent = {},
            gridState = LazyGridState(),
        )
    }
}
