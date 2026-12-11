package com.yenaly.han1meviewer.ui.getchu.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.component.list.PageContent
import com.yenaly.han1meviewer.util.net.toNetworkErrorMessageRes
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.appbar.rememberPinnedAppBarScrollBehavior
import com.yenaly.han1meviewer.ui.component.content.ErrorContent
import com.yenaly.han1meviewer.ui.component.content.rememberRandomLoadingHint
import com.yenaly.han1meviewer.ui.preview.screen.PreviewImageViewerDialog
import com.yenaly.han1meviewer.ui.preview.model.PreviewImageViewerState
import com.yenaly.han1meviewer.ui.getchu.viewmodel.GetchuPreviewViewModel

@Composable
fun GetchuPreviewDetailScreen(
    id: String,
    onBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToVideoUrl: (String) -> Unit,
    viewModel: GetchuPreviewViewModel,
) {
    val detailState = remember(id) { viewModel.detailState(id) }
    val state = detailState.collectAsStateWithLifecycle().value
    var imageViewerState by remember { mutableStateOf<PreviewImageViewerState?>(null) }
    val loadingHint = rememberRandomLoadingHint()
    val imageLoader = rememberGetchuImageLoader()
    LaunchedEffect(id) { viewModel.getDetail(id) }

    val scrollBehavior = rememberPinnedAppBarScrollBehavior()
    HanimeScaffold(
        title = stringResource(R.string.getchu_preview_detail),
        onBack = onBack,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        scrollBehavior = scrollBehavior,
    ) { innerPadding ->
        val isSuccess = state is PageState.Success
        PageContent(
            state = state,
            // 错误文案统一走本地化网络文案（与 PageContent 默认错误分支同一口径）
            error = {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ErrorContent(
                        message = stringResource(it.toNetworkErrorMessageRes()),
                        onRetry = { viewModel.getDetail(id) },
                    )
                }
            },
            modifier = if (isSuccess) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            },
            loadingMessage = loadingHint,
        ) { detail ->
            GetchuPreviewDetailContent(
                detail = detail,
                onOpenImage = { index, images ->
                    imageViewerState = PreviewImageViewerState(images, index)
                },
                onNavigateToDetail = onNavigateToDetail,
                onNavigateToVideoUrl = onNavigateToVideoUrl,
                imageLoader = imageLoader,
                contentPadding = innerPadding,
            )
        }
    }

    imageViewerState?.let { viewerState ->
        PreviewImageViewerDialog(
            imageUrls = viewerState.imageUrls,
            initialPage = viewerState.initialPage,
            onDismiss = { imageViewerState = null },
            imageLoader = imageLoader,
        )
    }
}
