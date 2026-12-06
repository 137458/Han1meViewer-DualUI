// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.comment.viewmodel

import com.yenaly.han1meviewer.logic.model.VideoComments

/**
 * 子评论按需展开的纯逻辑。
 *
 * 列表里只渲染「查看 N 則回覆」入口，点了才请求回覆列表，所以这里只负责：入口该不该出现、
 * 回覆成功后父评论的计数怎么变。
 */
object ChildCommentExpansion {

    /**
     * 是否显示「查看回覆」入口。
     *
     * 站内的 load-replies-btn 只在回覆未展开时出现，但解析偶尔拿不到该节点；
     * 只要回覆计数大于 0 也要给出入口，否则这些回覆在界面上没有入口。
     */
    fun canExpand(comment: VideoComments.VideoComment): Boolean =
        comment.hasMoreReplies || (comment.replyCount ?: 0) > 0

    /** 回覆成功后父评论的计数与标记：回覆数 +1 并标记还有回覆（新回覆追加在子列表末尾）。 */
    fun withNewReply(comment: VideoComments.VideoComment): VideoComments.VideoComment =
        comment.copy(
            hasMoreReplies = true,
            replyCount = (comment.replyCount ?: 0) + 1,
        )

    /**
     * 回覆的身份：回覆没有 comment-id，且同一父评论下所有回覆的 replyTargetIdOrNull 相同，
     * 所以只能用「作者 + 日期 + 内容」区分，避免把兄弟回覆当成同一条。
     */
    fun replyIdentity(reply: VideoComments.VideoComment): String =
        "${reply.username}|${reply.date}|${reply.content}"

    /** 追加一则回覆；同一则回覆重复到达（重试、重复点击）时不重复插入，保证反复展开幂等。 */
    fun appendReply(
        existing: List<VideoComments.VideoComment>,
        reply: VideoComments.VideoComment,
    ): List<VideoComments.VideoComment> {
        val identity = replyIdentity(reply)
        if (existing.any { replyIdentity(it) == identity }) return existing
        return existing + reply
    }

    /** 定位被回覆的父评论并累加计数；父评论不在当前列表时原样返回。 */
    fun markParentAfterReply(
        comments: List<VideoComments.VideoComment>,
        parentCommentId: String,
    ): List<VideoComments.VideoComment> = comments.map { comment ->
        if (comment.replyTargetIdOrNull == parentCommentId) withNewReply(comment) else comment
    }
}
