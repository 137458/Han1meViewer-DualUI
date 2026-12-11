package com.yenaly.han1meviewer.ui.playlist.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.Playlists
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.ui.component.content.rememberRandomLoadingHint
import com.yenaly.han1meviewer.ui.component.list.LoadMoreFooter
import com.yenaly.han1meviewer.ui.component.list.PageContent
import com.yenaly.han1meviewer.ui.component.list.PaginationPager
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.component.list.lazy.LoadMoreEffect
import com.yenaly.han1meviewer.ui.component.video.getColumnCount
import com.yenaly.han1meviewer.ui.playlist.model.PlaylistEvent
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import kotlinx.coroutines.launch

/**
 * 播放清单主列表 Content 层。纯 UI，不持有 ViewModel。
 *
 * 直接消费分页页状态：数据、页码、刷新 / 加载更多进行中都在 [state] 里。
 *
 * @param state 分页页状态
 * @param onEvent 用户事件回调
 */
@Composable
fun PlaylistContent(
    state: PageState<PagedList<Playlists>>,
    onEvent: (PlaylistEvent) -> Unit,
    searchPagination: Boolean = false,
    loadingMessage: String = rememberRandomLoadingHint(),
    contentPadding: PaddingValues = PaddingValues(),
) {
    val gridState = rememberLazyGridState()
    val playlists = state.dataOrNull?.items?.playlists.orEmpty()
    val scope = rememberCoroutineScope()

    gridState.LoadMoreEffect(state, enabled = !searchPagination) { onEvent(PlaylistEvent.OnLoadMore) }

    PageContent(
        state = state,
        loadingMessage = loadingMessage,
        emptyHint = stringResource(R.string.empty_content),
        onRetry = { onEvent(PlaylistEvent.OnRefresh) },
        isEmpty = { it.items.playlists.isEmpty() },
    ) { paged ->
        LazyVerticalGrid(
            state = gridState,
            // 较窄手机上避免退化成单列，保证播放清单卡片至少两列
            columns = GridCells.Fixed(maxOf(2, getColumnCount(180))),
            contentPadding = PaddingValues(
                start = SpacingMedium,
                end = SpacingMedium,
                top = contentPadding.calculateTopPadding() + SpacingMedium,
                bottom = contentPadding.calculateBottomPadding() + SpacingMedium,
            ),
            horizontalArrangement = Arrangement.spacedBy(SpacingMedium),
            verticalArrangement = Arrangement.spacedBy(SpacingMedium)
        ) {
            items(
                items = paged.items.playlists,
                key = { it.listCode },
            ) { playlist ->
                PlaylistItem(
                    playlist = playlist,
                    modifier = Modifier.height(140.dp)
                ) {
                    onEvent(
                        PlaylistEvent.OnPlaylistClick(
                            playlist.listCode,
                            playlist.title
                        )
                    )
                }
            }
            if (paged.items.playlists.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    if (searchPagination) {
                        PaginationPager(
                            currentPage = paged.page.coerceAtLeast(1),
                            totalPages = paged.totalPages,
                            onPageSelected = { page ->
                                onEvent(PlaylistEvent.OnGoToPage(page))
                                scope.launch { gridState.scrollToItem(0) }
                            },
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    } else {
                        LoadMoreFooter(
                            state = state,
                            onRetry = { onEvent(PlaylistEvent.OnLoadMore) },
                        )
                    }
                }
            }
        }
    }
}