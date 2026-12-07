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
     * 回复的身份：直接复用 [VideoComments.VideoComment.identityBase]，与 `stableKey` 保持同一口径。
     * 无 ID 子评论在同父评论下会按作者 + 日期 + 内容指纹区分，避免把兄弟回复误判为同一条。
     */
    fun replyIdentity(reply: VideoComments.VideoComment): String = reply.identityBase

    /**
     * 为无 ID 子评论分配稳定序号后缀，避免同作者同分钟同内容回复在 LazyColumn 中触发 duplicate key 崩溃。
     */
    fun withStableSequences(
        replies: List<VideoComments.VideoComment>,
    ): List<VideoComments.VideoComment> {
        val seenCounts = mutableMapOf<String, Int>()
        return replies.map { reply ->
            if (!reply.isChildComment || reply.uniqueIdOrNull != null) {
                reply
            } else {
                val base = replyIdentity(reply)
                val seq = seenCounts.getOrDefault(base, 0)
                seenCounts[base] = seq + 1
                if (reply.replySequence == seq) reply else reply.copy(replySequence = seq)
            }
        }
    }

    /** 追加一则回复；同一则回复重复到达（重试、重复点击）时不重复插入，保证反复展开幂等。 */
    fun appendReply(
        existing: List<VideoComments.VideoComment>,
        reply: VideoComments.VideoComment,
    ): List<VideoComments.VideoComment> {
        val identity = replyIdentity(reply)
        if (existing.any { replyIdentity(it) == identity }) return existing
        val indexedReply = if (
            reply.isChildComment &&
            reply.uniqueIdOrNull == null &&
            reply.replySequence == null
        ) {
            val nextSeq = existing.count { replyIdentity(it) == identity }
            reply.copy(replySequence = nextSeq)
        } else {
            reply
        }
        return existing + indexedReply
    }

    /** 定位被回覆的父评论并累加计数；父评论不在当前列表时原样返回。 */
    fun markParentAfterReply(
        comments: List<VideoComments.VideoComment>,
        parentCommentId: String,
    ): List<VideoComments.VideoComment> = comments.map { comment ->
        if (comment.replyTargetIdOrNull == parentCommentId) withNewReply(comment) else comment
    }
}
