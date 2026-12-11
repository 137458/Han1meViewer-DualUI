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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.SingleChoiceDialog
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.ReportReason
import com.yenaly.han1meviewer.logic.model.VideoComments
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.logic.state.PagedList
import com.yenaly.han1meviewer.logic.state.canLoadMore
import com.yenaly.han1meviewer.logic.state.dataOrNull
import com.yenaly.han1meviewer.logic.state.isPullRefreshing
import com.yenaly.han1meviewer.ui.comment.screen.CommentSortType
import com.yenaly.han1meviewer.ui.coui.component.CouiCommentReplyBar
import com.yenaly.han1meviewer.ui.component.feedback.GlobalToasts
import com.yenaly.han1meviewer.ui.component.list.HanimePullToRefreshBox
import com.yenaly.han1meviewer.ui.component.list.lazy.LazyColumn
import com.yenaly.han1meviewer.ui.coui.component.CouiCard
import com.yenaly.han1meviewer.ui.coui.component.CouiChipRow
import com.yenaly.han1meviewer.ui.coui.component.CouiDimens
import com.yenaly.han1meviewer.ui.coui.component.CouiPageStateHost
import com.yenaly.han1meviewer.ui.main.LocalNavigationSuiteBottomInset
import com.yenaly.han1meviewer.util.text.DisplayTextLocalizer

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
    contentPadding: PaddingValues = PaddingValues(),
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

    Box(modifier.fillMaxSize()) {
        // 固定头（排序栏）占住顶栏下缘，评论列表自身承接全部让位：
        // 顶部留白由排序栏吃掉，底部导航栏与浮层底栏占位折进列表 contentPadding。
        Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
            // 排序栏：条目太少时排序没有意义，与 HyperOS 的显示条件一致（>= 3 条）
            if (sortedComments.size >= 3) {
                CouiChipRow(
                    items = CommentSortType.entries.map { couiSortLabel(it) },
                    selectedIndex = CommentSortType.entries.indexOf(sortType),
                    onSelect = { index -> onSortChange(CommentSortType.entries[index]) },
                    modifier = Modifier.padding(horizontal = CouiDimens.PageHorizontalMargin),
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
                        contentPadding = PaddingValues(
                            start = CouiDimens.PageHorizontalMargin,
                            end = CouiDimens.PageHorizontalMargin,
                            top = CouiDimens.Space12,
                            bottom = CouiDimens.PageBottomPadding +
                                contentPadding.calculateBottomPadding() +
                                LocalNavigationSuiteBottomInset.current,
                        ),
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
            // 正文不再整体让出导航栏，浮在底部的输入条要自己抬到导航栏之上。
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding()),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            if (replyingComment != null) {
                CouiCommentReplyBar(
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
                CouiCommentReplyBar(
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
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = CouiDimens.Space16,
                    bottom = CouiDimens.Space16 + contentPadding.calculateBottomPadding(),
                ),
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
    contentPadding: PaddingValues,
    onReply: (VideoComments.VideoComment) -> Unit,
    onThumbUp: (VideoComments.VideoComment) -> Unit,
    onThumbDown: (VideoComments.VideoComment) -> Unit,
    onReport: (VideoComments.VideoComment) -> Unit,
    onViewMoreReplies: (VideoComments.VideoComment) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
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
internal fun CouiCommentCard(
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
                modifier = Modifier.size(CouiDimens.Space40).clip(CircleShape),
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
                // 只有点赞数时读屏只会念出数字，补上动作名
                contentDescription = stringResource(R.string.like),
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
            .defaultMinSize(
                minWidth = CouiDimens.MinTouchTarget,
                minHeight = CouiDimens.MinTouchTarget,
            )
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
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space4, Alignment.CenterHorizontally),
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(CouiDimens.Space18),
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
            .defaultMinSize(
                minWidth = CouiDimens.MinTouchTarget,
                minHeight = CouiDimens.MinTouchTarget,
            )
            .clip(CouiCapsuleShape)
            .couiButtonFeedback(CouiTheme.isDark, interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = CouiDimens.Space10, vertical = CouiDimens.Space6),
        contentAlignment = Alignment.Center,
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
            .defaultMinSize(
                minWidth = CouiDimens.MinTouchTarget,
                minHeight = CouiDimens.MinTouchTarget,
            )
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
        horizontalArrangement = Arrangement.spacedBy(CouiDimens.Space8, Alignment.CenterHorizontally),
    ) {
        Image(
            painter = painterResource(R.drawable.ic_baseline_reply_24),
            contentDescription = null,
            modifier = Modifier.size(CouiDimens.Space18),
            colorFilter = ColorFilter.tint(scheme.onAccent),
        )
        CouiText(
            text = stringResource(R.string.comment),
            kind = CouiTextKind.ItemTitle,
            color = scheme.onAccent,
        )
    }
}
