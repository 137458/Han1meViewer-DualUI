// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.search

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.SearchHistoryEntity
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.navigation.SearchRoute
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import com.yenaly.han1meviewer.ui.search.screen.AdvancedSearchSheet
import com.yenaly.han1meviewer.ui.search.viewmodel.SearchViewModel
import com.yenaly.han1meviewer.util.clip.copyTextToClipboard
import com.yenaly.han1meviewer.util.getHanimeShareText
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
