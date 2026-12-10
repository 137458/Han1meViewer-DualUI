package com.yenaly.han1meviewer.ui.video.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.prefs.Preferences.isAlreadyLogin
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.constant.VIDEO_COMMENT_PREFIX
import com.yenaly.han1meviewer.util.getHanimeShareText
import com.yenaly.han1meviewer.logic.entity.CheckInRecordEntity
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.HanimeVideo
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.content.ErrorContent
import com.yenaly.han1meviewer.ui.component.content.LoadingContent
import com.yenaly.han1meviewer.ui.comment.screen.ChildCommentScreen
import com.yenaly.han1meviewer.ui.comment.screen.CommentMessage
import com.yenaly.han1meviewer.ui.comment.screen.CommentScreen
import com.yenaly.han1meviewer.ui.theme.HanimeTheme
import com.yenaly.han1meviewer.ui.comment.viewmodel.CommentViewModel
import com.yenaly.han1meviewer.ui.video.viewmodel.VideoViewModel
import com.yenaly.han1meviewer.util.ext.application
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.window.WindowBottomSheet

@Composable
fun RenderVideoIntroductionContent(
    videoCode: String,
    viewModel: VideoViewModel,
    onRetry: () -> Unit,
    fromDownload: Boolean,
    hideRelatedInIntro: Boolean,
    pendingDownloadPrompt: DownloadPromptState?,
    onPendingDownloadPromptChange: (DownloadPromptState?) -> Unit,
    onOpenVideo: (HanimeInfo) -> Unit,
    onOpenArtist: (HanimeVideo.Artist) -> Unit,
    onNavigateToSearch: (String) -> Unit,
    onToggleSubscribe: (HanimeVideo.Artist) -> Unit,
    onToggleFavorite: (HanimeVideo) -> Unit,
    onRateVideo: (HanimeVideo, Boolean) -> Unit,
    onManageMyList: (HanimeVideo.MyList?, List<Boolean>) -> Unit,
    onQuickCheckIn: (CheckInRecordEntity) -> Unit,
    onPrepareDownload: (String, HanimeVideo?) -> Unit,
    onConfirmDownloadPrompt: (HanimeVideo?, String?) -> Unit,
    onRequestOpenOfficialDownloadPage: () -> Unit,
    onRequestOpenDownloadPermissionSettings: () -> Unit,
    onOpenWebPage: () -> Unit,
    onOpenOriginalComic: (String) -> Unit,
    onOpenShare: (String, String) -> Unit,
    onCopyText: (String) -> Unit,
    onIntroductionLinkClick: (String) -> Unit,
    stringLongPressShare: String,
) {
    val videoState = viewModel.hanimeVideoStateFlow.collectAsStateWithLifecycle().value
    val video = viewModel.hanimeVideoFlow.collectAsStateWithLifecycle().value
    val videoShareText = video?.title?.let { title ->
        getHanimeShareText(title, videoCode)
    }.orEmpty()
    val introScrollState = viewModel.getIntroScrollState(videoCode)

    HanimeTheme {
        VideoIntroductionScreen(
            video = video,
            state = videoState,
            fromDownload = fromDownload,
            hideRelatedInIntro = hideRelatedInIntro,
            shareText = videoShareText,
            playlistInitialIndex = viewModel.getPlaylistFirstVisibleIndex(videoCode),
            introFirstVisibleItemIndex = introScrollState.firstVisibleItemIndex,
            introFirstVisibleItemScrollOffset = introScrollState.firstVisibleItemScrollOffset,
            downloadPrompt = pendingDownloadPrompt,
            // 重试必须带上 localUri：下载播放页丢了它就会退回远端地址 /
            // 空 resLink，本地文件再也播不起来
            onRetry = onRetry,
            onOpenVideo = onOpenVideo,
            onOpenArtist = onOpenArtist,
            onNavigateToSearch = { tag ->
                onNavigateToSearch(viewModel.resolveTagSearchKey(tag))
            },
            onToggleSubscribe = onToggleSubscribe,
            onToggleFavorite = { video?.let(onToggleFavorite) },
            onRateVideo = { isPositive ->
                video?.let { onRateVideo(it, isPositive) }
            },
            onManageMyList = { _, selectedStates ->
                onManageMyList(video?.myList, selectedStates)
            },
            onQuickCheckIn = onQuickCheckIn,
            onPrepareDownload = { quality ->
                onPrepareDownload(quality, video)
            },
            onDismissDownloadPrompt = {
                onPendingDownloadPromptChange(null)
            },
            onConfirmDownloadPrompt = { autoGroupName ->
                onConfirmDownloadPrompt(video, autoGroupName)
            },
            onRequestOpenOfficialDownloadPage = onRequestOpenOfficialDownloadPage,
            onRequestOpenDownloadPermissionSettings = onRequestOpenDownloadPermissionSettings,
            onShare = {
                onOpenShare(videoShareText, stringLongPressShare)
            },
            onCopyShareText = {
                if (videoShareText.isNotBlank()) {
                    onCopyText(videoShareText)
                }
            },
            onOpenWebPage = onOpenWebPage,
            onOpenOriginalComic = video?.originalComic
                ?.takeIf { it.isNotBlank() }
                ?.let { comicLink -> { onOpenOriginalComic(comicLink) } },
            onCopyText = onCopyText,
            onShowAllPlaylist = if (!fromDownload && video?.playlist != null) {
                {}
            } else {
                null
            },
            onPlaylistScrollChange = { index ->
                viewModel.setPlaylistFirstVisibleIndex(videoCode, index)
            },
            onIntroductionScrollChange = { index, offset ->
                viewModel.setIntroScrollState(videoCode, index, offset)
            },
            onIntroductionLinkClick = onIntroductionLinkClick,
            downloadGroups = viewModel.downloadGroups.collectAsStateWithLifecycle().value,
            recommendedGroupId = viewModel.recommendedGroupId.collectAsStateWithLifecycle().value,
        )
    }
}

/**
 * 「相关影片」标签页内容。
 *
 * 仅在「相关影片独立标签页」开关开启且非本地下载时出现；
 * 复用简介底部的 [RelatedVideosSection]，独立成可滚动页面。
 */
@Composable
fun RenderVideoRelatedContent(
    viewModel: VideoViewModel,
    onOpenVideo: (HanimeInfo) -> Unit,
    onRetry: () -> Unit,
) {
    val videoState = viewModel.hanimeVideoStateFlow.collectAsStateWithLifecycle().value
    val video = viewModel.hanimeVideoFlow.collectAsStateWithLifecycle().value
    val relatedVideos = video?.relatedHanimes.orEmpty()

    HanimeTheme {
        when {
            video == null && videoState is PageState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingContent()
                }
            }

            // 加载失败时 hanimeVideoFlow 仍为 null，直接落到空态会显示
            // 「这里是空空的」——先给出错误与重试入口，与简介 Tab 一致
            video == null && videoState is PageState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    ErrorContent(
                        title = stringResource(R.string.load_failed_retry),
                        message = videoState.throwable.message,
                        onRetry = onRetry,
                    )
                }
            }

            relatedVideos.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyContent(hint = stringResource(R.string.here_is_empty))
                }
            }

            else -> {
                RelatedVideosSection(
                    videos = relatedVideos,
                    onOpenVideo = onOpenVideo,
                    // 底部导航栏留白由播放页 VideoCollapsingHeader 的页面级 navigationBarsPadding
                    // 统一让出，这里再写会恒为 0。
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
fun RenderVideoCommentContent(
    videoCode: String,
    viewModel: CommentViewModel,
    reportMessages: MutableSharedFlow<CommentMessage>,
    getMessageText: (CommentViewModel.Message) -> String,
) {
    val commentUiState = remember(videoCode) {
        viewModel.getCommentUiState(videoCode)
    }
    // 举报结果文案：主列表与子评论面板共用同一份 VM 流
    val vmReportFlow = remember(viewModel.reportMessage) {
        viewModel.reportMessage.map { message -> CommentMessage(getMessageText(message)) }
    }
    var childCommentId by remember { mutableStateOf(commentUiState.childCommentId) }
    val scope = rememberCoroutineScope()
    // 發評論/回覆成功的反饋與兜底刷新：
    // 正常路徑下新評論由 ViewModel 本地插入（網站響應自帶渲染 HTML），
    // 不重新拉取——評論超過一批（100 條）時新評論不一定在第一頁，
    // 盲目刷新反而看不到自己的評論，還會丟掉已加載的分頁。
    LaunchedEffect(Unit) {
        viewModel.postCommentFlow.collect { state ->
            when (state) {
                PageState.NoMoreData, PageState.Empty -> Unit
                is PageState.Success -> {
                    GlobalToasts.show(
                        application.getString(R.string.comment_post_success),
                        level = GlobalToasts.ToastLevel.SUCCESS,
                    )
                    if (state.info.comment == null) {
                        viewModel.getComment(VIDEO_COMMENT_PREFIX, videoCode)
                    }
                }

                is PageState.Error -> GlobalToasts.show(
                    state.throwable.message
                        ?: application.getString(R.string.send_failed),
                    level = GlobalToasts.ToastLevel.ERROR,
                )

                PageState.Loading -> Unit
            }
        }
    }
    LaunchedEffect(Unit) {
        viewModel.postReplyFlow.collect { state ->
            when (state) {
                PageState.NoMoreData, PageState.Empty -> Unit
                is PageState.Success -> {
                    GlobalToasts.show(
                        application.getString(R.string.reply_post_success),
                        level = GlobalToasts.ToastLevel.SUCCESS,
                    )
                    if (state.info.comment == null) {
                        viewModel.getComment(VIDEO_COMMENT_PREFIX, videoCode)
                    }
                }

                is PageState.Error -> GlobalToasts.show(
                    state.throwable.message
                        ?: application.getString(R.string.send_failed),
                    level = GlobalToasts.ToastLevel.ERROR,
                )

                PageState.Loading -> Unit
            }
        }
    }

    // 评论或回复提交中：输入栏发送按钮置灰，避免重复提交（T-g-08）
    val isPosting by viewModel.isPosting.collectAsStateWithLifecycle()

    HanimeTheme {
        // 评论数据请求与角标收集已上提到 VideoRouteContent：
        // 评论页不随播放页进场预组合，请求在 tabs 层进场即发出。

        val currentChildCommentId = childCommentId
        WindowBottomSheet(
            show = currentChildCommentId != null,
            onDismissRequest = {
                childCommentId = null
                viewModel.setChildCommentId(videoCode, null)
                viewModel.clearVideoReplyList()
            },
        ) {
            if (currentChildCommentId != null) {
                LaunchedEffect(currentChildCommentId) {
                    viewModel.getCommentReply(currentChildCommentId)
                }
                ChildCommentScreen(
                    commentStateFlow = viewModel.videoReplyStateFlow,
                    reportMessageFlow = vmReportFlow,
                    postReplyStateFlow = viewModel.postReplyFlow,
                    commentLikeStateFlow = viewModel.commentLikeFlow,
                    reportReasons = viewModel.reportReason,
                    isSubmitting = isPosting,
                    isAlreadyLogin = isAlreadyLogin,
                    onRefresh = { viewModel.getCommentReply(currentChildCommentId) },
                    onReply = { _, text ->
                        viewModel.postReply(currentChildCommentId, text)
                    },
                    onReport = { comment, reason ->
                        viewModel.reportComment(
                            reason.reasonKey ?: reason.value,
                            viewModel.currentUserId,
                            "${Preferences.baseUrl}watch?v=$videoCode",
                            comment.reportableType,
                            comment.reportableId,
                        )
                    },
                    onThumbUp = { comment ->
                        viewModel.likeChildComment(
                            true,
                            0,
                            comment,
                            likeCommentStatus = comment.post.likeCommentStatus,
                        )
                    },
                    onThumbDown = { comment ->
                        viewModel.likeChildComment(
                            false,
                            0,
                            comment,
                            unlikeCommentStatus = comment.post.unlikeCommentStatus,
                        )
                    },
                    onCommentLikeSuccess = viewModel::handleCommentLike,
                )
            }
        }

        // 页面本地的"有点问题"提示与 VM 的举报结果合并，主列表此前只接了前者
        val sharedReportFlow = remember(reportMessages, vmReportFlow) {
            merge(reportMessages.asSharedFlow(), vmReportFlow)
        }
        CommentScreen(
            commentStateFlow = viewModel.videoCommentStateFlow,
            reportMessageFlow = sharedReportFlow,
            commentLikeStateFlow = viewModel.commentLikeFlow,
            onCommentLikeSuccess = viewModel::handleCommentLike,
            currentSortType = viewModel.currentSortType,
            reportReasons = viewModel.reportReason,
            isSubmitting = isPosting,
            isAlreadyLogin = isAlreadyLogin,
            onRefresh = { viewModel.getComment(VIDEO_COMMENT_PREFIX, videoCode) },
            onReply = { comment, text ->
                if (!isAlreadyLogin) return@CommentScreen
                val replyTargetId = comment.replyTargetIdOrNull
                if (replyTargetId == null) {
                    scope.launch {
                        reportMessages.emit(CommentMessage(getMessageText(CommentViewModel.Message(R.string.there_is_a_small_issue))))
                    }
                    return@CommentScreen
                }
                viewModel.postReply(replyTargetId, text)
            },
            onReport = { comment, reason ->
                viewModel.reportComment(
                    reason.reasonKey ?: reason.value,
                    viewModel.currentUserId,
                    "${Preferences.baseUrl}watch?v=${videoCode}",
                    comment.reportableType,
                    comment.reportableId,
                )
            },
            onThumbUp = { comment ->
                if (!isAlreadyLogin) return@CommentScreen
                if (comment.isChildComment) {
                    viewModel.likeChildComment(
                        true,
                        0,
                        comment,
                        likeCommentStatus = comment.post.likeCommentStatus,
                    )
                } else {
                    viewModel.likeComment(
                        true,
                        0,
                        comment,
                        likeCommentStatus = comment.post.likeCommentStatus,
                    )
                }
            },
            onThumbDown = { comment ->
                if (!isAlreadyLogin) return@CommentScreen
                if (comment.isChildComment) {
                    viewModel.likeChildComment(
                        false,
                        0,
                        comment,
                        unlikeCommentStatus = comment.post.unlikeCommentStatus,
                    )
                } else {
                    viewModel.likeComment(
                        false,
                        0,
                        comment,
                        unlikeCommentStatus = comment.post.unlikeCommentStatus,
                    )
                }
            },
            onViewMoreReplies = { comment ->
                val replyTargetId = comment.replyTargetIdOrNull
                if (replyTargetId == null) {
                    scope.launch {
                        reportMessages.emit(CommentMessage(getMessageText(CommentViewModel.Message(R.string.there_is_a_small_issue))))
                    }
                    return@CommentScreen
                }
                childCommentId = replyTargetId
                viewModel.setChildCommentId(videoCode, replyTargetId)
            },
            onSortChange = { viewModel.setSortType(it) },
            onComposeComment = {
                viewModel.currentUserId?.let { id ->
                    viewModel.postComment(id, videoCode, VIDEO_COMMENT_PREFIX, it)
                } ?: scope.launch {
                    reportMessages.emit(CommentMessage(getMessageText(CommentViewModel.Message(R.string.there_is_a_small_issue))))
                }
            },
            onLoadMore = { viewModel.loadMoreComments() },
            initialFirstVisibleItemIndex = commentUiState.firstVisibleItemIndex,
            initialFirstVisibleItemScrollOffset = commentUiState.firstVisibleItemScrollOffset,
            onCommentScrollChange = { index, offset ->
                viewModel.setCommentScrollState(videoCode, index, offset)
            },
        )
    }
}
