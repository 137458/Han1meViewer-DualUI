package com.yenaly.han1meviewer.ui.comment.screen

import com.yenaly.han1meviewer.logic.model.VideoComments
import com.yenaly.han1meviewer.util.text.parseTimeStrToMinutes
import com.yenaly.han1meviewer.util.text.safeSortedBy

/**
 * 评论排序：排序键与排序面板的文案必须一一对应。
 *
 * 独立成文件是为了让排序键能被 JVM 单测覆盖（CommentScreen 本身是 @Composable，测不了纯排序）。
 */
internal fun sortComments(
    list: List<VideoComments.VideoComment>,
    type: CommentSortType,
): List<VideoComments.VideoComment> = when (type) {
    CommentSortType.LATEST -> list.safeSortedBy(
        { parseTimeStrToMinutes(it.date) },
        descending = false
    )

    CommentSortType.EARLIEST -> list.safeSortedBy(
        { parseTimeStrToMinutes(it.date) },
        descending = true
    )

    CommentSortType.MOST_REPLY -> list.safeSortedBy({ it.replyCount ?: 0 }, descending = true)
    CommentSortType.MOST_LIKES -> list.safeSortedBy({ it.realLikesCount ?: 0 }, descending = true)
    // 数据模型里没有踩数（只有 unlikeCommentStatus），这条只能按赞数升序 = 最少赞。
    CommentSortType.MOST_DISLIKES -> list.safeSortedBy(
        { it.realLikesCount ?: 0 },
        descending = false
    )
}
