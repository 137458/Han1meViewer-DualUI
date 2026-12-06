// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.comment.viewmodel

import com.yenaly.han1meviewer.logic.model.VideoComments

/** 一页评论并入既有列表后的结果：累积列表与本次真正新增的条数。 */
data class CommentPageMerge(
    val comments: List<VideoComments.VideoComment>,
    val addedCount: Int,
)

/**
 * 评论分页的纯逻辑：游标推进、按 key 去重累积、结束态判定。
 *
 * 站点 2025-11 改版后评论分批返回（每批 100 条），响应尾部带 has_more 与 next_offset：
 * 游标由服务端给，页码只是本地计数的展示值，所以结束态必须同时看 has_more、本批新增与游标。
 */
object CommentPagingModel {

    /** 去重 key：与评论列表项的 key（stableKey）同源，避免累积出两个 key 相同的条目。 */
    fun commentKey(comment: VideoComments.VideoComment): Any? = comment.stableKey

    /** 把一批评论并入既有列表：保留既有顺序，丢弃重复 key，null key 的条目直接保留。 */
    fun mergePages(
        existing: List<VideoComments.VideoComment>,
        incoming: List<VideoComments.VideoComment>,
        key: (VideoComments.VideoComment) -> Any? = { it.stableKey },
    ): CommentPageMerge {
        val seen = existing.mapNotNull(key).toHashSet()
        val added = incoming.filter { item -> key(item)?.let { seen.add(it) } != false }
        return CommentPageMerge(existing + added, added.size)
    }

    /** 用累积后的列表重建载荷，保留服务端给的 csrfToken、当前用户与分页字段。 */
    fun wrapPayload(
        accumulated: List<VideoComments.VideoComment>,
        incoming: VideoComments,
    ): VideoComments = VideoComments(
        videoComment = accumulated.toMutableList(),
        currentUserId = incoming.currentUserId,
        csrfToken = incoming.csrfToken,
        hasMoreComments = incoming.hasMoreComments,
        nextCommentOffset = incoming.nextCommentOffset,
    )

    /**
     * 是否还能拉下一批：站内说还有 + 本批确有新评论 + 拿得到游标。
     *
     * 三个条件缺一不可：整批都是重复条目（added=false）时继续拉会无限循环；
     * 有 has_more 却没有 next_offset 时界面会显示一个永远点不出结果的「载入更多」。
     */
    fun hasNextPage(page: VideoComments, addedAny: Boolean): Boolean =
        page.hasMoreComments && addedAny && page.nextCommentOffset != null

    /** 下一批要用的游标；站内已经没有更多、或没有载荷时返回 null。 */
    fun cursorOf(page: VideoComments?): Int? =
        page?.takeIf { it.hasMoreComments }?.nextCommentOffset

    /** 新发表的评论插到列表顶部，已在列表里的同一条评论不重复插入。 */
    fun insertNewFirst(
        existing: List<VideoComments.VideoComment>,
        newComment: VideoComments.VideoComment,
        key: (VideoComments.VideoComment) -> Any? = { it.stableKey },
    ): List<VideoComments.VideoComment> {
        val newKey = key(newComment)
        if (newKey != null && existing.any { key(it) == newKey }) return existing
        return listOf(newComment) + existing
    }
}
