// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.download

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.coui.component.CouiChipRow
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiTextField
import com.yenaly.han1meviewer.ui.download.model.DownloadEvent
import com.yenaly.han1meviewer.ui.download.model.DownloadSort
import com.yenaly.han1meviewer.ui.download.model.DownloadUiState
import com.yenaly.han1meviewer.ui.download.screen.DownloadedScreen
import com.yenaly.han1meviewer.ui.download.screen.DownloadingScreen
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset

/**
 * 下载页无状态内容：分类栏、排序栏、搜索框与三态宿主。
 *
 * @param uiState 页面 UI 状态
 * @param pageState 三态（加载 / 空 / 成功）
 * @param listState 已下载列表滚动状态
 * @param query 搜索词
 * @param sort 排序方式
 * @param searchVisible 搜索框是否展开
 * @param onQueryChange 搜索词变化
 * @param onSortChange 排序变化
 * @param onEvent 用户交互事件回调
 * @param onRetry 错误态重试
 * @param contentPadding 页面壳的 [PaddingValues]：顶部落在固定分类栏上，底部从内容区让出
 */
@Composable
fun CouiDownloadContent(
    uiState: DownloadUiState,
    pageState: PageState<Unit>,
    listState: LazyListState,
    query: String,
    sort: DownloadSort,
    searchVisible: Boolean,
    onQueryChange: (String) -> Unit,
    onSortChange: (DownloadSort) -> Unit,
    onEvent: (DownloadEvent) -> Unit,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val tabs = listOf(stringResource(R.string.downloading), stringResource(R.string.downloaded))
    val sortLabels = DownloadSort.entries.map { stringResource(it.labelRes) }

    Column(modifier = modifier.fillMaxSize()) {
        CouiChipRow(
            items = tabs,
            selectedIndex = uiState.currentPage,
            onSelect = { page -> onEvent(DownloadEvent.OnPageChange(page)) },
            // 分类栏是固定头，由它让出顶栏高度（含状态栏）。
            modifier = Modifier.padding(
                start = CouiDimens.Space16,
                end = CouiDimens.Space16,
                top = contentPadding.calculateTopPadding() + CouiDimens.Space8,
                bottom = CouiDimens.Space8,
            ),
        )
        if (uiState.currentPage == 1) {
            if (searchVisible) {
                val queryState = rememberTextFieldState(initialText = query)
                val latestQuery by rememberUpdatedState(query)
                val latestOnQueryChange by rememberUpdatedState(onQueryChange)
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
                CouiTextField(
                    state = queryState,
                    placeholder = stringResource(R.string.search_downloaded_hint),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space4),
                )
            }
            CouiChipRow(
                items = sortLabels,
                selectedIndex = DownloadSort.entries.indexOf(sort),
                onSelect = { index -> onSortChange(DownloadSort.entries[index]) },
                modifier = Modifier.padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space4),
            )
        }
        val listBottomPadding = contentPadding.calculateBottomPadding() +
            LocalNavigationSuiteBottomInset.current +
            CouiDimens.PageBottomPadding
        CouiPageStateHost(
            state = pageState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            emptyHint = stringResource(R.string.empty_content),
            loadingMessage = stringResource(R.string.loading),
            onRetry = onRetry,
        ) { _ ->
            when (uiState.currentPage) {
                0 -> DownloadingScreen(
                    uiState = uiState,
                    onEvent = onEvent,
                    horizontalPadding = CouiDimens.PageHorizontalMargin,
                    bottomPadding = listBottomPadding,
                )
                else -> DownloadedScreen(
                    uiState = uiState,
                    listState = listState,
                    onEvent = onEvent,
                    horizontalPadding = CouiDimens.PageHorizontalMargin,
                    bottomPadding = listBottomPadding,
                )
            }
        }
    }
}
