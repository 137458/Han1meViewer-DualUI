// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.preview

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.constant.PREVIEW_COMMENT_PREFIX
import com.yenaly.han1meviewer.logic.exception.HanimeNotFoundException
import com.yenaly.han1meviewer.logic.model.HanimePreview
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.comment.viewmodel.CommentViewModel
import com.yenaly.han1meviewer.ui.comment.viewmodel.PreviewCommentPrefetcher
import com.yenaly.han1meviewer.ui.component.content.rememberRandomLoadingHint
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiEmptyState
import com.yenaly.han1meviewer.ui.coui.component.CouiErrorState
import com.yenaly.han1meviewer.ui.coui.component.CouiLoadingState
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiTag
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.coui.component.CouiTopBarAction
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.ui.navigation.GetchuPreviewRoute
import com.yenaly.han1meviewer.ui.navigation.Navigator
import com.yenaly.han1meviewer.ui.navigation.PreviewCommentRoute
import com.yenaly.han1meviewer.ui.navigation.PreviewRoute
import com.yenaly.han1meviewer.ui.navigation.VideoRoute
import com.yenaly.han1meviewer.ui.preview.model.PreviewEvent
import com.yenaly.han1meviewer.ui.preview.model.PreviewImageViewerState
import com.yenaly.han1meviewer.ui.preview.model.PreviewMonthHeaderState
import com.yenaly.han1meviewer.ui.preview.model.PreviewRouteUiState
import com.yenaly.han1meviewer.ui.preview.model.PreviewUiState
import com.yenaly.han1meviewer.ui.preview.screen.PreviewInfoCard
import com.yenaly.han1meviewer.ui.preview.screen.PreviewImageViewerDialog
import com.yenaly.han1meviewer.ui.preview.screen.PreviewTourRow
import com.yenaly.han1meviewer.ui.preview.screen.currentDateCode
import com.yenaly.han1meviewer.ui.preview.screen.shiftMonthCode
import com.yenaly.han1meviewer.ui.preview.screen.toNormalDateLabel
import com.yenaly.han1meviewer.ui.preview.viewmodel.PreviewViewModel
import com.yenaly.han1meviewer.util.ext.findActivityOrNull
import kotlinx.coroutines.launch

/** 头图高度：与 HyperOS 预览页保持一致的视觉权重。 */
private val CouiPreviewHeaderHeight = 220.dp

/**
 * PreviewRoute 的 ColorOS 页面。
 *
 * [CommentViewModel] 在 HyperOS 侧是 Activity scope（跨页面共享评论缓存），这里沿用同一
 * storeOwner，避免换皮肤后评论数与预取器分裂；宿主 Activity 缺失时只是不显示评论数。
 */
@Composable
fun CouiPreviewScreen(key: PreviewRoute) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull<MainActivity>() }
    val previewViewModel: PreviewViewModel = hiltViewModel()
    val commentViewModel: CommentViewModel? = if (activity != null) {
        hiltViewModel<CommentViewModel>(viewModelStoreOwner = activity)
    } else {
        null
    }
    val navigator = rememberCouiNavigator()
    val previewState by previewViewModel.previewFlow.collectAsStateWithLifecycle()
    val commentCount = if (commentViewModel != null) {
        val commentState by commentViewModel.videoCommentStateFlow.collectAsStateWithLifecycle()
        commentState.dataOrNull?.items?.videoComment?.size ?: 0
    } else {
        0
    }

    val imageLoader = remember(context) { SingletonImageLoader.get(context) }
    LaunchedEffect(previewState) {
        val preview = (previewState as? PageState.Success)?.info ?: return@LaunchedEffect
        // 预览页是一屏多图：先把头图、最新影片封面和卡片封面预热，滑动时不再闪占位图。
        buildList {
            preview.headerPicUrl?.let(::add)
            addAll(preview.latestHanime.map { it.coverUrl })
            addAll(preview.previewInfo.mapNotNull { it.coverUrl })
        }.distinct().forEach { url ->
            imageLoader.enqueue(ImageRequest.Builder(context).data(url).crossfade(true).build())
        }
    }

    if (commentViewModel != null) {
        DisposableEffect(commentViewModel) {
            PreviewCommentPrefetcher.here(commentViewModel)
                .tag(PreviewCommentPrefetcher.Scope.PREVIEW_ACTIVITY)
            onDispose {
                PreviewCommentPrefetcher.bye(PreviewCommentPrefetcher.Scope.PREVIEW_ACTIVITY)
            }
        }
    }

    var routeState by rememberSaveable(stateSaver = PreviewRouteUiState.Saver) {
        mutableStateOf(PreviewRouteUiState())
    }
    var imageViewerState by remember { mutableStateOf<PreviewImageViewerState?>(null) }
    var monthAnimationDirection by remember { mutableIntStateOf(1) }
    // 站点改版后搜索不再按月区分，当前自然月仅用于评论区的日期码。
    val currentMonth = remember { currentDateCode() }
    val currentDateLabel = remember(currentMonth) { toNormalDateLabel(currentMonth) }
    val prevDateLabel = remember(currentMonth) { toNormalDateLabel(shiftMonthCode(currentMonth, -1)) }
    val nextDateLabel = remember(currentMonth) { toNormalDateLabel(shiftMonthCode(currentMonth, 1)) }

    val displayState = remember(currentMonth, previewState) {
        val cached = previewViewModel.getCachedPreview(currentMonth)
        if (previewState is PageState.Loading && cached is PageState.Success) cached else previewState
    }
    val previewInfoList = (displayState as? PageState.Success)?.info?.previewInfo.orEmpty()

    val canPrev = when (displayState) {
        is PageState.Loading -> false
        is PageState.Success -> displayState.info.hasPrevious
        else -> true
    }
    val canNext = when (displayState) {
        is PageState.Success -> displayState.info.hasNext
        else -> false
    }
    val monthHeaderState = remember(
        currentMonth,
        (displayState as? PageState.Success)?.info?.headerPicUrl,
        prevDateLabel,
        nextDateLabel,
        canPrev,
        canNext,
    ) {
        PreviewMonthHeaderState(
            dateCode = currentMonth,
            headerImageUrl = (displayState as? PageState.Success)?.info?.headerPicUrl,
            prevLabel = prevDateLabel,
            nextLabel = nextDateLabel,
            canPrev = canPrev,
            canNext = canNext,
        )
    }

    val uiState = PreviewUiState(
        routeState = routeState,
        currentDateLabel = currentDateLabel,
        prevDateLabel = prevDateLabel,
        nextDateLabel = nextDateLabel,
        monthAnimationDirection = monthAnimationDirection,
        displayState = displayState,
        commentCount = commentCount,
        canPrev = canPrev,
        canNext = canNext,
        monthHeaderState = monthHeaderState,
        imageViewerState = imageViewerState,
    )

    val handleEvent: (PreviewEvent) -> Unit = { event ->
        when (event) {
            PreviewEvent.OnBack -> navigator.couiGoBack()
            is PreviewEvent.OnPrevMonth -> {
                monthAnimationDirection = -1
                routeState = routeState.copy(currentDateCode = shiftMonthCode(event.fromDateCode, -1))
            }

            is PreviewEvent.OnNextMonth -> {
                monthAnimationDirection = 1
                routeState = routeState.copy(currentDateCode = shiftMonthCode(event.fromDateCode, 1))
            }

            is PreviewEvent.OnSelectTourItem ->
                routeState = routeState.copy(selectedIndex = event.index)

            is PreviewEvent.OnOpenImage -> imageViewerState = PreviewImageViewerState(
                imageUrls = event.imageUrls,
                initialPage = event.index,
            )

            PreviewEvent.OnDismissImageViewer -> imageViewerState = null
            is PreviewEvent.OnOpenVideo -> {
                val videoCode = event.videoCode
                if (videoCode != null) navigator.openVideo(videoCode)
            }

            PreviewEvent.OnOpenGetchuPreview -> navigator?.navigateSafely(GetchuPreviewRoute)
            is PreviewEvent.OnOpenComment -> navigator?.navigateSafely(
                PreviewCommentRoute(event.label, event.dateCode),
            )

            PreviewEvent.OnRetryLoad -> {
                previewViewModel.getHanimePreview(currentMonth)
                commentViewModel?.let {
                    PreviewCommentPrefetcher.here(it).fetch(
                        PREVIEW_COMMENT_PREFIX,
                        currentMonth,
                        force = true,
                    )
                }
            }
        }
    }

    LaunchedEffect(currentMonth) {
        previewViewModel.getHanimePreview(currentMonth)
        commentViewModel?.let {
            PreviewCommentPrefetcher.here(it).fetch(PREVIEW_COMMENT_PREFIX, currentMonth)
        }
    }

    // 数据刷新后条目可能变少，记住的选中下标要回落到有效范围。
    LaunchedEffect(previewInfoList.size) {
        if (previewInfoList.isNotEmpty() && routeState.selectedIndex !in previewInfoList.indices) {
            routeState = routeState.copy(selectedIndex = 0)
        }
    }

    val loadingHint = rememberRandomLoadingHint()

    CouiPreviewContent(
        uiState = uiState,
        previewInfoList = previewInfoList,
        onEvent = handleEvent,
        onPageChanged = { index ->
            routeState = routeState.copy(selectedIndex = index)
            // 搜索结果只有封面与标题，卡片真正展示时再异步补全详情。
            previewInfoList.getOrNull(index)?.videoCode?.let { videoCode ->
                previewViewModel.enrichPreview(currentMonth, videoCode)
            }
        },
        loadingHint = loadingHint,
    )
}

/** 打开视频详情：导航器缺失时静默不动作。 */
private fun Navigator?.openVideo(videoCode: String) {
    this?.navigateSafely(VideoRoute(videoCode))
}

/**
 * 新番预告内容（无状态）。
 *
 * 只保留预览页的必要组合：头图、最新影片游览行、卡片横向分页与图片查看器；
 * 卡片与游览行沿用 HyperOS 的无状态叶组件（[PreviewInfoCard] / [PreviewTourRow]），
 * 外壳与三态换成 COUI。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CouiPreviewContent(
    uiState: PreviewUiState,
    previewInfoList: List<HanimePreview.PreviewInfo>,
    onEvent: (PreviewEvent) -> Unit,
    onPageChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    loadingHint: String? = null,
) {
    val pagerState = rememberPagerState(
        initialPage = uiState.routeState.selectedIndex.coerceAtLeast(0),
        pageCount = { previewInfoList.size.coerceAtLeast(1) },
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState.routeState.selectedIndex, previewInfoList.size) {
        if (previewInfoList.isEmpty()) return@LaunchedEffect
        val target = uiState.routeState.selectedIndex.coerceIn(previewInfoList.indices)
        if (pagerState.currentPage != target && !pagerState.isScrollInProgress) {
            pagerState.scrollToPage(target)
        }
    }

    LaunchedEffect(pagerState.currentPage, previewInfoList.size) {
        if (previewInfoList.isEmpty()) return@LaunchedEffect
        val page = pagerState.currentPage.coerceIn(previewInfoList.indices)
        if (page != uiState.routeState.selectedIndex) onPageChanged(page)
    }

    CouiScaffold(
        modifier = modifier,
        title = stringResource(R.string.latest_hanime_list_monthly, uiState.currentDateLabel),
        onBack = { onEvent(PreviewEvent.OnBack) },
        actions = {
            CouiTopBarAction(
                icon = Icons.Filled.CalendarMonth,
                contentDescription = stringResource(R.string.getchu_preview),
                onClick = { onEvent(PreviewEvent.OnOpenGetchuPreview) },
            )
            CouiTopBarAction(
                iconRes = R.drawable.ic_baseline_comment_24,
                contentDescription = stringResource(R.string.comment),
                badgeCount = uiState.commentCount,
                onClick = {
                    onEvent(
                        PreviewEvent.OnOpenComment(
                            uiState.currentDateLabel,
                            uiState.monthHeaderState.dateCode,
                        ),
                    )
                },
            )
        },
    ) { paddingValues ->
        // 正文不再整体让出顶栏：首项从顶栏下缘开始，滚动时从顶栏（及其渐隐模糊区）下方穿过。
        // 底部叠上导航栏留白与浮层底栏占位，最后一项才浮得到底栏之上。
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding(),
                bottom = paddingValues.calculateBottomPadding() +
                    LocalNavigationSuiteBottomInset.current +
                    CouiDimens.Space24,
            ),
            verticalArrangement = Arrangement.spacedBy(CouiDimens.Space16),
            enableItemAnimation = false,
        ) {
            // 头图缺失时整段不渲染，否则 AsyncImage(model = null) 只留下一条空白带
            if (uiState.monthHeaderState.headerImageUrl != null) {
                item {
                    CouiPreviewHeader(headerImageUrl = uiState.monthHeaderState.headerImageUrl)
                }
            }
            when (val displayState = uiState.displayState) {
                PageState.Loading -> item {
                    CouiLoadingState(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                        message = loadingHint,
                    )
                }

                PageState.Empty, PageState.NoMoreData -> item {
                    CouiEmptyState(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                        hint = stringResource(R.string.empty_content),
                        subHint = stringResource(R.string.new_anime_trailers),
                    )
                }

                is PageState.Error -> item {
                    val previewMissing = displayState.throwable is HanimeNotFoundException
                    if (previewMissing) {
                        // 没有预告时 HyperOS 会引导去看 Getchu：这里保留同一出口。
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = CouiDimens.Space24),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
                        ) {
                            Text(
                                text = stringResource(R.string.preview_page_updating_getchu_hint),
                                kind = CouiTextKind.ItemTitle,
                                textAlign = TextAlign.Center,
                            )
                            CouiTag(
                                text = stringResource(R.string.view_getchu_preview),
                                selected = true,
                                onClick = { onEvent(PreviewEvent.OnOpenGetchuPreview) },
                            )
                        }
                    } else {
                        CouiErrorState(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp),
                            throwable = displayState.throwable,
                            onRetry = { onEvent(PreviewEvent.OnRetryLoad) },
                        )
                    }
                }

                is PageState.Success -> {
                    item {
                        PreviewTourRow(
                            latestHanime = displayState.info.latestHanime,
                            selectedIndex = uiState.routeState.selectedIndex,
                            onSelect = { index ->
                                scope.launch { pagerState.animateScrollToPage(index) }
                            },
                        )
                    }
                    item {
                        if (previewInfoList.isEmpty()) {
                            CouiEmptyState(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp),
                                hint = stringResource(R.string.empty_content),
                                subHint = stringResource(R.string.new_anime_trailers),
                            )
                        } else {
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 620.dp),
                                verticalAlignment = Alignment.Top,
                            ) { page ->
                                PreviewInfoCard(
                                    previewInfo = previewInfoList[page],
                                    onOpenVideo = { code ->
                                        onEvent(PreviewEvent.OnOpenVideo(code))
                                    },
                                    onOpenImage = { index, imageUrls ->
                                        onEvent(PreviewEvent.OnOpenImage(index, imageUrls))
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    uiState.imageViewerState?.let { viewerState ->
        PreviewImageViewerDialog(
            imageUrls = viewerState.imageUrls,
            initialPage = viewerState.initialPage,
            onDismiss = { onEvent(PreviewEvent.OnDismissImageViewer) },
        )
    }
}

/** 月份头图：底部渐变过渡到页面底色，保证标题区可读。 */
@Composable
private fun CouiPreviewHeader(headerImageUrl: String?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(CouiPreviewHeaderHeight),
    ) {
        AsyncImage(
            model = headerImageUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            placeholder = painterResource(R.drawable.h_chan_loading),
            error = painterResource(R.drawable.h_chan_load_failed),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, CouiTheme.colorScheme.background.copy(alpha = 0.92f)),
                    ),
                ),
        )
    }
}
