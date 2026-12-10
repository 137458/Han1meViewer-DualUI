package com.yenaly.han1meviewer.ui.comment

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.constant.PREVIEW_COMMENT_PREFIX
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.component.appbar.HanimeScaffold
import com.yenaly.han1meviewer.ui.component.appbar.rememberPinnedAppBarScrollBehavior
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import com.yenaly.han1meviewer.ui.preview.screen.shiftMonthCode
import com.yenaly.han1meviewer.ui.preview.screen.toNormalDateLabel
import com.yenaly.han1meviewer.ui.comment.screen.ChildCommentScreen
import com.yenaly.han1meviewer.ui.comment.screen.CommentMessage
import com.yenaly.han1meviewer.ui.comment.screen.CommentScreen
import com.yenaly.han1meviewer.ui.comment.viewmodel.CommentViewModel
import com.yenaly.han1meviewer.ui.comment.viewmodel.PreviewCommentPrefetcher
import com.yenaly.han1meviewer.ui.navigation.PreviewCommentRoute
import com.yenaly.han1meviewer.util.ext.application
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import com.yenaly.han1meviewer.ui.preview.screen.currentDateCode as currentMonthCode

@Composable
fun PreviewCommentRouteScreen(
    activity: MainActivity,
    route: PreviewCommentRoute,
    onBack: () -> Unit,
) {
    val viewModel: CommentViewModel = hiltViewModel(viewModelStoreOwner = activity)

    UiEffectHost(effects = viewModel.effects)
    val commentState = viewModel.videoCommentStateFlow
    val currentMonth = remember { currentMonthCode() }
    var currentDateCode by rememberSaveable { mutableStateOf(route.dateCode) }
    val currentDateLabel = remember(currentDateCode) { toNormalDateLabel(currentDateCode) }
    val commentUiState = remember(currentDateCode) {
        viewModel.getCommentUiState(currentDateCode)
    }
    var childCommentId by rememberSaveable { mutableStateOf(commentUiState.childCommentId) }
    var initialPrefetchConsumed by rememberSaveable { mutableStateOf(false) }
    // 评论/回复提交进行中：输入栏据此把发送按钮置灰（T-g-08）
    val isSubmitting by viewModel.isPosting.collectAsStateWithLifecycle()

    fun shiftCommentMonth(delta: Int) {
        val targetDateCode = shiftMonthCode(currentDateCode, delta)
        if (targetDateCode == currentDateCode) return
        if (targetDateCode > currentMonth) return
        childCommentId = null
        viewModel.setChildCommentId(targetDateCode, null)
        viewModel.clearVideoReplyList()
        viewModel.clearCommentData()
        currentDateCode = targetDateCode
    }
    val scope = rememberCoroutineScope()
    // 上报消息可能在没有收集者时发出（无子评论面板时 CommentScreen 仍在组合），
    // 有界缓冲 + DROP_OLDEST 保证 emit 不挂起，也不阻塞发起的协程。
    val reportMessages = remember {
        MutableSharedFlow<CommentMessage>(
            extraBufferCapacity = COMMENT_MESSAGE_BUFFER,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
    }

    LaunchedEffect(currentDateCode) {
        // 预览页可能已经为同一个月发起预取：等预取落地再决定是否补拉，
        // 既不会把在途的预取请求顶掉，也不会丢掉预取结果。
        val prefetched = !initialPrefetchConsumed &&
                currentDateCode == route.dateCode &&
                viewModel.lastCommentCode == route.dateCode
        initialPrefetchConsumed = true
        if (prefetched) {
            val settled = commentState.first { it !is PageState.Loading }
            if (settled.dataOrNull?.items?.videoComment.isNullOrEmpty()) {
                viewModel.getComment(PREVIEW_COMMENT_PREFIX, currentDateCode)
            }
        } else {
            viewModel.getComment(PREVIEW_COMMENT_PREFIX, currentDateCode)
        }
    }

    DisposableEffect(Unit) {
        PreviewCommentPrefetcher.here(viewModel)
            .tag(PreviewCommentPrefetcher.Scope.PREVIEW_COMMENT_ACTIVITY)
        onDispose {
            PreviewCommentPrefetcher.bye(PreviewCommentPrefetcher.Scope.PREVIEW_COMMENT_ACTIVITY)
        }
    }

    LaunchedEffect(currentDateCode) {
        viewModel.postCommentFlow.collect { state ->
            when (state) {
                PageState.NoMoreData, PageState.Empty -> Unit
                is PageState.Success -> {
                    GlobalToasts.show(
                        activity.getString(R.string.comment_post_success),
                        level = GlobalToasts.ToastLevel.SUCCESS,
                    )
                    // 新評論已由 ViewModel 本地插入；僅當響應解析失敗時退回刷新
                    if (state.info.comment == null) {
                        viewModel.getComment(PREVIEW_COMMENT_PREFIX, currentDateCode)
                    }
                }

                is PageState.Error -> GlobalToasts.show(
                    state.throwable.message ?: activity.getString(R.string.send_failed),
                    level = GlobalToasts.ToastLevel.ERROR,
                )

                PageState.Loading -> Unit
            }
        }
    }

    LaunchedEffect(currentDateCode) {
        viewModel.postReplyFlow.collect { state ->
            when (state) {
                PageState.NoMoreData, PageState.Empty -> Unit
                is PageState.Success -> {
                    GlobalToasts.show(
                        activity.getString(R.string.reply_post_success),
                        level = GlobalToasts.ToastLevel.SUCCESS,
                    )
                    if (state.info.comment == null) {
                        viewModel.getComment(PREVIEW_COMMENT_PREFIX, currentDateCode)
                    }
                }

                is PageState.Error -> GlobalToasts.show(
                    state.throwable.message ?: activity.getString(R.string.send_failed),
                    level = GlobalToasts.ToastLevel.ERROR,
                )

                PageState.Loading -> Unit
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.commentLikeFlow.collect { state ->
            if (state is PageState.Success) {
                viewModel.handleCommentLike(state.info)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.reportMessage.collect { msg ->
            val text = if (msg.args.isNotEmpty()) {
                activity.getString(msg.resId, *msg.args.toTypedArray())
            } else {
                activity.getString(msg.resId)
            }
            reportMessages.emit(CommentMessage(text))
        }
    }

    val currentChildCommentId = childCommentId
    WindowBottomSheet(
        show = currentChildCommentId != null,
        onDismissRequest = {
            childCommentId = null
            viewModel.setChildCommentId(currentDateCode, null)
            viewModel.clearVideoReplyList()
        },
    ) {
        if (currentChildCommentId != null) {
            LaunchedEffect(currentChildCommentId) {
                viewModel.getCommentReply(currentChildCommentId)
            }
            val mappedReportFlow = remember(viewModel.reportMessage) {
                viewModel.reportMessage.map { message ->
                    val text = if (message.args.isNotEmpty()) {
                        application.getString(message.resId, *message.args.toTypedArray())
                    } else {
                        application.getString(message.resId)
                    }
                    CommentMessage(text)
                }
            }
            ChildCommentScreen(
                commentStateFlow = viewModel.videoReplyStateFlow,
                reportMessageFlow = mappedReportFlow,
                postReplyStateFlow = viewModel.postReplyFlow,
                commentLikeStateFlow = viewModel.commentLikeFlow,
                reportReasons = viewModel.reportReason,
                isAlreadyLogin = Preferences.isAlreadyLogin,
                onRefresh = { viewModel.getCommentReply(currentChildCommentId) },
                onReply = { _, text ->
                    viewModel.postReply(currentChildCommentId, text)
                },
                onReport = { comment, reason ->
                    viewModel.reportComment(
                        reason.reasonKey ?: reason.value,
                        viewModel.currentUserId,
                        // 新番預告評論的檢舉應跳回對應月份的預告頁，而非 watch 頁
                        "${Preferences.baseUrl}previews/$currentDateCode",
                        comment.reportableType,
                        comment.reportableId,
                    )
                },
                onThumbUp = { comment ->
                    viewModel.likeChildComment(
                        true, 0, comment,
                        likeCommentStatus = comment.post.likeCommentStatus,
                    )
                },
                onThumbDown = { comment ->
                    viewModel.likeChildComment(
                        false, 0, comment,
                        unlikeCommentStatus = comment.post.unlikeCommentStatus,
                    )
                },
                onCommentLikeSuccess = viewModel::handleCommentLike,
                isSubmitting = isSubmitting,
            )
        }
    }

    val scrollBehavior = rememberPinnedAppBarScrollBehavior()
    // 切月份会重建列表，但 contentOffset 不会自动归零，顶栏会一直保持染色
    LaunchedEffect(currentDateCode) {
        scrollBehavior.state.contentOffset = 0f
    }

    HanimeScaffold(
        title = stringResource(R.string.latest_hanime_comment, currentDateLabel),
        onBack = onBack,
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        scrollBehavior = scrollBehavior,
        actions = {
            HanimeIconButton(
                onClick = { shiftCommentMonth(-1) },
                backgroundColor = MiuixTheme.colorScheme.secondaryContainer,
            ) {
                MiuixIcon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.previous_month),
                )
            }
            HanimeIconButton(
                onClick = { shiftCommentMonth(1) },
                enabled = currentDateCode < currentMonth,
                backgroundColor = MiuixTheme.colorScheme.secondaryContainer,
            ) {
                MiuixIcon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.next_month),
                )
            }
        },
    ) { paddingValues ->
        key(currentDateCode) {
            CommentScreen(
                commentStateFlow = commentState,
                reportMessageFlow = reportMessages,
                currentSortType = viewModel.currentSortType,
                reportReasons = viewModel.reportReason,
                isAlreadyLogin = Preferences.isAlreadyLogin,
                onRefresh = { viewModel.getComment(PREVIEW_COMMENT_PREFIX, currentDateCode) },
                onReply = { comment, text ->
                    if (!Preferences.isAlreadyLogin) return@CommentScreen
                    val replyTargetId = comment.replyTargetIdOrNull
                    if (replyTargetId == null) {
                        scope.launch {
                            reportMessages.emit(CommentMessage(activity.getString(R.string.there_is_a_small_issue)))
                        }
                        return@CommentScreen
                    }
                    viewModel.postReply(replyTargetId, text)
                },
                onReport = { comment, reason ->
                    viewModel.reportComment(
                        reason.reasonKey ?: reason.value,
                        viewModel.currentUserId,
                        // 新番預告評論的檢舉應跳回對應月份的預告頁，而非 watch 頁
                        "${Preferences.baseUrl}previews/$currentDateCode",
                        comment.reportableType,
                        comment.reportableId,
                    )
                },
                onThumbUp = { comment ->
                    if (!Preferences.isAlreadyLogin) return@CommentScreen
                    if (comment.isChildComment) {
                        viewModel.likeChildComment(
                            true,
                            0,
                            comment,
                            likeCommentStatus = comment.post.likeCommentStatus
                        )
                    } else {
                        viewModel.likeComment(
                            true,
                            0,
                            comment,
                            likeCommentStatus = comment.post.likeCommentStatus
                        )
                    }
                },
                onThumbDown = { comment ->
                    if (!Preferences.isAlreadyLogin) return@CommentScreen
                    if (comment.isChildComment) {
                        viewModel.likeChildComment(
                            false,
                            0,
                            comment,
                            unlikeCommentStatus = comment.post.unlikeCommentStatus
                        )
                    } else {
                        viewModel.likeComment(
                            false,
                            0,
                            comment,
                            unlikeCommentStatus = comment.post.unlikeCommentStatus
                        )
                    }
                },
                onViewMoreReplies = { comment ->
                    comment.replyTargetIdOrNull?.let {
                        childCommentId = it
                        viewModel.setChildCommentId(currentDateCode, it)
                    }
                },
                onSortChange = viewModel::setSortType,
                onLoadMore = { viewModel.loadMoreComments() },
                onComposeComment = { text ->
                    viewModel.currentUserId?.let { id ->
                        viewModel.postComment(id, currentDateCode, PREVIEW_COMMENT_PREFIX, text)
                    } ?: scope.launch {
                        reportMessages.emit(CommentMessage(activity.getString(R.string.there_is_a_small_issue)))
                    }
                },
                initialFirstVisibleItemIndex = commentUiState.firstVisibleItemIndex,
                initialFirstVisibleItemScrollOffset = commentUiState.firstVisibleItemScrollOffset,
                onCommentScrollChange = { index, offset ->
                    viewModel.setCommentScrollState(currentDateCode, index, offset)
                },
                isSubmitting = isSubmitting,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
            )
        }
    }
}

/** 评论上报消息的缓冲容量：没有收集者时只保留最近的几条，超出丢弃最旧的。 */
private const val COMMENT_MESSAGE_BUFFER = 8
