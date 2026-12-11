package com.yenaly.han1meviewer.ui.home.screen

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.component.appbar.isLiveBlurShaderSupported
import com.yenaly.han1meviewer.ui.component.appbar.rememberPinnedAppBarScrollBehavior
import com.yenaly.han1meviewer.ui.component.list.HanimePullToRefreshBox
import com.yenaly.han1meviewer.ui.component.list.PageContent
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.content.rememberRandomLoadingHint
import com.yenaly.han1meviewer.ui.component.list.isFirstPageEmpty
import com.yenaly.han1meviewer.ui.component.list.isFirstPageError
import com.yenaly.han1meviewer.ui.component.list.isFirstPageLoading
import com.yenaly.han1meviewer.ui.home.isHomePageEmpty
import com.yenaly.han1meviewer.ui.home.model.HomeUiEvent
import com.yenaly.han1meviewer.ui.home.component.HomePageTopBar
import com.yenaly.han1meviewer.ui.home.viewmodel.HomePageViewModel
import com.yenaly.han1meviewer.ui.theme.HanimeMotion
import com.yenaly.han1meviewer.util.ext.findActivityOrNull
import com.yenaly.han1meviewer.util.net.toNetworkErrorMessageRes
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 首页容器屏幕，负责连接 ViewModel 状态与导航回调。
 *
 * @param viewModel 提供首页数据与公告数据的 ViewModel。

 * @param modifier 作用于屏幕根布局的修饰符。
 */
@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun HomePageScreen(
    viewModel: HomePageViewModel,
    onEvent: (HomeUiEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    UiEffectHost(effects = viewModel.effects)
    val context = LocalContext.current
    val pageState by viewModel.homePageFlow.collectAsStateWithLifecycle()
    val loadingHint = rememberRandomLoadingHint()
    LaunchedEffect(Unit) {
        if (pageState !is PageState.Success) {
            viewModel.getHomePage(isRefresh = false)
        }
    }

    val homeLifecycleOwner = LocalLifecycleOwner.current
    BackHandler(enabled = Preferences.showExitConfirm) {
        if (homeLifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            onEvent(HomeUiEvent.ShowExitDialog)
        } else {
            // 页面转场进行中（NavDisplay 会把未 settle 场景的 lifecycle 压至 STARTED），
            // 此时本页的 BackHandler 仍处于分发链顶端，直接弹退出确认会突兀闪现。
            // 改为交给 Navigator：若正处于推入转场则弹出刚进入的页面；
            // 若正处于弹出转场（已回到栈底，goBack 返回 false）则吞掉本次返回，等转场结束。
            context.findActivityOrNull<MainActivity>()?.navigator?.goBack()
        }
    }

    val isCurrentlyRefreshing = (pageState as? PageState.Success)?.isRefreshing == true
    val homeData = pageState.dataOrNull
    // 站点返回空页面时解析结果仍是 Success，只按数据判空：运营位与各分类行都没有内容。
    val isEmptyContent = homeData?.let { isHomePageEmpty(it.page) } == true

    val surfaceColor = MiuixTheme.colorScheme.surface
    val scrollBehavior = rememberPinnedAppBarScrollBehavior()
    val topBarBackdrop = if (isLiveBlurShaderSupported()) {
        rememberLayerBackdrop(backgroundColor = surfaceColor)
    } else {
        null
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = surfaceColor,
        topBar = {
            HomePageTopBar(
                onSearchClick = { query -> onEvent(HomeUiEvent.OpenSearchPage(query)) },
                onNavigateToPreview = { onEvent(HomeUiEvent.NavigateToPreview) },
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .then(if (topBarBackdrop != null) Modifier.layerBackdrop(topBarBackdrop) else Modifier)
                .background(surfaceColor),
        ) {
            HanimePullToRefreshBox(
                modifier = Modifier.fillMaxSize(),
                isRefreshing = isCurrentlyRefreshing,
                indicatorTopPadding = innerPadding.calculateTopPadding(),
                scrollBehavior = scrollBehavior,
                onRefresh = { viewModel.getHomePage(isRefresh = true) },
            ) {
                val isContentVisible = homeData != null &&
                    !pageState.isFirstPageLoading &&
                    !pageState.isFirstPageError &&
                    !pageState.isFirstPageEmpty &&
                    !isEmptyContent
                PageContent(
                    isLoading = pageState.isFirstPageLoading,
                    isError = pageState.isFirstPageError,
                    isEmpty = pageState.isFirstPageError || pageState.isFirstPageEmpty || isEmptyContent,
                    modifier = if (isContentVisible) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    },
                    errorMessage = (pageState as? PageState.Error)?.throwable?.toNetworkErrorMessageRes()?.let {
                        stringResource(it)
                    } ?: "",
                    onRetry = { viewModel.getHomePage(isRefresh = false) },
                    loadingMessage = loadingHint,
                    empty = { HomePageEmptyContent(onRetry = { viewModel.getHomePage(isRefresh = false) }) },
                ) {
                    if (homeData != null) {
                        AnimatedContent(
                            targetState = homeData,
                            transitionSpec = {
                                fadeIn(tween(HanimeMotion.PageFadeInMillis)) togetherWith
                                    fadeOut(tween(HanimeMotion.PageFadeOutMillis))
                            },
                            label = "HomeContentAnimation"
                        ) { data ->
                            HomePageContent(
                                data = data,
                                onEvent = onEvent,
                                onCloseAnnouncement = viewModel::dismissAnnouncements,
                                contentPadding = innerPadding,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 首页空态：站点解析不出任何运营位与分类内容时展示，并提供重试入口。
 *
 * @param onRetry 重新拉取首页数据。
 */
@Composable
private fun HomePageEmptyContent(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.weight(1f)) {
            EmptyContent(hint = stringResource(R.string.empty_content))
        }
        TextButton(
            text = stringResource(R.string.retry),
            onClick = onRetry,
            modifier = Modifier.padding(bottom = 24.dp),
        )
    }
}
