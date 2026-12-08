// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.comment

import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.constant.PREVIEW_COMMENT_PREFIX
import com.yenaly.han1meviewer.logic.model.VideoComments
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.comment.screen.ChildCommentScreen
import com.yenaly.han1meviewer.ui.comment.screen.CommentMessage
import com.yenaly.han1meviewer.ui.comment.screen.CommentSortType
import com.yenaly.han1meviewer.ui.comment.viewmodel.CommentViewModel
import com.yenaly.han1meviewer.ui.comment.viewmodel.PreviewCommentPrefetcher
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.component.layout.BottomSheetHandler
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.coui.component.CouiTopBarAction
import com.yenaly.han1meviewer.ui.navigation.PreviewCommentRoute
import com.yenaly.han1meviewer.ui.preview.screen.shiftMonthCode
import com.yenaly.han1meviewer.ui.preview.screen.toNormalDateLabel
import com.yenaly.han1meviewer.util.ext.findActivityOrNull
import com.yenaly.han1meviewer.util.text.parseTimeStrToMinutes
import com.yenaly.han1meviewer.util.text.safeSortedBy
import kotlinx.coroutines.flow.MutableSharedFlow
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import com.yenaly.han1meviewer.ui.preview.screen.currentDateCode as currentMonthCode

/**
 * 预览页评论区的 ColorOS 实现（P4-C4，A 路线）。
 *
 * 数据装配沿用 HyperOS 入口（同一 Activity 作用域的 CommentViewModel、同一套预取、
 * 发帖与检举流），渲染换成 COUI：顶栏 CouiScaffold、排序 CouiChipRow、
 * 列表三态 CouiPageStateHost + 卡片 CouiCard。
 */

/**
 * 月份切换守卫：目标月份既不能等于当前月份，也不能越过"本月"。
 *
 * 日期码是 yyyyMM 定长字符串，字典序即时间序，直接比较字符串即可。
 */
internal fun couiCanShiftMonth(currentDateCode: String, currentMonth: String, delta: Int): Boolean {
    val target = shiftMonthCode(currentDateCode, delta)
    return target != currentDateCode && target <= currentMonth
}

/**
 * 评论排序：与 HyperOS 评论区同一套规则（时间取相对时间解析，回复数与赞踩数取原始值）。
 *
 * safeSortedBy 在比较过程抛错时退回原序，保持与列表页一致的安全行为。
 */
internal fun couiSortComments(
    list: List<VideoComments.VideoComment>,
    type: CommentSortType,
): List<VideoComments.VideoComment> = when (type) {
    CommentSortType.LATEST -> list.safeSortedBy(
        { parseTimeStrToMinutes(it.date) },
        descending = false,
    )

    CommentSortType.EARLIEST -> list.safeSortedBy(
        { parseTimeStrToMinutes(it.date) },
        descending = true,
    )

    CommentSortType.MOST_REPLY -> list.safeSortedBy({ it.replyCount ?: 0 }, descending = true)
    CommentSortType.MOST_LIKES -> list.safeSortedBy({ it.realLikesCount ?: 0 }, descending = true)
    CommentSortType.MOST_DISLIKES -> list.safeSortedBy({ it.realLikesCount ?: 0 }, descending = false)
}

/**
 * 有状态入口：注册进 couiPagesC4。
 *
 * 与 HyperOS 入口共用 viewModelStoreOwner = activity 的 CommentViewModel：
 * 皮肤切换或页面重建时评论数据、滚动位置与预取结果都不丢。
 */
@Composable
fun CouiPreviewCommentScreen(key: PreviewCommentRoute) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull<MainActivity>() }
    val navigator = rememberCouiNavigator()
    val onBack: () -> Unit = { navigator.couiGoBack() }

    if (activity == null) {
        // 宿主未就绪时降级为不可交互外壳，不抛异常（CouiNavigation 契约）
        CouiScaffold(title = "", onBack = onBack) { padding ->
            Box(Modifier.fillMaxSize().padding(padding))
        }
        return
    }

    val viewModel: CommentViewModel = hiltViewModel(viewModelStoreOwner = activity)

    UiEffectHost(effects = viewModel.effects)
    val commentState = viewModel.videoCommentStateFlow
    val currentMonth = remember { currentMonthCode() }
    var currentDateCode by rememberSaveable { mutableStateOf(key.dateCode) }
    val currentDateLabel = remember(currentDateCode) { toNormalDateLabel(currentDateCode) }
    val commentUiState = remember(currentDateCode) { viewModel.getCommentUiState(currentDateCode) }
    var childCommentId by rememberSaveable { mutableStateOf(commentUiState.childCommentId) }
    var initialPrefetchConsumed by rememberSaveable { mutableStateOf(false) }
    // 检举回跳地址：新番預告評論的檢舉应回到对应月份的预告页，而非 watch 页
    val previewPageUrl = Preferences.baseUrl + "previews/" + currentDateCode

    fun shiftCommentMonth(delta: Int) {
        if (!couiCanShiftMonth(currentDateCode, currentMonth, delta)) return
        childCommentId = null
        viewModel.setChildCommentId(currentDateCode, null)
        viewModel.clearVideoReplyList()
        viewModel.clearCommentData()
        currentDateCode = shiftMonthCode(currentDateCode, delta)
    }

    val prefetchedComments =
        commentState.collectAsStateWithLifecycle().value.dataOrNull?.items?.videoComment.orEmpty()
    val hasPrefetchedComments =
        prefetchedComments.isNotEmpty() && viewModel.lastCommentCode == key.dateCode
    val reportMessages = remember { MutableSharedFlow<CommentMessage>() }

    LaunchedEffect(currentDateCode) {
        if (!initialPrefetchConsumed &&
            currentDateCode == key.dateCode &&
            hasPrefetchedComments
        ) {
            initialPrefetchConsumed = true
            viewModel.updateComments(prefetchedComments)
        } else {
            initialPrefetchConsumed = true
            viewModel.getCommentIfNeeded(PREVIEW_COMMENT_PREFIX, currentDateCode)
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
                PageState.NoMoreData, PageState.Empty, PageState.Loading -> Unit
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
            }
        }
    }

    LaunchedEffect(currentDateCode) {
        viewModel.postReplyFlow.collect { state ->
            when (state) {
                PageState.NoMoreData, PageState.Empty, PageState.Loading -> Unit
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

    // 检举结果文案（含失败原因）走 COUI 页内的 toast 与子评论面板的提示流
    LaunchedEffect(Unit) {
        viewModel.reportMessage.collect { message ->
            val text = if (message.args.isNotEmpty()) {
                activity.getString(message.resId, *message.args.toTypedArray())
            } else {
                activity.getString(message.resId)
            }
            reportMessages.emit(CommentMessage(text))
            GlobalToasts.show(text)
        }
    }

    // 子评论面板沿用 HyperOS 的无状态内容（WindowBottomSheet + ChildCommentScreen），
    // 数据与回调由本页装配，避免重写回复/点赞/检举链。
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
            BottomSheetHandler()
            ChildCommentScreen(
                commentStateFlow = viewModel.videoReplyStateFlow,
                reportMessageFlow = reportMessages,
                postReplyStateFlow = viewModel.postReplyFlow,
                commentLikeStateFlow = viewModel.commentLikeFlow,
                reportReasons = viewModel.reportReason,
                isAlreadyLogin = Preferences.isAlreadyLogin,
                onRefresh = { viewModel.getCommentReply(currentChildCommentId) },
                onReply = { _, text -> viewModel.postReply(currentChildCommentId, text) },
                onReport = { comment, reason ->
                    viewModel.reportComment(
                        reason.reasonKey ?: reason.value,
                        viewModel.currentUserId,
                        previewPageUrl,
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
            )
        }
    }

    CouiScaffold(
        title = stringResource(R.string.latest_hanime_comment, currentDateLabel),
        onBack = onBack,
        actions = {
            CouiTopBarAction(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.previous_month),
                onClick = { shiftCommentMonth(-1) },
            )
            CouiTopBarAction(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.next_month),
                enabled = couiCanShiftMonth(currentDateCode, currentMonth, 1),
                onClick = { shiftCommentMonth(1) },
            )
        },
    ) { padding ->
        // 切月份换的是整份列表与滚动位置，用 key 重建子树，避免沿用上个月的列表状态
        key(currentDateCode) {
            CouiPreviewCommentContent(
                state = commentState.collectAsStateWithLifecycle().value,
                sortType = viewModel.currentSortType.collectAsStateWithLifecycle().value,
                isAlreadyLogin = Preferences.isAlreadyLogin,
                reportReasons = viewModel.reportReason,
                initialFirstVisibleItemIndex = commentUiState.firstVisibleItemIndex,
                initialFirstVisibleItemScrollOffset = commentUiState.firstVisibleItemScrollOffset,
                onRefresh = { viewModel.getComment(PREVIEW_COMMENT_PREFIX, currentDateCode) },
                onReply = { comment, text ->
                    val replyTargetId = comment.replyTargetIdOrNull
                    if (replyTargetId == null) {
                        GlobalToasts.show(activity.getString(R.string.there_is_a_small_issue))
                    } else {
                        viewModel.postReply(replyTargetId, text)
                    }
                },
                onReport = { comment, reason ->
                    viewModel.reportComment(
                        reason.reasonKey ?: reason.value,
                        viewModel.currentUserId,
                        previewPageUrl,
                        comment.reportableType,
                        comment.reportableId,
                    )
                },
                onThumbUp = { comment ->
                    if (comment.isChildComment) {
                        viewModel.likeChildComment(
                            true, 0, comment,
                            likeCommentStatus = comment.post.likeCommentStatus,
                        )
                    } else {
                        viewModel.likeComment(
                            true, 0, comment,
                            likeCommentStatus = comment.post.likeCommentStatus,
                        )
                    }
                },
                onThumbDown = { comment ->
                    if (comment.isChildComment) {
                        viewModel.likeChildComment(
                            false, 0, comment,
                            unlikeCommentStatus = comment.post.unlikeCommentStatus,
                        )
                    } else {
                        viewModel.likeComment(
                            false, 0, comment,
                            unlikeCommentStatus = comment.post.unlikeCommentStatus,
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
                onComposeComment = { text ->
                    viewModel.currentUserId?.let { id ->
                        viewModel.postComment(id, currentDateCode, PREVIEW_COMMENT_PREFIX, text)
                    } ?: GlobalToasts.show(activity.getString(R.string.there_is_a_small_issue))
                },
                onLoadMore = { viewModel.loadMoreComments() },
                onScrollChange = { index, offset ->
                    viewModel.setCommentScrollState(currentDateCode, index, offset)
                },
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

/** 排序项文案。 */
@Composable
internal fun couiSortLabel(type: CommentSortType): String = stringResource(
    when (type) {
        CommentSortType.LATEST -> R.string.sort_by_newest
        CommentSortType.EARLIEST -> R.string.sort_by_oldest
        CommentSortType.MOST_REPLY -> R.string.sort_by_replies
        CommentSortType.MOST_LIKES -> R.string.sort_most_likes
        CommentSortType.MOST_DISLIKES -> R.string.sort_most_dislikes
    }
)
