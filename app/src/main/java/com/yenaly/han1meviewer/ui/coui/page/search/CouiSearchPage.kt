// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.SearchHistoryEntity
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.HanimeSearchResult
import com.yenaly.han1meviewer.logic.model.VideoItemType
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
import com.yenaly.han1meviewer.ui.component.video.RetryableImage
import com.yenaly.han1meviewer.ui.component.video.rememberVideoGridColumns
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiEmptyState
import com.yenaly.han1meviewer.ui.coui.component.CouiPageCardShape
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiTag
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.coui.page.library.CouiLoadMoreFooter
import com.yenaly.han1meviewer.ui.navigation.SearchRoute
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import com.yenaly.han1meviewer.ui.search.screen.AdvancedSearchSheet
import com.yenaly.han1meviewer.ui.search.viewmodel.SearchViewModel
import com.yenaly.han1meviewer.util.clip.copyTextToClipboard
import com.yenaly.han1meviewer.util.getHanimeShareText
import com.yenaly.han1meviewer.util.text.DisplayTextLocalizer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.milliseconds

/**
 * 搜索页的 ColorOS 实现（P4-C3）。
 *
 * 搜索栏、条件胶囊、历史与结果网格全部按 COUI 重排（A 路线）；仅把 31KB 的高级搜索弹层
 * [AdvancedSearchSheet] 原样沿用（B 路线）——它内部有大量子对话框、Tag 分组与表单联动，
 * 重写只会丢功能。数据与请求仍走同一个 [SearchViewModel]。
 */
@Composable
fun CouiSearchScreen(key: SearchRoute) {
    val viewModel: SearchViewModel = hiltViewModel()
    val navigator = rememberCouiNavigator()
    val scope = rememberCoroutineScope()
    val focusMgr = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    val searchState by viewModel.searchStateFlow.collectAsStateWithLifecycle()
    val hideWatched by viewModel.hideWatched.collectAsStateWithLifecycle()

    var query by rememberSaveable(viewModel.query) {
        mutableStateOf(viewModel.query ?: key.query.orEmpty())
    }
    var histories by remember { mutableStateOf<List<String>>(emptyList()) }
    var advancedSheetVisible by rememberSaveable { mutableStateOf(false) }

    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = viewModel.gridFirstVisibleItemIndex,
        initialFirstVisibleItemScrollOffset = viewModel.gridFirstVisibleItemScrollOffset,
    )
    val copiedText = stringResource(R.string.copy_to_clipboard)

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
            viewModel.flattenBrands(),
        )
    }

    fun runSearch(resetScroll: Boolean) {
        viewModel.clearHanimeSearchResult()
        if (resetScroll) {
            viewModel.gridFirstVisibleItemIndex = 0
            viewModel.gridFirstVisibleItemScrollOffset = 0
            scope.launch { gridState.scrollToItem(0) }
        }
        executeSearch(1)
    }

    /** 与 HyperOS 搜索页同一判定：文本或任一高级条件非空即可搜索。 */
    fun hasAdvancedCriteria(): Boolean =
        viewModel.genre != null || viewModel.sort != null || viewModel.duration != null ||
                viewModel.getSearchDate() != null || viewModel.tagMap.size() > 0 ||
                viewModel.brandMap.size() > 0 || viewModel.broad

    // 从 ViewModel 状态派生是否已提交搜索，皮肤热切换后不丢失结果态。
    val submitted = searchState !is PageState.Loading ||
        !viewModel.query.isNullOrBlank() ||
        hasAdvancedCriteria()

    // 统一处理深链高级参数与初始关键词自动搜索；若 ViewModel 已有结果则跳过重拉。
    LaunchedEffect(key.query, key.advancedSearchJson) {
        val alreadyActive = searchState !is PageState.Loading || !viewModel.query.isNullOrBlank()
        if (alreadyActive) return@LaunchedEffect

        key.advancedSearchJson?.let { json ->
            runCatching { Json.decodeFromString<Map<String, String>>(json) }
                .onSuccess { params ->
                    params.forEach { (name, value) ->
                        when (name.uppercase()) {
                            "QUERY" -> {
                                viewModel.query = value
                                query = value
                            }

                            "GENRE" -> viewModel.genre = value
                            "SORT" -> viewModel.sort = value
                            "YEAR" -> viewModel.year = value.toIntOrNull()
                            "MONTH" -> viewModel.month = value.toIntOrNull()
                            "DURATION" -> viewModel.duration = value
                        }
                    }
                }
        }

        val initial = key.query?.trim().orEmpty()
        when {
            initial.isNotBlank() -> {
                query = initial
                viewModel.query = initial
                viewModel.insertSearchHistory(SearchHistoryEntity(query = initial))
                runSearch(resetScroll = true)
            }

            !viewModel.query.isNullOrBlank() || hasAdvancedCriteria() -> {
                val vmQuery = viewModel.query?.trim().orEmpty()
                if (vmQuery.isNotBlank()) {
                    query = vmQuery
                }
                focusMgr.clearFocus()
                keyboard?.hide()
                runSearch(resetScroll = true)
            }
        }
    }

    // 高级弹层自身已发出请求，这里只同步页面状态并回到顶部。
    UiEffectHost(effects = viewModel.effects) { effect ->
        if (effect !is SearchViewModel.SearchEffect.NewSearchStarted) return@UiEffectHost
        query = viewModel.query.orEmpty()
        viewModel.gridFirstVisibleItemIndex = 0
        viewModel.gridFirstVisibleItemScrollOffset = 0
        gridState.scrollToItem(0)
    }

    // 滚动位置回写视图模型，皮肤切换/重建后能回到原处。
    LaunchedEffect(gridState) {
        snapshotFlow { gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                viewModel.gridFirstVisibleItemIndex = index
                viewModel.gridFirstVisibleItemScrollOffset = offset
            }
    }

    // 历史建议防抖：有输入时按关键词模糊查，无输入时取最近 10 条。
    LaunchedEffect(query) {
        val keyword = query.trim()
        if (keyword.isNotEmpty()) {
            delay(300.milliseconds)
            viewModel.loadAllSearchHistories(keyword).collect { list ->
                histories = list.map { it.query }
            }
        } else {
            viewModel.loadAllSearchHistories().collect { list ->
                histories = list.take(10).map { it.query }
            }
        }
    }

    val criteria = couiSearchCriteria(
        genreLabel = viewModel.genre?.let { selected ->
            viewModel.genres.firstOrNull { it.searchKey == selected }?.name ?: selected
        },
        tagCount = viewModel.flattenTags().size,
        sortLabel = viewModel.sort?.let { selected ->
            viewModel.sortOptions.firstOrNull { it.searchKey == selected }?.name ?: selected
        },
        releaseDate = viewModel.getSearchDate(),
        durationLabel = viewModel.duration?.let { selected ->
            viewModel.durations.firstOrNull { it.searchKey == selected }?.name ?: selected
        },
        brandCount = viewModel.flattenBrands().size,
        broad = viewModel.broad,
        labels = CouiSearchCriterionLabels(
            genre = stringResource(R.string.type),
            tag = stringResource(R.string.tag),
            sort = stringResource(R.string.sort_option),
            releaseDate = stringResource(R.string.release_date),
            duration = stringResource(R.string.duration),
            brand = stringResource(R.string.brand),
            broad = stringResource(R.string.pair_widely),
        ),
    )

    if (advancedSheetVisible) {
        AdvancedSearchSheet(viewModel = viewModel, onDismiss = { advancedSheetVisible = false })
    }

    CouiSearchContent(
        query = query,
        onQueryChange = { query = it },
        onSearch = {
            val keyword = query.trim()
            if (keyword.isNotBlank() || hasAdvancedCriteria()) {
                viewModel.query = keyword.ifBlank { null }
                focusMgr.clearFocus()
                keyboard?.hide()
                if (keyword.isNotBlank()) {
                    viewModel.insertSearchHistory(SearchHistoryEntity(query = keyword))
                }
                runSearch(resetScroll = true)
            }
        },
        onBack = { navigator.couiGoBack() },
        onOpenAdvancedSearch = { advancedSheetVisible = true },
        criteria = criteria,
        onClearCriterion = { kind ->
            when (kind) {
                CouiSearchCriterionKind.Genre -> viewModel.genre = null
                CouiSearchCriterionKind.Tag -> viewModel.tagMap.clear()
                CouiSearchCriterionKind.Sort -> viewModel.sort = null
                CouiSearchCriterionKind.ReleaseDate -> {
                    viewModel.approxTime = null
                    viewModel.year = null
                    viewModel.month = null
                }

                CouiSearchCriterionKind.Duration -> viewModel.duration = null
                CouiSearchCriterionKind.Brand -> viewModel.brandMap.clear()
                CouiSearchCriterionKind.Broad -> viewModel.broad = false
            }
            runSearch(resetScroll = true)
        },
        onClearAllCriteria = {
            viewModel.genre = null
            viewModel.sort = null
            viewModel.duration = null
            viewModel.approxTime = null
            viewModel.year = null
            viewModel.month = null
            viewModel.tagMap.clear()
            viewModel.brandMap.clear()
            viewModel.broad = false
            runSearch(resetScroll = true)
        },
        hideWatched = hideWatched,
        onToggleHideWatched = { viewModel.setHideWatched(!hideWatched) },
        submitted = submitted,
        histories = histories,
        onHistoryClick = { history ->
            query = history
            viewModel.query = history
            focusMgr.clearFocus()
            keyboard?.hide()
            viewModel.insertSearchHistory(SearchHistoryEntity(query = history))
            runSearch(resetScroll = true)
        },
        onDeleteHistory = { history ->
            viewModel.deleteSearchHistoryByKeyword(history)
            histories = histories.filterNot { it == history }
        },
        state = searchState,
        showPlayedIndicator = Preferences.showPlayedIndicator,
        paginationMode = Preferences.searchPagination,
        gridState = gridState,
        onRetry = { executeSearch(1) },
        onLoadMore = { executeSearch((searchState.dataOrNull?.page ?: 0) + 1) },
        onGoToPage = { page ->
            executeSearch(page)
            scope.launch { gridState.scrollToItem(0) }
        },
        onVideoClick = { code -> navigator?.navigateSafely(VideoRoute(code)) },
        onVideoLongClick = { code, title ->
            copyTextToClipboard(getHanimeShareText(title, code))
            GlobalToasts.show(copiedText, level = GlobalToasts.ToastLevel.INFO)
        },
    )
}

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
        actions = { CouiTextAction(stringResource(R.string.advanced), onOpenAdvancedSearch) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            CouiSearchField(query = query, onQueryChange = onQueryChange, onSearch = onSearch)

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
                when {
                    !submitted -> CouiHistoryList(
                        histories = histories,
                        onHistoryClick = onHistoryClick,
                        onDeleteHistory = onDeleteHistory,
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
                    )
                }
            }
        }
    }
}

/** 顶栏文字动作：COUI 没有通用按钮组件，按分类胶囊几何拼装一个无底色的点击热区。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CouiTextAction(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .defaultMinSize(
                minWidth = CouiDimens.MinTouchTarget,
                minHeight = CouiDimens.MinTouchTarget,
            )
            .clip(CouiCapsuleShape)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = CouiDimens.Space12, vertical = CouiDimens.Space8),
        contentAlignment = Alignment.Center,
    ) {
        CouiText(text = text, kind = CouiTextKind.ItemTitle, color = CouiTheme.colorScheme.accent)
    }
}

/** 搜索输入行：COUI 胶囊底色的输入框 + 右侧「搜索」动作。 */
@Composable
private fun CouiSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
) {
    val scheme = CouiTheme.colorScheme
    val queryState = rememberTextFieldState(initialText = query)
    val latestQuery by rememberUpdatedState(query)
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)
    val latestOnSearch by rememberUpdatedState(onSearch)
    LaunchedEffect(query) {
        if (queryState.text.toString() != query) {
            queryState.setTextAndPlaceCursorAtEnd(query)
        }
    }
    LaunchedEffect(queryState) {
        snapshotFlow { queryState.text.toString() }
            .collect { text ->
                if (text != latestQuery) {
                    latestOnQueryChange(text)
                }
            }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .clip(CouiCapsuleShape)
                .background(scheme.container)
                .padding(horizontal = CouiDimens.Space16),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (queryState.text.isEmpty()) {
                CouiText(
                    text = stringResource(R.string.search_video_hint),
                    kind = CouiTextKind.Search,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                state = queryState,
                modifier = Modifier.fillMaxWidth(),
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = CouiTheme.typography.body.copy(fontSize = 15.sp, color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onKeyboardAction = KeyboardActionHandler { latestOnSearch() },
            )
        }
        CouiTextAction(text = stringResource(R.string.search), onClick = onSearch)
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
            modifier = Modifier.padding(start = CouiDimens.Space20, top = CouiDimens.Space12, bottom = CouiDimens.Space6),
        )
        LazyColumn(Modifier.fillMaxSize(), enableItemAnimation = false) {
            items(histories.distinct(), key = { it }) { history ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onHistoryClick(history) }
                        .padding(horizontal = CouiDimens.Space20, vertical = CouiDimens.Space12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CouiText(
                        text = history,
                        kind = CouiTextKind.ItemTitle,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    CouiTextAction(
                        text = stringResource(R.string.delete),
                        onClick = { onDeleteHistory(history) },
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
                contentPadding = PaddingValues(CouiDimens.Space12),
                horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
                verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
                enableItemAnimation = false,
            ) {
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
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(CouiDimens.Space6)
                        .clip(CouiCapsuleShape)
                        .background(scheme.surface.copy(alpha = 0.8f))
                        .padding(horizontal = CouiDimens.Space6, vertical = CouiDimens.Space2),
                ) {
                    CouiText(text = stringResource(R.string.played), kind = CouiTextKind.ItemSummary)
                }
            }
            video.duration?.let { duration ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(CouiDimens.Space6)
                        .clip(CouiCapsuleShape)
                        .background(scheme.surface.copy(alpha = 0.8f))
                        .padding(horizontal = CouiDimens.Space6, vertical = CouiDimens.Space2),
                ) {
                    CouiText(text = duration, kind = CouiTextKind.ItemSummary)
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