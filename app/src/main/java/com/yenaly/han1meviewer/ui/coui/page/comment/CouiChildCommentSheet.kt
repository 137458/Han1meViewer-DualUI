// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.comment

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.SingleChoiceDialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.sheet.BottomSheet
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.PostCommentResult
import com.yenaly.han1meviewer.logic.model.ReportReason
import com.yenaly.han1meviewer.logic.model.VideoCommentArgs
import com.yenaly.han1meviewer.logic.model.VideoComments
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.comment.screen.CommentMessage
import com.yenaly.han1meviewer.ui.coui.component.CouiCommentReplyBar
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.couiScrollEdgeHaptic
import com.yenaly.han1meviewer.util.text.parseTimeStrToMinutes
import com.yenaly.han1meviewer.util.text.safeSortedBy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * 子评论面板的 ColorOS 实现：COUI [BottomSheet] 承载评论列表，回复与检举沿用
 * 同一套数据流（[CommentReplyBar] 与 COUI 单选弹窗）。
 *
 * 面板由宿主常驻组合，[visible] 为 false 时交给库播放退场；关闭时清掉回复草稿，
 * 避免下次打开沿用上一次的输入。
 */
@Composable
fun CouiChildCommentSheet(
    visible: Boolean,
    commentStateFlow: StateFlow<PageState<List<VideoComments.VideoComment>>>,
    reportMessageFlow: Flow<CommentMessage>,
    postReplyStateFlow: Flow<PageState<PostCommentResult>>,
    commentLikeStateFlow: Flow<PageState<VideoCommentArgs>>,
    reportReasons: List<ReportReason>,
    isAlreadyLogin: Boolean,
    onRefresh: () -> Unit,
    onReply: (VideoComments.VideoComment, String) -> Unit,
    onReport: (VideoComments.VideoComment, ReportReason) -> Unit,
    onThumbUp: (VideoComments.VideoComment) -> Unit,
    onThumbDown: (VideoComments.VideoComment) -> Unit,
    onCommentLikeSuccess: (VideoCommentArgs) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetVisible = remember { mutableStateOf(visible) }
    SideEffect { sheetVisible.value = visible }

    val state by commentStateFlow.collectAsStateWithLifecycle()
    val comments = (state as? PageState.Success)?.info.orEmpty()

    var replyingComment by remember { mutableStateOf<VideoComments.VideoComment?>(null) }
    var replyText by remember { mutableStateOf(TextFieldValue("")) }
    var reportComment by remember { mutableStateOf<VideoComments.VideoComment?>(null) }
    var selectedReasonIndex by remember { mutableIntStateOf(-1) }

    val loginFirstText = stringResource(R.string.login_first)
    val sendFailedText = stringResource(R.string.send_failed)
    val sendingReplyText = stringResource(R.string.sending_reply)
    val commentTooShortText = stringResource(R.string.comment_too_short)

    LaunchedEffect(reportMessageFlow) {
        reportMessageFlow.collect { message ->
            if (message.text.isNotBlank()) {
                GlobalToasts.show(message.text)
            }
        }
    }

    LaunchedEffect(postReplyStateFlow) {
        postReplyStateFlow.collect { replyState ->
            when (replyState) {
                PageState.NoMoreData, PageState.Empty -> Unit
                is PageState.Error -> GlobalToasts.show(sendFailedText, level = GlobalToasts.ToastLevel.ERROR)
                PageState.Loading -> GlobalToasts.show(sendingReplyText)
                // 成功提示与子回复追加由 CommentViewModel.appendReply 处理，不再立即全量刷新制造竞态。
                is PageState.Success -> Unit
            }
        }
    }

    LaunchedEffect(commentLikeStateFlow) {
        commentLikeStateFlow.collect { likeState ->
            when (likeState) {
                PageState.NoMoreData, PageState.Empty -> Unit
                is PageState.Error -> GlobalToasts.show(
                    likeState.throwable.message ?: "unknown",
                    level = GlobalToasts.ToastLevel.ERROR,
                )

                PageState.Loading -> Unit

                is PageState.Success -> onCommentLikeSuccess(likeState.info)
            }
        }
    }

    // 关闭后丢弃草稿，避免下一次打开子评论面板沿用上一次的回复内容。
    LaunchedEffect(visible) {
        if (!visible) {
            replyingComment = null
            replyText = TextFieldValue("")
            reportComment = null
            selectedReasonIndex = -1
        }
    }

    BackHandler(enabled = replyingComment != null) {
        replyingComment = null
        replyText = TextFieldValue("")
    }

    val sortedComments = remember(comments) {
        comments.safeSortedBy({ parseTimeStrToMinutes(it.date) }, descending = false)
    }

    val density = LocalDensity.current
    val screenHeight = LocalWindowInfo.current.containerSize.height
    val sheetHeight = with(density) { (screenHeight * 0.72f).toDp() }

    BottomSheet(
        visible = sheetVisible,
        onDismissRequest = onDismiss,
        sheetHeight = sheetHeight,
        // 宿主页（CouiWindowBackdrop）提供的窗口源：面板与遮罩由库自行排除。
        // 31–32 上没有源，库的 material 默认值保持 null，面板退回纯色表面。
        backdrop = rememberCouiWindowBackdrop(),
        scrollableContent = false,
        titleContent = {
            CouiText(text = stringResource(R.string.child_comment), kind = CouiTextKind.ItemTitle)
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            if (sortedComments.isNotEmpty()) {
                CouiText(
                    text = stringResource(R.string.video_count, sortedComments.size),
                    kind = CouiTextKind.ItemSummary,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = CouiDimens.Space16,
                        end = CouiDimens.Space16,
                        bottom = CouiDimens.Space4,
                    ),
                )
            }

            CouiPageStateHost(
                state = state,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                emptyHint = stringResource(R.string.comment_not_found),
                onRetry = onRefresh,
            ) {
                LazyColumn(
                    // 顶到边缘继续拉时给一次 COUI ScrollEdge 触感（只挂触感，不接管手势）。
                    modifier = Modifier.fillMaxSize().couiScrollEdgeHaptic(),
                    contentPadding = PaddingValues(
                        horizontal = CouiDimens.PageHorizontalMargin,
                        vertical = CouiDimens.Space12,
                    ),
                    verticalArrangement = Arrangement.spacedBy(CouiDimens.Space12),
                    enableItemAnimation = false,
                ) {
                    items(sortedComments, key = { it.stableKey }) { comment ->
                        CouiCommentCard(
                            comment = comment,
                            onReply = {
                                if (!isAlreadyLogin) {
                                    GlobalToasts.show(
                                        loginFirstText,
                                        level = GlobalToasts.ToastLevel.WARNING,
                                    )
                                } else {
                                    replyingComment = comment
                                    replyText = TextFieldValue("@${comment.username} ")
                                }
                            },
                            onThumbUp = {
                                if (!isAlreadyLogin) {
                                    GlobalToasts.show(
                                        loginFirstText,
                                        level = GlobalToasts.ToastLevel.WARNING,
                                    )
                                } else {
                                    onThumbUp(comment)
                                }
                            },
                            onThumbDown = {
                                if (!isAlreadyLogin) {
                                    GlobalToasts.show(
                                        loginFirstText,
                                        level = GlobalToasts.ToastLevel.WARNING,
                                    )
                                } else {
                                    onThumbDown(comment)
                                }
                            },
                            onReport = {
                                if (!isAlreadyLogin) {
                                    GlobalToasts.show(
                                        loginFirstText,
                                        level = GlobalToasts.ToastLevel.WARNING,
                                    )
                                } else {
                                    reportComment = comment
                                }
                            },
                            onViewMoreReplies = null,
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = replyingComment != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                CouiCommentReplyBar(
                    text = replyText,
                    onTextChange = { replyText = it },
                    onSend = {
                        replyingComment?.let { target ->
                            val prefix = "@${target.username}"
                            val contentLength = replyText.text.trim().removePrefix(prefix).trimStart().length
                            if (contentLength < 5) {
                                GlobalToasts.show(commentTooShortText, level = GlobalToasts.ToastLevel.WARNING)
                            } else {
                                onReply(target, replyText.text)
                                replyingComment = null
                                replyText = TextFieldValue("")
                            }
                        }
                    },
                    placeholder = stringResource(R.string.reply_child_comment),
                )
            }
        }
    }

    // 检举理由：与评论区一致的 COUI 单选弹窗，未选中时提交不可点。
    // 弹窗常驻组合、只由 visible 开关，库才会播放退场动画；items 不能随 reportComment 清空，
    // 退场动画期间库仍会组合内容并对空 items 抛 IllegalArgumentException。
    val reportTarget = reportComment
    if (reportReasons.isNotEmpty()) {
        SingleChoiceDialog(
            visible = reportTarget != null,
            title = stringResource(R.string.whats_wrong_with_him),
            items = reportReasons.mapIndexed { index, reason ->
                CouiSingleChoiceItem(value = index, text = reason.value)
            },
            selectedValue = selectedReasonIndex.takeIf { it in reportReasons.indices },
            onItemSelected = { selectedReasonIndex = it },
            onDismissRequest = {
                reportComment = null
                selectedReasonIndex = -1
            },
            actionRows = listOf(
                listOf(
                    CouiDialogAction(
                        text = stringResource(R.string.cancel),
                        onClick = {
                            reportComment = null
                            selectedReasonIndex = -1
                        },
                    ),
                    CouiDialogAction(
                        text = stringResource(R.string.submit),
                        style = CouiDialogActionStyle.Primary,
                        enabled = selectedReasonIndex in reportReasons.indices,
                        onClick = {
                            reportTarget?.let { target ->
                                reportReasons.getOrNull(selectedReasonIndex)?.let { reason ->
                                    onReport(target, reason)
                                }
                            }
                            reportComment = null
                            selectedReasonIndex = -1
                        },
                    ),
                ),
            ),
        )
    }
}
