// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.video

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.constant.VIDEO_COMMENT_PREFIX
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.comment.screen.CommentMessage
import com.yenaly.han1meviewer.ui.comment.viewmodel.CommentViewModel
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.coui.page.comment.CouiChildCommentSheet
import com.yenaly.han1meviewer.ui.coui.page.comment.CouiPreviewCommentContent
import com.yenaly.han1meviewer.util.ext.application
import kotlinx.coroutines.flow.map

/**
 * 播放页评论段的 ColorOS 实现。
 *
 * 数据装配与 HyperOS 版一致：同一个 Activity 作用域的 [CommentViewModel] 由宿主传入，
 * 拉取、发帖、点赞、检举链完全共用，这里只换渲染——
 * 列表用 COUI 评论卡（[CouiPreviewCommentContent]，与预览页评论区同一实现），
 * 子评论面板用 COUI [CouiChildCommentSheet]。
 *
 * 帖子数角标、评论预取与发帖后的角标自增仍由宿主 [com.yenaly.han1meviewer.ui.video.screen.VideoRouteContent]
 * 负责，本段不重复收集。
 */
@Composable
fun CouiVideoCommentSection(
    viewModel: CommentViewModel,
    videoCode: String,
) {
    val commentUiState = remember(videoCode) { viewModel.getCommentUiState(videoCode) }
    var childCommentId by remember(videoCode) { mutableStateOf(commentUiState.childCommentId) }

    // 检举结果文案：主列表与子评论面板共用同一份 VM 流。
    // 提示统一由子评论面板常驻的收集器弹出，这里不再重复弹一次。
    val reportMessages = remember(viewModel) {
        viewModel.reportMessage.map { message -> CommentMessage(getCommentMessageText(message)) }
    }

    // 发帖/回复成功与失败的提示，以及解析失败时的兜底刷新；与 HyperOS 评论段同一条策略
    LaunchedEffect(viewModel, videoCode) {
        viewModel.postCommentFlow.collect { state ->
            when (state) {
                PageState.NoMoreData, PageState.Empty, PageState.Loading -> Unit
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
                    state.throwable.message ?: application.getString(R.string.send_failed),
                    level = GlobalToasts.ToastLevel.ERROR,
                )
            }
        }
    }
    LaunchedEffect(viewModel, videoCode) {
        viewModel.postReplyFlow.collect { state ->
            when (state) {
                PageState.NoMoreData, PageState.Empty, PageState.Loading -> Unit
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
                    state.throwable.message ?: application.getString(R.string.send_failed),
                    level = GlobalToasts.ToastLevel.ERROR,
                )
            }
        }
    }

    // 子评论面板：COUI BottomSheet + COUI 评论卡片，回复/点赞/检举沿用同一套 VM 链
    val currentChildCommentId = childCommentId
    LaunchedEffect(currentChildCommentId) {
        currentChildCommentId?.let { viewModel.getCommentReply(it) }
    }
    CouiChildCommentSheet(
        visible = currentChildCommentId != null,
        commentStateFlow = viewModel.videoReplyStateFlow,
        reportMessageFlow = reportMessages,
        postReplyStateFlow = viewModel.postReplyFlow,
        commentLikeStateFlow = viewModel.commentLikeFlow,
        reportReasons = viewModel.reportReason,
        isAlreadyLogin = Preferences.isAlreadyLogin,
        onRefresh = { currentChildCommentId?.let { viewModel.getCommentReply(it) } },
        onReply = { _, text ->
            currentChildCommentId?.let { viewModel.postReply(it, text) }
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
        onDismiss = {
            childCommentId = null
            viewModel.setChildCommentId(videoCode, null)
            viewModel.clearVideoReplyList()
        },
    )

    CouiPreviewCommentContent(
        state = viewModel.videoCommentStateFlow.collectAsStateWithLifecycle().value,
        sortType = viewModel.currentSortType.collectAsStateWithLifecycle().value,
        isAlreadyLogin = Preferences.isAlreadyLogin,
        reportReasons = viewModel.reportReason,
        onRefresh = { viewModel.getComment(VIDEO_COMMENT_PREFIX, videoCode) },
        onReply = { comment, text ->
            val replyTargetId = comment.replyTargetIdOrNull
            if (replyTargetId == null) {
                GlobalToasts.show(application.getString(R.string.there_is_a_small_issue))
            } else {
                viewModel.postReply(replyTargetId, text)
            }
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
            comment.replyTargetIdOrNull?.let { replyTargetId ->
                childCommentId = replyTargetId
                viewModel.setChildCommentId(videoCode, replyTargetId)
            }
        },
        onSortChange = viewModel::setSortType,
        onComposeComment = { text ->
            val currentUserId = viewModel.currentUserId
            if (currentUserId == null) {
                GlobalToasts.show(application.getString(R.string.there_is_a_small_issue))
            } else {
                viewModel.postComment(currentUserId, videoCode, VIDEO_COMMENT_PREFIX, text)
            }
        },
        onLoadMore = viewModel::loadMoreComments,
        initialFirstVisibleItemIndex = commentUiState.firstVisibleItemIndex,
        initialFirstVisibleItemScrollOffset = commentUiState.firstVisibleItemScrollOffset,
        onScrollChange = { index, offset ->
            viewModel.setCommentScrollState(videoCode, index, offset)
        },
    )
}

/** 检举结果文案：与宿主一致的资源拼接规则（带格式化参数时展开参数）。 */
private fun getCommentMessageText(message: CommentViewModel.Message): String =
    if (message.args.isNotEmpty()) {
        application.getString(message.resId, *message.args.toTypedArray())
    } else {
        application.getString(message.resId)
    }
