package com.yenaly.han1meviewer.ui.subscription.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.logic.state.isPullRefreshing
import com.yenaly.han1meviewer.ui.component.list.HanimePullToRefreshBox
import com.yenaly.han1meviewer.ui.component.list.PageContent
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.appbar.rememberPinnedAppBarScrollBehavior
import com.yenaly.han1meviewer.ui.navigation.LocalTabReselectTick
import com.yenaly.han1meviewer.ui.subscription.viewmodel.MySubscriptionsViewModel
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 订阅页面 Screen 层。
 *
 * 只负责从 [MySubscriptionsViewModel] 取分页状态、转发事件；渲染委托给 [SubscriptionContent]。
 *
 * @param navigateBack 返回回调
 * @param viewModel 订阅 ViewModel
 * @param onClickArtist 点击作者 → 跳转搜索
 * @param onLongClickArtist 长按作者 → 复制分享文本
 * @param onClickVideosItem 点击视频 → 跳转详情
 * @param onLongClickVideosItem 长按视频 → 复制分享文本
 */
@Composable
fun SubscriptionScreen(
    navigateBack: () -> Unit,
    viewModel: MySubscriptionsViewModel,
    onClickArtist: (String) -> Unit,
    onLongClickArtist: (String) -> Unit,
    onClickVideosItem: (String) -> Unit,
    onLongClickVideosItem: (String, String) -> Unit,
) {
    val state by viewModel.subscriptionsState.collectAsStateWithLifecycle()
    val scrollBehavior = rememberPinnedAppBarScrollBehavior()
    val gridState = rememberLazyGridState()
    val reselectTick = LocalTabReselectTick.current
    var lastReselectTick by rememberSaveable { mutableStateOf(reselectTick) }
    LaunchedEffect(reselectTick) {
        if (reselectTick != lastReselectTick) {
            lastReselectTick = reselectTick
            gridState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(Unit) {
        if (state is PageState.Loading && state.dataOrNull == null) viewModel.refresh()
    }

    val handleEvent: (SubscriptionEvent) -> Unit = { event ->
        when (event) {
            SubscriptionEvent.OnBack -> navigateBack()
            is SubscriptionEvent.OnClickArtist -> onClickArtist(event.artistName)
            is SubscriptionEvent.OnLongClickArtist -> onLongClickArtist(event.artistName)
            is SubscriptionEvent.OnClickVideo -> onClickVideosItem(event.videoCode)
            is SubscriptionEvent.OnLongClickVideo -> onLongClickVideosItem(event.videoCode, event.title)
            SubscriptionEvent.OnRefresh -> viewModel.refresh()
            SubscriptionEvent.OnLoadMore -> viewModel.loadMore()
            is SubscriptionEvent.OnGoToPage -> viewModel.goToPage(event.page)
        }
    }

    HanimeScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        title = stringResource(R.string.my_subscribe),
        onBack = null,
        scrollBehavior = scrollBehavior,
    ) { innerPadding ->
        HanimePullToRefreshBox(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .background(MiuixTheme.colorScheme.surface),
            isRefreshing = state.isPullRefreshing,
            indicatorTopPadding = innerPadding.calculateTopPadding(),
            scrollBehavior = scrollBehavior,
            onRefresh = { handleEvent(SubscriptionEvent.OnRefresh) },
        ) {
            // getMySubscriptions 恒返回 Success，无订阅时列表是空的，只能由 isEmpty 判定空态
            PageContent(
                state = state,
                isEmpty = { it.items.subscriptions.isEmpty() && it.items.subscriptionsVideos.isEmpty() },
                emptyHint = stringResource(R.string.empty_content),
                onRetry = { handleEvent(SubscriptionEvent.OnRefresh) },
            ) {
                SubscriptionContent(
                    state = state,
                    onEvent = handleEvent,
                    gridState = gridState,
                    searchPagination = Preferences.searchPagination,
                    contentPadding = innerPadding,
                )
            }
        }
    }
}
