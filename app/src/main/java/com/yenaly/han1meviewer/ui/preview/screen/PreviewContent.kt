package com.yenaly.han1meviewer.ui.preview.screen

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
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
import com.yenaly.han1meviewer.ui.theme.SpacingMedium
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BadgedBox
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
        titleContent = {
            Text(stringResource(R.string.latest_hanime_list_monthly, uiState.currentDateLabel))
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
                        imageVector = Icons.AutoMirrored.Filled.Comment,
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
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding(),
                bottom = innerPadding.calculateBottomPadding() + SpacingMedium,
            ),
            verticalArrangement = Arrangement.spacedBy(SpacingMedium),
        ) {
            // headerPicUrl 为空时整段不渲染，否则 AsyncImage(model = null) 只留下一条空白带
            if (uiState.monthHeaderState.headerImageUrl != null) {
                item {
                    PreviewHeaderSection(headerImageUrl = uiState.monthHeaderState.headerImageUrl)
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

// 網站改版後搜索結果不再按月份區分：月份切換按鈕與事件鏈路已移除（無觸發點）。
@Composable
private fun PreviewHeaderSection(headerImageUrl: String?) {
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
    }
}
