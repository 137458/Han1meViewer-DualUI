package com.yenaly.han1meviewer.ui.component.video

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.model.VideoComments
import com.yenaly.han1meviewer.ui.component.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.skin.currentSkinShapes
import com.yenaly.han1meviewer.ui.theme.HanimeTypeScale
import com.yenaly.han1meviewer.util.text.DisplayTextLocalizer
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import com.yenaly.han1meviewer.ui.component.button.HanimeIconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** 评论卡片内边距，与原 Column 的 12dp 内边距一致。 */
private val VideoCommentCardInsideMargin = PaddingValues(12.dp)

/** 评论操作按钮内边距：Material 3 TextButton 的 contentPadding（水平 12dp / 垂直 8dp）。 */
private val CommentActionInsideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp)

/**
 * 评论操作按钮。
 *
 * 用 Miuix [Button] 复刻 Material 3 TextButton 的几何与取色：Miuix 的
 * [ButtonDefaults.MinWidth] / [ButtonDefaults.MinHeight]（58dp / 40dp）与 M3 一致，
 * 所以只把内边距换成 M3 TextButton 的 12dp / 8dp，容器透明、内容色取主题主色，
 * 等价于原来的 textButtonColors(contentColor = primary)。
 *
 * Miuix [Button] 只向下提供 LocalContentColor、不提供 LocalTextStyle，
 * 因此按钮内文字必须显式传 M3 labelLarge（14/20/0.1sp/Medium）的度量。
 */
@Composable
private fun CommentActionButton(
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        // M3 TextButton 是胶囊形状；透明容器下圆角只影响按压涟漪的裁剪范围
        cornerRadius = 20.dp,
        colors = ButtonDefaults.buttonColors(
            color = Color.Transparent,
            disabledColor = Color.Transparent,
            contentColor = MiuixTheme.colorScheme.primary,
            disabledContentColor = MiuixTheme.colorScheme.disabledOnSurface,
        ),
        insideMargin = CommentActionInsideMargin,
        content = content,
    )
}

/**
 * 视频评论卡片组件。
 *
 * 展示单条评论，支持回复、点赞、点踩、举报等操作，
 * 可选的更多回复入口。
 *
 * 载体为 Miuix [Card]（含报告图标按钮 [IconButton]）；文字用显式度量复刻原 Material 3
 * Typography（titleSmall / bodySmall / bodyMedium / labelLarge），以免破坏行数与卡片高度，
 * 取色统一走 [MiuixTheme] 色板。
 * 卡片整体原来就带一对空点击回调，用于吃掉事件、避免列表项被误触，这里用
 * 无副作用的 onClick/onLongPress 保留同一语义。
 *
 * @param modifier 修饰符
 * @param comment 评论数据
 * @param onReply 回复回调
 * @param onThumbUp 点赞回调
 * @param onThumbDown 点踩回调
 * @param onReport 举报回调
 * @param onViewMoreReplies 查看更多回复回调，为 null 时不显示入口
 */
@Composable
fun VideoCommentCard(
    modifier: Modifier = Modifier,
    comment: VideoComments.VideoComment,
    onReply: () -> Unit,
    onThumbUp: () -> Unit,
    onThumbDown: () -> Unit,
    onReport: () -> Unit,
    onViewMoreReplies: (() -> Unit)? = null,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = currentSkinShapes().cardCorner,
        insideMargin = VideoCommentCardInsideMargin,
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = {},
        onLongPress = {},
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AsyncImage(
                    model = comment.avatar,
                    contentDescription = comment.username,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = comment.username,
                        fontSize = HanimeTypeScale.LabelLarge.fontSize,
                        lineHeight = HanimeTypeScale.LabelLarge.lineHeight,
                        letterSpacing = HanimeTypeScale.LabelLarge.letterSpacing,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MiuixTheme.colorScheme.onSurfaceContainer,
                    )
                    Text(
                        text = DisplayTextLocalizer.localizeRelativeTime(comment.date),
                        fontSize = HanimeTypeScale.BodySmall.fontSize,
                        lineHeight = HanimeTypeScale.BodySmall.lineHeight,
                        letterSpacing = HanimeTypeScale.BodySmall.letterSpacing,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                HanimeIconButton(onClick = onReport, modifier = Modifier.size(48.dp)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_report_24),
                        contentDescription = stringResource(R.string.report_reason_hint),
                        tint = MiuixTheme.colorScheme.primary
                    )
                }
            }
            SelectionContainer {
                Text(
                    text = comment.content,
                    fontSize = HanimeTypeScale.BodyMedium.fontSize,
                    lineHeight = HanimeTypeScale.BodyMedium.lineHeight,
                    letterSpacing = HanimeTypeScale.BodyMedium.letterSpacing,
                    color = MiuixTheme.colorScheme.onSurfaceContainer,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CommentActionButton(onClick = onThumbUp) {
                    Icon(
                        painter = painterResource(
                            if (comment.post.likeCommentStatus) {
                                R.drawable.ic_baseline_thumb_up_alt_24
                            } else {
                                R.drawable.ic_baseline_thumb_up_off_alt_24
                            }
                        ),
                        contentDescription = stringResource(R.string.like),
                    )
                    Text(
                        text = comment.realLikesCount?.toString().orEmpty(),
                        fontSize = HanimeTypeScale.LabelLarge.fontSize,
                        lineHeight = HanimeTypeScale.LabelLarge.lineHeight,
                        letterSpacing = HanimeTypeScale.LabelLarge.letterSpacing,
                        fontWeight = FontWeight.Medium,
                    )
                }

                CommentActionButton(onClick = onThumbDown) {
                    Icon(
                        painter = painterResource(
                            if (comment.post.unlikeCommentStatus) {
                                R.drawable.ic_baseline_thumb_down_alt_24
                            } else {
                                R.drawable.ic_baseline_thumb_down_off_alt_24
                            }
                        ),
                        contentDescription = stringResource(R.string.dislike),
                    )
                }

                CommentActionButton(onClick = onReply) {
                    Icon(
                        painter = painterResource(R.drawable.ic_baseline_reply_24),
                        contentDescription = null,
                    )
                    Text(
                        text = stringResource(R.string.reply),
                        fontSize = HanimeTypeScale.LabelLarge.fontSize,
                        lineHeight = HanimeTypeScale.LabelLarge.lineHeight,
                        letterSpacing = HanimeTypeScale.LabelLarge.letterSpacing,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            if (comment.hasMoreReplies && onViewMoreReplies != null) {
                CommentActionButton(onClick = onViewMoreReplies) {
                    Text(
                        text = stringResource(R.string.view_more_replies, comment.replyCount ?: 0),
                        fontSize = HanimeTypeScale.LabelLarge.fontSize,
                        lineHeight = HanimeTypeScale.LabelLarge.lineHeight,
                        letterSpacing = HanimeTypeScale.LabelLarge.letterSpacing,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun VideoCommentCardPreview() {
    val fakeComment = VideoComments.VideoComment(
        avatar = "https://picsum.photos/64/64",
        username = "preview_user",
        date = "2小時前",
        content = "這是一條用於預覽的評論內容，用來確認 Compose 卡片樣式是否接近原版 item_video_comment.xml。",
        thumbUp = 12,
        isChildComment = false,
        hasMoreReplies = true,
        replyCount = 3,
        id = "1",
        post = VideoComments.VideoComment.POST(
            foreignId = "1",
            likeCommentStatus = false,
            unlikeCommentStatus = false,
        ),
        reportableId = "1",
        reportableType = "comment",
    )
    ComponentPreview {
        VideoCommentCard(
            comment = fakeComment,
            onReply = {},
            onThumbUp = {},
            onThumbDown = {},
            onReport = {},
            onViewMoreReplies = {},
        )
    }
}
