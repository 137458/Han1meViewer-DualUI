package com.yenaly.han1meviewer.ui.search.screen

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.SearchHistoryEntity
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.logic.state.isPullRefreshing
import com.yenaly.han1meviewer.ui.component.layout.CollapsingHeaderBox
import com.yenaly.han1meviewer.ui.component.list.HanimePullToRefreshBox
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.search.model.SearchIdleState
import com.yenaly.han1meviewer.ui.search.model.resolveSearchIdleState
import com.yenaly.han1meviewer.ui.search.model.searchSuggestions
import com.yenaly.han1meviewer.ui.search.viewmodel.SearchViewModel
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** 滚动位置写回 SavedStateHandle 的最小间隔：滚动帧率远高于恢复位置所需的精度。 */
private const val SCROLL_STATE_WRITE_INTERVAL_MS = 200L

// ─────────────────────────────────────────────
// 搜索主屏幕
// ─────────────────────────────────────────────

@Composable
fun SearchScreen(
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel,
    onBack: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onLongPressCopy: (String, String) -> Unit,
    onOpenAdvancedSearch: () -> Unit,
    initialQuery: String? = null,
) {
    val searchState by viewModel.searchStateFlow.collectAsStateWithLifecycle()
    val searchResults = searchState.dataOrNull?.items?.list.orEmpty()

    var searchQuery by rememberSaveable(initialQuery) { mutableStateOf(initialQuery ?: "") }
    // null = 历史/联想还没查回来：正文据此留白，避免先闪一帧空态
    var histories by remember { mutableStateOf<List<SearchHistoryEntity>?>(null) }
    var hasSearched by rememberSaveable(initialQuery) { mutableStateOf(false) }
    var isSearchFocused by remember { mutableStateOf(false) }
    var isCriteriaVisible by rememberSaveable { mutableStateOf(true) }
    var isLeavingScreen by remember { mutableStateOf(false) }
    val hideWatched by viewModel.hideWatched.collectAsStateWithLifecycle()

    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = viewModel.gridFirstVisibleItemIndex,
        initialFirstVisibleItemScrollOffset = viewModel.gridFirstVisibleItemScrollOffset,
    )
    val focusReq = remember { FocusRequester() }
    val focusMgr = LocalFocusManager.current
    val kb = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val showPlayedIndicator = Preferences.showPlayedIndicator
    val searchPagination = Preferences.searchPagination

    // 搜索执行
    fun executeSearch(page: Int) {
        viewModel.getHanimeSearchResult(
            page,
            viewModel.query,
            viewModel.genre,
            viewModel.sort,
            viewModel.broad,
            viewModel.getSearchDate(),
            viewModel.duration,
            viewModel.flattenTags(),
            viewModel.flattenBrands()
        )
    }

    fun doSearch(resetScroll: Boolean = false) {
        viewModel.clearHanimeSearchResult()
        if (resetScroll) {
            viewModel.gridFirstVisibleItemIndex = 0
            viewModel.gridFirstVisibleItemScrollOffset = 0
            scope.launch {
                gridState.scrollToItem(0)
            }
        }
        executeSearch(1)
    }

    fun hasAdvancedFilters(): Boolean {
        return viewModel.genre != null ||
                viewModel.sort != null ||
                viewModel.duration != null ||
                viewModel.getSearchDate() != null ||
                viewModel.tagMap.size() > 0 ||
                viewModel.brandMap.size() > 0 ||
                viewModel.broad
    }

    val hasSearchResults = searchResults.isNotEmpty()
    val filter = remember(
        viewModel.genre,
        viewModel.sort,
        viewModel.duration,
        viewModel.getSearchDate(),
        viewModel.broad,
        viewModel.tagMap.size(),
        viewModel.brandMap.size(),
    ) {
        SearchFilter(
            genre = viewModel.genre,
            sort = viewModel.sort,
            duration = viewModel.duration,
            releaseDate = viewModel.getSearchDate(),
            tagCount = viewModel.flattenTags().size,
            brandCount = viewModel.flattenBrands().size,
            broad = viewModel.broad,
        )
    }

    // 初始 query 自动搜索
    LaunchedEffect(initialQuery) {
        val query = initialQuery?.trim().orEmpty()
        if (query.isNotBlank() && !hasSearched) {
            hasSearched = true
            searchQuery = query
            viewModel.query = query
            focusMgr.clearFocus()
            kb?.hide()
            viewModel.insertSearchHistory(SearchHistoryEntity(query = query))
            doSearch()
        }
    }
    // 高级搜索参数（genre/sort 等）自动搜索
    LaunchedEffect(Unit) {
        if (!hasSearched && hasAdvancedFilters()) {
            hasSearched = true
            focusMgr.clearFocus()
            kb?.hide()
            doSearch()
        }
    }
    // 高级搜索面板发起的新搜索：请求已由 VM 发出，这里只同步页面自身状态；Toast 由 UiEffectHost 统一展示
    UiEffectHost(effects = viewModel.effects) { effect ->
        if (effect !is SearchViewModel.SearchEffect.NewSearchStarted) return@UiEffectHost
        hasSearched = true
        searchQuery = viewModel.query.orEmpty()
        // 新搜索已经开始，键盘不该再占着正文
        focusMgr.clearFocus()
        kb?.hide()
        // 回到顶部；不再调用 VM（请求已由 triggerNewSearch 发出）
        viewModel.gridFirstVisibleItemIndex = 0
        viewModel.gridFirstVisibleItemScrollOffset = 0
        gridState.scrollToItem(0)
    }

    // 滚动位置只用于恢复，不需要逐帧落盘：节流到每 200ms 至多写一次，离开页面时再补写
    // 最终位置，采样窗口内最后一次滚动不会丢。
    LaunchedEffect(gridState) {
        var lastWriteAt = 0L
        snapshotFlow {
            gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
        }.distinctUntilChanged().collect { (index, offset) ->
            val now = SystemClock.uptimeMillis()
            if (now - lastWriteAt < SCROLL_STATE_WRITE_INTERVAL_MS) return@collect
            lastWriteAt = now
            viewModel.gridFirstVisibleItemIndex = index
            viewModel.gridFirstVisibleItemScrollOffset = offset
        }
    }
    DisposableEffect(gridState) {
        onDispose {
            viewModel.gridFirstVisibleItemIndex = gridState.firstVisibleItemIndex
            viewModel.gridFirstVisibleItemScrollOffset = gridState.firstVisibleItemScrollOffset
        }
    }

    // 最近搜索 / 联想：关键词停顿 300ms 后才查一次 Room（防抖、去重、剔除当前输入都在 searchSuggestions 内）
    LaunchedEffect(Unit) {
        snapshotFlow { searchQuery }
            .searchSuggestions(debounceMillis = 300L) { keyword ->
                viewModel.loadAllSearchHistories(keyword)
            }
            .collect { histories = it }
    }

    // 焦点请求是一次性的 UI 意图，只在首次进入搜索页时发生一次。
    // 旧实现把它挂在 hasSearchResults 上：提交搜索会先 clearHanimeSearchResult() 清空结果集，
    // hasSearchResults 由 true 落回 false，同一个 effect 便重新触发 requestFocus，加载期间键盘二次弹出。
    var hasRequestedInitialFocus by remember { mutableStateOf(false) }
    LaunchedEffect(initialQuery) {
        if (hasRequestedInitialFocus) return@LaunchedEffect
        hasRequestedInitialFocus = true
        // 已经提交过搜索（含 rememberSaveable 恢复的状态）时不再抢焦点：0 结果的搜索页返回时不该弹出键盘
        if (initialQuery.isNullOrBlank() && !hasSearched &&
            !hasAdvancedFilters() && !hasSearchResults
        ) {
            focusReq.requestFocus()
        }
    }

    LaunchedEffect(filter.isNotEmpty()) {
        if (filter.isNotEmpty()) isCriteriaVisible = true
    }
    LaunchedEffect(hasSearchResults) {
        if (!hasSearchResults) isCriteriaVisible = true
    }
    LaunchedEffect(gridState, hasSearchResults, filter.isNotEmpty()) {
        if (!hasSearchResults || !filter.isNotEmpty()) return@LaunchedEffect

        var previousIndex = gridState.firstVisibleItemIndex
        var previousOffset = gridState.firstVisibleItemScrollOffset
        snapshotFlow {
            gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
        }.distinctUntilChanged().collect { (index, offset) ->
            val movedForward =
                index > previousIndex || (index == previousIndex && offset > previousOffset)
            val movedBackward =
                index < previousIndex || (index == previousIndex && offset < previousOffset)

            when {
                index == 0 && offset == 0 -> isCriteriaVisible = true
                movedForward -> isCriteriaVisible = false
                movedBackward -> isCriteriaVisible = true
            }

            previousIndex = index
            previousOffset = offset
        }
    }

    fun clearSearchCriteria(
        clearGenre: Boolean = false,
        clearSort: Boolean = false,
        clearDuration: Boolean = false,
        clearTags: Boolean = false,
        clearBrands: Boolean = false,
        clearBroad: Boolean = false,
    ) {
        if (clearGenre) viewModel.genre = null
        if (clearSort) viewModel.sort = null
        if (clearDuration) {
            viewModel.duration = null
            viewModel.year = null
            viewModel.month = null
            viewModel.approxTime = null
        }
        if (clearTags) viewModel.tagMap.clear()
        if (clearBrands) viewModel.brandMap.clear()
        if (clearBroad) viewModel.broad = false
        doSearch(resetScroll = true)
    }

    fun handleBack() {
        if (isLeavingScreen) return
        isLeavingScreen = true
        onBack()
    }

    // 返回键：有焦点时先关键盘
    BackHandler(enabled = isSearchFocused) { focusMgr.clearFocus(); kb?.hide() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface)
    ) {
        SearchAppBar(searchQuery, { searchQuery = it }, onSearch = {
            val q = searchQuery.trim()
            val shouldSearch = q.isNotBlank() || hasAdvancedFilters()
            if (shouldSearch) {
                hasSearched = true; viewModel.query = q.ifBlank { null }
                focusMgr.clearFocus(); kb?.hide()
                if (q.isNotBlank()) {
                    viewModel.insertSearchHistory(
                        SearchHistoryEntity(query = q)
                    )
                }
                doSearch(resetScroll = true)
            }
        }, ::handleBack, onOpenAdvancedSearch, { isSearchFocused = it }, focusReq,
            showWatchedFilter = hasSearched,
            hideWatched = hideWatched,
            onToggleHideWatched = {
                viewModel.setHideWatched(!hideWatched)
            })

        HorizontalDivider(color = MiuixTheme.colorScheme.dividerLine)
        CollapsingHeaderBox(
            headerVisible = filter.isNotEmpty() && isCriteriaVisible,
            modifier = Modifier.fillMaxSize(),
            header = {
                ActiveSearchCriteria(
                    filter = filter,
                    viewModel = viewModel,
                    onClearAll = {
                        clearSearchCriteria(
                            clearGenre = true,
                            clearSort = true,
                            clearDuration = true,
                            clearTags = true,
                            clearBrands = true,
                            clearBroad = true,
                        )
                    },
                    onClearGenre = { clearSearchCriteria(clearGenre = true) },
                    onClearSort = { clearSearchCriteria(clearSort = true) },
                    onClearDuration = { clearSearchCriteria(clearDuration = true) },
                    onClearTagCount = { clearSearchCriteria(clearTags = true) },
                    onClearBrandCount = { clearSearchCriteria(clearBrands = true) },
                    onClearBroad = { clearSearchCriteria(clearBroad = true) },
                )
            },
        ) { contentPaddingTop ->
            HanimePullToRefreshBox(
                isRefreshing = searchState.isPullRefreshing,
                // 未搜索态没有结果集可刷新：此前下拉会用空条件发一次请求，结果因 hasSearched=false 永不渲染
                onRefresh = { if (hasSearched) executeSearch(1) },
                modifier = Modifier.fillMaxSize(),
                enabled = hasSearched,
                indicatorTopPadding = contentPaddingTop,
            ) {
                if (hasSearched) {
                    // 隐藏已观看的视频
                    val showResults =
                        if (hideWatched) searchResults.filterNot { it.watched == true } else searchResults
                    val allResultsWatched =
                        hideWatched && searchResults.isNotEmpty() && showResults.isEmpty()
                    Box(Modifier.fillMaxSize()) {
                        if (allResultsWatched) {
                            EmptyContent(hint = stringResource(R.string.search_all_results_watched_hidden))
                        } else {
                            SearchStateIndicator(
                                state = searchState,
                                resultCount = showResults.size,
                                onRetry = { executeSearch(1) },
                            )
                        }
                        if (showResults.isNotEmpty()) {
                            SearchResultsGrid(
                                showResults,
                                searchState,
                                showPlayedIndicator,
                                onOpenVideo,
                                onLongPressCopy,
                                onLoadMore = { executeSearch((searchState.dataOrNull?.page ?: 0) + 1) },
                                onGoToPage = { newPage ->
                                    executeSearch(newPage)
                                    scope.launch { gridState.scrollToItem(0) }
                                },
                                gridState,
                                contentPaddingTop = contentPaddingTop,
                            )
                        }
                    }
                } else {
                    // 未搜索态：有关键词显示联想，无关键词显示最近搜索，两者都没有时给引导空态而不是一片空白
                    when (val idleState = resolveSearchIdleState(searchQuery, histories)) {
                        SearchIdleState.Loading -> Unit

                        SearchIdleState.Empty -> EmptyContent(
                            hint = stringResource(R.string.search_video_hint),
                        )

                        is SearchIdleState.Entries -> Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = contentPaddingTop),
                        ) {
                            idleState.titleRes?.let { titleRes ->
                                Text(
                                    stringResource(titleRes),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                            SearchHistoryList(
                                idleState.entries,
                                { query ->
                                    searchQuery = query; hasSearched = true; viewModel.query =
                                    query; focusMgr.clearFocus(); kb?.hide(); viewModel.insertSearchHistory(
                                    SearchHistoryEntity(query = query)
                                ); doSearch(resetScroll = true)
                                },
                                { h ->
                                    viewModel.deleteSearchHistory(h); histories =
                                    histories?.filter { it.id != h.id }
                                })
                        }
                    }
                }
            }
        }
    }
}
