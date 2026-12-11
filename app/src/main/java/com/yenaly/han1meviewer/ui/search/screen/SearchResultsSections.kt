package com.yenaly.han1meviewer.ui.search.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.HanimeInfo.Companion.NORMAL
import com.yenaly.han1meviewer.logic.model.HanimeSearchResult
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.content.ErrorContent
import com.yenaly.han1meviewer.ui.component.content.LoadingContent
import com.yenaly.han1meviewer.ui.component.content.rememberRandomLoadingHint
import com.yenaly.han1meviewer.ui.component.list.LoadMoreFooter
import com.yenaly.han1meviewer.ui.component.list.PaginationPager
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyVerticalGrid
import com.yenaly.han1meviewer.ui.component.list.lazy.LoadMoreEffect
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.component.preview.fakeHomePageVideos
import com.yenaly.han1meviewer.ui.component.video.VideoCardItem
import com.yenaly.han1meviewer.ui.component.video.rememberVideoGridColumns
import com.yenaly.han1meviewer.ui.search.model.searchDateLabel
import com.yenaly.han1meviewer.ui.search.viewmodel.SearchViewModel
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import com.yenaly.han1meviewer.ui.theme.SpacingNormal
import com.yenaly.han1meviewer.ui.theme.VideoNormalCardMinWidth
import com.yenaly.han1meviewer.ui.theme.VideoSimplifiedCardMinWidth
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

// ─────────────────────────────────────────────
// 搜索结果网格
// ─────────────────────────────────────────────

@Composable
fun SearchResultsGrid(
    videos: List<HanimeInfo>, state: PageState<PagedList<HanimeSearchResult>>, showPlayedIndicator: Boolean,
    onVideoClick: (String) -> Unit,
    onVideoLongClick: (String, String) -> Unit,
    onLoadMore: () -> Unit,
    onGoToPage: (Int) -> Unit,
    gridState: LazyGridState, modifier: Modifier = Modifier,
    // 顶部筛选条让位，见 CollapsingHeaderBox
    contentPaddingTop: Dp = 0.dp,
) {
    val searchPagination = Preferences.searchPagination
    val paged = state.dataOrNull
    Box(modifier = modifier.fillMaxSize()) {
        val useNormalGrid = videos.firstOrNull()?.itemType == NORMAL
        val columns = rememberVideoGridColumns(
            minCardWidth = if (useNormalGrid) {
                VideoNormalCardMinWidth
            } else {
                VideoSimplifiedCardMinWidth
            },
        )

        gridState.LoadMoreEffect(state, enabled = !searchPagination, onLoadMore = onLoadMore)

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = SpacingMedium, end = SpacingMedium,
                top = SpacingMedium + contentPaddingTop, bottom = SpacingMedium,
            ),
            horizontalArrangement = Arrangement.spacedBy(SpacingNormal),
            verticalArrangement = Arrangement.spacedBy(SpacingNormal)
        ) {
            if (videos.isNotEmpty()) {
                item(
                    key = "long_press_copy_hint",
                    span = { GridItemSpan(maxLineSpan) },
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
            items(videos, key = { it.videoCode }) {
                VideoCardItem(
                    modifier = Modifier,
                    videoItem = it,
                    isHorizontalCard = it.itemType == NORMAL,
                    isWatched = showPlayedIndicator && it.watched == true,
                    onClickVideosItem = onVideoClick,
                    onLongClickVideosItem = onVideoLongClick
                )
            }
            if (videos.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    if (searchPagination && paged != null) {
                        PaginationPager(
                            currentPage = paged.page.coerceAtLeast(1),
                            totalPages = paged.totalPages,
                            onPageSelected = onGoToPage,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        LoadMoreFooter(state = state, onRetry = onLoadMore)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────
// 搜索状态 / 筛选标签
// ─────────────────────────────────────────────

@Composable
fun SearchStateIndicator(
    state: PageState<PagedList<HanimeSearchResult>>,
    resultCount: Int,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
) {
    val loadingHint = rememberRandomLoadingHint()
    // 有缓存时刷新 / 加载下一页的进行中状态由页脚和下拉指示器表达，这里只管首屏
    when (state) {
        is PageState.Loading -> if (resultCount == 0) {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingContent(message = loadingHint)
            }
        }

        is PageState.Error -> if (state.dataOrNull == null) {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorContent(
                    message = stringResource(
                        R.string.search_load_failed_with_reason,
                        state.throwable.message.orEmpty()
                    ),
                    onRetry = onRetry,
                )
            }
        }

        is PageState.Success -> if (resultCount == 0) {
            EmptyContent(hint = stringResource(R.string.search_no_results))
        }

        else -> Unit
    }
}

data class SearchFilter(
    val genre: String? = null,
    val sort: String? = null,
    val duration: String? = null,
    val releaseDate: String? = null,
    val tagCount: Int = 0,
    val brandCount: Int = 0,
    val broad: Boolean = false,
) {
    fun isNotEmpty() =
        genre != null ||
                sort != null ||
                duration != null ||
                releaseDate != null ||
                tagCount > 0 ||
                brandCount > 0 ||
                broad
}

@Composable
internal fun ActiveSearchCriteria(
    filter: SearchFilter,
    viewModel: SearchViewModel,
    onClearAll: () -> Unit,
    onClearGenre: () -> Unit,
    onClearSort: () -> Unit,
    onClearDuration: () -> Unit,
    onClearTagCount: () -> Unit,
    onClearBrandCount: () -> Unit,
    onClearBroad: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!filter.isNotEmpty()) return

    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        filter.genre?.let {
            val label = viewModel.genres.find { option -> option.searchKey == it }?.name ?: it
            CriteriaChip(
                label = "${stringResource(R.string.type)}: $label",
                onClick = onClearGenre,
            )
        }
        if (filter.tagCount > 0) {
            CriteriaChip(
                label = "${stringResource(R.string.tag)} (${filter.tagCount})",
                onClick = onClearTagCount,
            )
        }
        filter.sort?.let {
            val label = viewModel.sortOptions.find { option -> option.searchKey == it }?.name ?: it
            CriteriaChip(
                label = "${stringResource(R.string.sort_option)}: $label",
                onClick = onClearSort,
            )
        }
        filter.releaseDate?.let { rawDate ->
            // 展示文案随语言变化；filter.releaseDate 本身是发给服务端的固定口径，只作非空判据
            val label = searchDateLabel(viewModel.approxTime, viewModel.year, viewModel.month)
                ?: rawDate
            CriteriaChip(
                label = "${stringResource(R.string.release_date)}: $label",
                onClick = onClearDuration,
            )
        }
        filter.duration?.let {
            val label = viewModel.durations.find { option -> option.searchKey == it }?.name ?: it
            CriteriaChip(
                label = "${stringResource(R.string.duration)}: $label",
                onClick = onClearDuration,
            )
        }
        if (filter.brandCount > 0) {
            CriteriaChip(
                label = "${stringResource(R.string.brand)} (${filter.brandCount})",
                onClick = onClearBrandCount,
            )
        }
        if (filter.broad) {
            CriteriaChip(
                label = stringResource(R.string.pair_widely),
                onClick = onClearBroad,
            )
        }
        CriteriaChip(
            label = stringResource(R.string.reset),
            onClick = onClearAll,
            containerColor = MiuixTheme.colorScheme.surfaceVariant,
            contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

/**
 * 已生效的搜索条件胶囊。
 *
 * Miuix 侧没有 chip / tag 组件，沿用自绘 [Surface]（与 AdvancedSearchChip 同一套做法）。
 */
@Composable
private fun CriteriaChip(
    label: String,
    onClick: () -> Unit,
    containerColor: Color = MiuixTheme.colorScheme.secondaryContainer,
    contentColor: Color = MiuixTheme.colorScheme.onSecondaryContainer,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(currentSkinShapes().capsuleCorner),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MiuixTheme.textStyles.footnote1,
        )
    }
}

// ─────────────────────────────────────────────
// Preview
// ─────────────────────────────────────────────

@Preview(showBackground = true, name = "搜索结果网格")
@Composable
private fun SearchResultsGridPreview() {
    ComponentPreview {
        SearchResultsGrid(
            fakeHomePageVideos,
            PageState.Success(
                PagedList(HanimeSearchResult(fakeHomePageVideos, totalPages = 1), page = 1, hasMore = false)
            ),
            true,
            {},
            { _, _ -> },
            {},
            {},
            rememberLazyGridState()
        )
    }
}
