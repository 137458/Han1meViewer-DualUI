package com.yenaly.han1meviewer.ui.preview.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.exception.HanimeNotFoundException
import com.yenaly.han1meviewer.logic.model.HanimePreview
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.util.net.toNetworkErrorMessageRes
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.appbar.rememberPinnedAppBarScrollBehavior
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.content.ErrorContent
import com.yenaly.han1meviewer.ui.component.content.LoadingContent
import com.yenaly.han1meviewer.ui.component.content.rememberRandomLoadingHint
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.preview.model.PreviewEvent
import com.yenaly.han1meviewer.ui.preview.model.PreviewUiState
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BadgedBox
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PreviewContent(
    uiState: PreviewUiState,
    onEvent: (PreviewEvent) -> Unit,
    previewPagerState: PagerState,
    previewInfoList: List<HanimePreview.PreviewInfo>,
    modifier: Modifier = Modifier,
) {
    val loadingHint = rememberRandomLoadingHint()
    val scrollBehavior = rememberPinnedAppBarScrollBehavior()
    HanimeScaffold(
        onBack = { onEvent(PreviewEvent.OnBack) },
        scrollBehavior = scrollBehavior,
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        // 月份标题带切换动画，走 titleContent 插槽
        titleContent = {
            AnimatedContent(
                targetState = uiState.currentDateLabel,
                transitionSpec = {
                    val forward = uiState.monthAnimationDirection >= 0
                    (slideInVertically(
                        animationSpec = tween(320, easing = LinearOutSlowInEasing),
                        initialOffsetY = { height -> if (forward) height / 2 else -height / 2 }
                    ) + fadeIn(
                        animationSpec = tween(
                            260,
                            delayMillis = 40,
                            easing = LinearOutSlowInEasing
                        )
                    )) togetherWith
                            (slideOutVertically(
                                animationSpec = tween(220, easing = FastOutLinearInEasing),
                                targetOffsetY = { height -> if (forward) -height / 2 else height / 2 }
                            ) + fadeOut(
                                animationSpec = tween(170, easing = FastOutLinearInEasing)
                            ))
                },
                label = "preview_month_title",
            ) { animatedDateLabel ->
                Text(stringResource(R.string.latest_hanime_list_monthly, animatedDateLabel))
            }
        },
        actions = {
            HanimeIconButton(
                onClick = { onEvent(PreviewEvent.OnOpenGetchuPreview) },
                backgroundColor = MiuixTheme.colorScheme.secondaryVariant,
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = stringResource(R.string.getchu_preview),
                    tint = MiuixTheme.colorScheme.onSecondaryVariant,
                )
            }
            HanimeIconButton(
                onClick = {
                    onEvent(
                        PreviewEvent.OnOpenComment(
                            uiState.currentDateLabel,
                            uiState.monthHeaderState.dateCode
                        )
                    )
                },
                backgroundColor = MiuixTheme.colorScheme.secondaryVariant,
            ) {
                BadgedBox(
                    badge = {
                        if (uiState.commentCount > 0) {
                            Badge { Text(uiState.commentCount.toString()) }
                        }
                    }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_comment_24),
                        contentDescription = stringResource(R.string.comment),
                        tint = MiuixTheme.colorScheme.onSecondaryVariant,
                    )
                }
            }
        },
    ) { innerPadding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // headerPicUrl 为空时整段不渲染，否则 AsyncImage(model = null) 只留下一条空白带
            if (uiState.monthHeaderState.headerImageUrl != null) {
                item {
                    AnimatedContent(
                        targetState = uiState.monthHeaderState,
                        contentKey = { it.dateCode },
                        transitionSpec = {
                            val forward = uiState.monthAnimationDirection >= 0
                            (slideInHorizontally(
                                animationSpec = tween(420, easing = LinearOutSlowInEasing),
                                initialOffsetX = { width -> if (forward) width else -width }
                            ) + fadeIn(
                                animationSpec = tween(
                                    320,
                                    delayMillis = 70,
                                    easing = LinearOutSlowInEasing
                                )
                            )) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(260, easing = FastOutLinearInEasing),
                                        targetOffsetX = { width -> if (forward) -width else width }
                                    ) + fadeOut(
                                        animationSpec = tween(
                                            190,
                                            easing = FastOutLinearInEasing
                                        )
                                    ))
                        },
                        label = "preview_month_header",
                    ) { animatedHeaderState ->
                        PreviewHeaderSection(
                            headerImageUrl = animatedHeaderState.headerImageUrl,
                            prevLabel = animatedHeaderState.prevLabel,
                            nextLabel = animatedHeaderState.nextLabel,
                            canPrev = animatedHeaderState.canPrev,
                            canNext = animatedHeaderState.canNext,
                            onPrev = { onEvent(PreviewEvent.OnPrevMonth(animatedHeaderState.dateCode)) },
                            onNext = { onEvent(PreviewEvent.OnNextMonth(animatedHeaderState.dateCode)) },
                        )
                    }
                }
            }

            when (uiState.displayState) {
                PageState.NoMoreData, PageState.Empty -> item {
                    EmptyContent(hint = stringResource(R.string.empty_content))
                }
                is PageState.Loading -> item {
                    LoadingContent(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        message = loadingHint
                    )
                }

                is PageState.Error -> item {
                    val isPreviewEmpty = uiState.displayState.throwable is HanimeNotFoundException
                    ErrorContent(
                        title = stringResource(R.string.hanime_list),
                        message = if (isPreviewEmpty) {
                            stringResource(R.string.preview_page_updating_getchu_hint)
                        } else {
                            stringResource(uiState.displayState.throwable.toNetworkErrorMessageRes())
                        },
                        onRetry = {
                            onEvent(if (isPreviewEmpty) PreviewEvent.OnOpenGetchuPreview else PreviewEvent.OnRetryLoad)
                        },
                        retryText = stringResource(if (isPreviewEmpty) R.string.view_getchu_preview else R.string.retry),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                is PageState.Success -> {
                    item {
                        PreviewTourRow(
                            latestHanime = uiState.displayState.info.latestHanime,
                            selectedIndex = uiState.routeState.selectedIndex,
                            onSelect = { onEvent(PreviewEvent.OnSelectTourItem(it)) },
                        )
                    }

                    item {
                        if (previewInfoList.isEmpty()) {
                            EmptyContent(
                                hint = stringResource(R.string.empty_content),
                                subHint = stringResource(R.string.new_anime_trailers)
                            )
                        } else {
                            HorizontalPager(
                                state = previewPagerState,
                                beyondViewportPageCount = 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 620.dp)
                                    .animateContentSize(),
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
}

// 網站改版後搜索結果不再按月份區分，暫時隱藏月份切換按鈕。
private const val SHOW_MONTH_SWITCH = false

@Composable
private fun PreviewHeaderSection(
    headerImageUrl: String?,
    prevLabel: String,
    nextLabel: String,
    canPrev: Boolean,
    canNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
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
                        listOf(
                            Color.Transparent,
                            MiuixTheme.colorScheme.surface.copy(alpha = 0.88f)
                        )
                    )
                )
        )
        if (SHOW_MONTH_SWITCH) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onPrev,
                    enabled = canPrev,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(prevLabel)
                }
                Button(
                    onClick = onNext,
                    enabled = canNext,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(nextLabel)
                }
            }
        }
    }
}
