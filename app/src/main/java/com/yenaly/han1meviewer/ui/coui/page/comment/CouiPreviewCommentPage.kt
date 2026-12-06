// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.coui.page.comment

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.SingleChoiceDialog
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.effect.couiToolbarFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.constant.PREVIEW_COMMENT_PREFIX
import com.yenaly.han1meviewer.logic.model.ReportReason
import com.yenaly.han1meviewer.logic.model.VideoComments
import com.yenaly.han1meviewer.logic.prefs.Preferences
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.logic.state.canLoadMore
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.logic.state.isPullRefreshing
import com.yenaly.han1meviewer.ui.activity.MainActivity
import com.yenaly.han1meviewer.ui.comment.screen.ChildCommentScreen
import com.yenaly.han1meviewer.ui.comment.screen.CommentMessage
import com.yenaly.han1meviewer.ui.comment.screen.CommentSortType
import com.yenaly.han1meviewer.ui.comment.viewmodel.CommentViewModel
import com.yenaly.han1meviewer.ui.comment.viewmodel.PreviewCommentPrefetcher
import com.yenaly.han1meviewer.ui.component.dialog.CommentReplyBar
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.feedback.UiEffectHost
import com.yenaly.han1meviewer.ui.component.layout.BottomSheetHandler
import com.yenaly.han1meviewer.ui.component.list.HanimePullToRefreshBox
import com.yenaly.han1meviewer.ui.coui.component.CouiCard
import com.yenaly.han1meviewer.ui.coui.component.CouiChipRow
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.couiGoBack
import com.yenaly.han1meviewer.ui.coui.component.rememberCouiNavigator
import com.yenaly.han1meviewer.ui.navigation.PreviewCommentRoute
import com.yenaly.han1meviewer.ui.preview.screen.shiftMonthCode
import com.yenaly.han1meviewer.ui.preview.screen.toNormalDateLabel
import com.yenaly.han1meviewer.util.ext.findActivityOrNull
import com.yenaly.han1meviewer.util.text.DisplayTextLocalizer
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
            CouiTopBarActionButton(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.previous_month),
                onClick = { shiftCommentMonth(-1) },
            )
            CouiTopBarActionButton(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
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

/**
 * 无状态内容：只吃不可变状态与回调，供截图与回归直接渲染。
 *
 * 输入栏沿用 HyperOS 的 CommentReplyBar：COUI-Kit 的 MessageInputBar 需 API 34
 * 且依赖页面自备 backdrop 采样源，跨版本行为不一致，故不采用。
 */
@Composable
fun CouiPreviewCommentContent(
    state: PageState<PagedList<VideoComments>>,
    sortType: CommentSortType,
    isAlreadyLogin: Boolean,
    reportReasons: List<ReportReason>,
    onRefresh: () -> Unit,
    onReply: (VideoComments.VideoComment, String) -> Unit,
    onReport: (VideoComments.VideoComment, ReportReason) -> Unit,
    onThumbUp: (VideoComments.VideoComment) -> Unit,
    onThumbDown: (VideoComments.VideoComment) -> Unit,
    onViewMoreReplies: (VideoComments.VideoComment) -> Unit,
    onSortChange: (CommentSortType) -> Unit,
    onComposeComment: (String) -> Unit,
    modifier: Modifier = Modifier,
    onLoadMore: () -> Unit = {},
    initialFirstVisibleItemIndex: Int = 0,
    initialFirstVisibleItemScrollOffset: Int = 0,
    onScrollChange: (Int, Int) -> Unit = { _, _ -> },
) {
    val comments = state.dataOrNull?.items?.videoComment.orEmpty()
    val sortedComments = remember(comments, sortType) { couiSortComments(comments, sortType) }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialFirstVisibleItemIndex,
        initialFirstVisibleItemScrollOffset = initialFirstVisibleItemScrollOffset,
    )
    var replyingComment by remember { mutableStateOf<VideoComments.VideoComment?>(null) }
    var reportComment by remember { mutableStateOf<VideoComments.VideoComment?>(null) }
    var selectedReasonIndex by remember { mutableIntStateOf(-1) }
    var composeVisible by rememberSaveable { mutableStateOf(false) }
    var replyText by remember { mutableStateOf(TextFieldValue("")) }
    var composeText by remember { mutableStateOf(TextFieldValue("")) }

    val loginFirstText = stringResource(R.string.login_first)
    val commentTooShortText = stringResource(R.string.comment_too_short)

    // 登录校验：未登录时互动只提示，不发起请求（对齐 HyperOS 评论区行为）
    fun requireLogin(action: () -> Unit) {
        if (isAlreadyLogin) {
            action()
        } else {
            GlobalToasts.show(loginFirstText, level = GlobalToasts.ToastLevel.WARNING)
        }
    }

    // 分批加载：滚动接近底部时续拉下一批
    LaunchedEffect(state.canLoadMore, listState) {
        if (!state.canLoadMore) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            info.totalItemsCount > 0 &&
                (info.visibleItemsInfo.lastOrNull()?.index ?: -1) >= info.totalItemsCount - 4
        }.collect { nearEnd -> if (nearEnd) onLoadMore() }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { (index, offset) -> onScrollChange(index, offset) }
    }

    BackHandler(enabled = replyingComment != null || composeVisible) {
        replyingComment = null
        replyText = TextFieldValue("")
        composeVisible = false
        composeText = TextFieldValue("")
    }

    // 检举理由：COUI 单选弹窗（单选 + 提交/取消），未选中时提交不可点
    val reportTarget = reportComment
    if (reportTarget != null && reportReasons.isNotEmpty()) {
        SingleChoiceDialog(
            visible = true,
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
                            reportReasons.getOrNull(selectedReasonIndex)?.let { reason ->
                                onReport(reportTarget, reason)
                            }
                            reportComment = null
                            selectedReasonIndex = -1
                        },
                    ),
                ),
            ),
        )
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // 排序栏：条目太少时排序没有意义，与 HyperOS 的显示条件一致（>= 3 条）
            if (sortedComments.size >= 3) {
                CouiChipRow(
                    items = CommentSortType.entries.map { couiSortLabel(it) },
                    selectedIndex = CommentSortType.entries.indexOf(sortType),
                    onSelect = { index -> onSortChange(CommentSortType.entries[index]) },
                    modifier = Modifier.padding(horizontal = CouiDimens.Space12),
                )
            }

            HanimePullToRefreshBox(
                isRefreshing = state.isPullRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                CouiPageStateHost(
                    state = state,
                    modifier = Modifier.fillMaxSize(),
                    emptyHint = stringResource(R.string.comment_not_found),
                    onRetry = onRefresh,
                ) {
                    CouiCommentList(
                        comments = sortedComments,
                        listState = listState,
                        onReply = { comment -> requireLogin { replyingComment = comment } },
                        onThumbUp = { comment -> requireLogin { onThumbUp(comment) } },
                        onThumbDown = { comment -> requireLogin { onThumbDown(comment) } },
                        onReport = { comment -> requireLogin { reportComment = comment } },
                        onViewMoreReplies = onViewMoreReplies,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = replyingComment != null || composeVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            if (replyingComment != null) {
                CommentReplyBar(
                    text = replyText,
                    onTextChange = { replyText = it },
                    onSend = {
                        val text = replyText.text.trim()
                        if (text.length < 5) {
                            GlobalToasts.show(
                                commentTooShortText,
                                level = GlobalToasts.ToastLevel.WARNING,
                            )
                        } else {
                            replyingComment?.let { onReply(it, replyText.text) }
                            replyingComment = null
                            replyText = TextFieldValue("")
                        }
                    },
                    placeholder = stringResource(R.string.comment),
                )
            } else {
                CommentReplyBar(
                    text = composeText,
                    onTextChange = { composeText = it },
                    onSend = {
                        val text = composeText.text.trim()
                        if (text.length < 5) {
                            GlobalToasts.show(
                                commentTooShortText,
                                level = GlobalToasts.ToastLevel.WARNING,
                            )
                        } else {
                            onComposeComment(text)
                            composeVisible = false
                            composeText = TextFieldValue("")
                        }
                    },
                    placeholder = stringResource(R.string.comment),
                )
            }
        }

        // 写评论入口：沿用 HyperOS 的"浮动入口 → 底部输入栏"结构，外形换成 COUI 胶囊
        AnimatedVisibility(
            visible = isAlreadyLogin && replyingComment == null && !composeVisible,
            modifier = Modifier.align(Alignment.BottomEnd).padding(CouiDimens.Space16),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            CouiWriteCommentButton(onClick = { composeVisible = true })
        }
    }
}

/** 评论列表：纯 COUI 卡片列表。 */
@Composable
private fun CouiCommentList(
    comments: List<VideoComments.VideoComment>,
    listState: LazyListState,
    onReply: (VideoComments.VideoComment) -> Unit,
    onThumbUp: (VideoComments.VideoComment) -> Unit,
    onThumbDown: (VideoComments.VideoComment) -> Unit,
    onReport: (VideoComments.VideoComment) -> Unit,
    onViewMoreReplies: (VideoComments.VideoComment) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = CouiDimens.Space12, vertical = CouiDimens.Space8),
        verticalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
        enableItemAnimation = false,
    ) {
        items(comments, key = { it.stableKey }) { comment ->
            CouiCommentCard(
                comment = comment,
                onReply = { onReply(comment) },
                onThumbUp = { onThumbUp(comment) },
                onThumbDown = { onThumbDown(comment) },
                onReport = { onReport(comment) },
                onViewMoreReplies = if (comment.hasMoreReplies) {
                    { onViewMoreReplies(comment) }
                } else {
                    null
                },
            )
        }
    }
}

/** 单条评论卡片：头像 + 作者/时间 + 检举入口 + 正文 + 赞踩/回复操作行。 */
@Composable
private fun CouiCommentCard(
    comment: VideoComments.VideoComment,
    onReply: () -> Unit,
    onThumbUp: () -> Unit,
    onThumbDown: () -> Unit,
    onReport: () -> Unit,
    onViewMoreReplies: (() -> Unit)?,
) {
    val scheme = CouiTheme.colorScheme
    CouiCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space10),
        ) {
            AsyncImage(
                model = comment.avatar,
                contentDescription = comment.username,
                modifier = Modifier.size(40.dp).clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
            Column(modifier = Modifier.weight(1f)) {
                CouiText(
                    text = comment.username,
                    kind = CouiTextKind.ItemTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                CouiText(
                    text = DisplayTextLocalizer.localizeRelativeTime(comment.date),
                    kind = CouiTextKind.GroupTitle,
                    color = scheme.onSurfaceVariant,
                )
            }
            CouiCommentAction(
                onClick = onReport,
                iconRes = R.drawable.ic_baseline_report_24,
                contentDescription = stringResource(R.string.report_reason_hint),
                tint = scheme.accent,
            )
        }
        Spacer(Modifier.height(CouiDimens.Space8))
        SelectionContainer {
            CouiText(
                text = comment.content,
                kind = CouiTextKind.ItemValue,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(CouiDimens.Space6))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CouiCommentAction(
                onClick = onThumbUp,
                iconRes = if (comment.post.likeCommentStatus) {
                    R.drawable.ic_baseline_thumb_up_alt_24
                } else {
                    R.drawable.ic_baseline_thumb_up_off_alt_24
                },
                contentDescription = null,
                label = comment.realLikesCount?.toString().orEmpty(),
            )
            CouiCommentAction(
                onClick = onThumbDown,
                iconRes = if (comment.post.unlikeCommentStatus) {
                    R.drawable.ic_baseline_thumb_down_alt_24
                } else {
                    R.drawable.ic_baseline_thumb_down_off_alt_24
                },
                contentDescription = null,
            )
            CouiCommentAction(
                onClick = onReply,
                iconRes = R.drawable.ic_baseline_reply_24,
                contentDescription = null,
                label = stringResource(R.string.reply),
            )
            if (onViewMoreReplies != null) {
                CouiCommentTextAction(
                    text = stringResource(R.string.view_more_replies, comment.replyCount ?: 0),
                    onClick = onViewMoreReplies,
                )
            }
        }
    }
}

/** 图标（可带数字/文字）操作：COUI 胶囊按压反馈 + 可指定内容色。 */
@Composable
private fun CouiCommentAction(
    onClick: () -> Unit,
    iconRes: Int,
    contentDescription: String?,
    label: String? = null,
    tint: Color = CouiTheme.colorScheme.accent,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .clip(CouiCapsuleShape)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = CouiDimens.Space10, vertical = CouiDimens.Space6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space4),
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(18.dp),
            colorFilter = ColorFilter.tint(tint),
        )
        if (!label.isNullOrEmpty()) {
            CouiText(text = label, kind = CouiTextKind.ItemValue, color = tint)
        }
    }
}

/** 纯文字操作（查看全部回复）。 */
@Composable
private fun CouiCommentTextAction(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .clip(CouiCapsuleShape)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = CouiDimens.Space10, vertical = CouiDimens.Space6),
    ) {
        CouiText(text = text, kind = CouiTextKind.ItemValue, color = CouiTheme.colorScheme.accent)
    }
}

/** 写评论浮动入口：强调色胶囊 + 回复图标。 */
@Composable
private fun CouiWriteCommentButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val scheme = CouiTheme.colorScheme
    Row(
        modifier = Modifier
            .clip(CouiShape(CouiDimens.Space20, 3f))
            .background(scheme.accent)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = CouiDimens.Space16, vertical = CouiDimens.Space10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8),
    ) {
        Image(
            painter = painterResource(R.drawable.ic_baseline_reply_24),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            colorFilter = ColorFilter.tint(scheme.onAccent),
        )
        CouiText(
            text = stringResource(R.string.comment),
            kind = CouiTextKind.ItemTitle,
            color = scheme.onAccent,
        )
    }
}

/**
 * 顶栏图标按钮：COUI 的 TopAppBarButton 需 API 34，低版本统一用同尺寸胶囊 +
 * 顶栏内容色，保证跨版本几何一致。
 */
@Composable
private fun CouiTopBarActionButton(
    imageVector: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CouiCapsuleShape)
            .couiToolbarFeedback(CouiTheme.isDark, interaction, enabled = enabled)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = rememberVectorPainter(imageVector),
            contentDescription = contentDescription,
            modifier = Modifier.size(CouiDimens.Space24),
            colorFilter = ColorFilter.tint(
                if (enabled) {
                    LocalCouiContentColor.current
                } else {
                    CouiTheme.colorScheme.onSurfaceVariant
                }
            ),
        )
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
