// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.paging

import com.yenaly.han1meviewer.logic.model.VideoComments
import com.yenaly.han1meviewer.ui.comment.viewmodel.ChildCommentExpansion
import com.yenaly.han1meviewer.ui.comment.viewmodel.CommentPagingModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 评论分页与子评论按需展开的行为测试。
 *
 * 数据分两类：常规（带 id、正序加载）与边界（未登录 id 为空、整批重复、游标缺失、父评论不在列表）。
 */
class CommentPagingModelTest {

    private fun comment(
        content: String,
        id: String? = null,
        foreignId: String? = null,
        replyCount: Int? = 0,
        hasMoreReplies: Boolean = false,
    ) = VideoComments.VideoComment(
        avatar = "avatar",
        username = "someone",
        date = "2026-01-01",
        content = content,
        isChildComment = false,
        hasMoreReplies = hasMoreReplies,
        replyCount = replyCount,
        id = id,
        post = VideoComments.VideoComment.POST(foreignId = foreignId),
    )

    private fun reply(content: String) = VideoComments.VideoComment(
        avatar = "avatar",
        username = "replier",
        date = "2026-01-02",
        content = content,
        isChildComment = true,
        id = null,
        post = VideoComments.VideoComment.POST(foreignId = "parent-1"),
    )

    @Test
    fun `mergePages dedupes by list key while keeping order and counts added`() {
        val first = comment("first", id = "c1")
        val second = comment("second", id = "c2")
        val third = comment("third", id = "c3")

        val merged = CommentPagingModel.mergePages(
            existing = listOf(first, second),
            incoming = listOf(second, third),
            key = { it.id },
        )

        assertEquals(listOf("c1", "c2", "c3"), merged.comments.map { it.id })
        assertEquals(1, merged.addedCount)
    }

    @Test
    fun `mergePages keeps anonymous comments with different content apart`() {
        val merged = CommentPagingModel.mergePages(
            existing = listOf(comment("alpha", id = null)),
            incoming = listOf(comment("beta", id = null)),
            key = CommentPagingModel::commentKey,
        )

        assertEquals(listOf("alpha", "beta"), merged.comments.map { it.content })
        assertEquals(1, merged.addedCount)
    }

    @Test
    fun `mergePages collapses the same anonymous comment repeated across pages`() {
        val merged = CommentPagingModel.mergePages(
            existing = listOf(comment("same", id = null)),
            incoming = listOf(comment("same", id = null)),
            key = CommentPagingModel::commentKey,
        )

        assertEquals(1, merged.comments.size)
        assertEquals(0, merged.addedCount)
    }

    @Test
    fun `hasNextPage requires has_more, new items and a usable cursor`() {
        val cursorPage = VideoComments(
            mutableListOf(comment("a", id = "c1")),
            hasMoreComments = true,
            nextCommentOffset = 200,
        )
        assertTrue(CommentPagingModel.hasNextPage(cursorPage, addedAny = true))

        val cursorLostPage = VideoComments(
            mutableListOf(comment("a", id = "c1")),
            hasMoreComments = true,
            nextCommentOffset = null,
        )
        assertFalse(
            "has_more 为真但拿不到游标时不能再报还有下一页，否则界面会卡在无法触发的载入更多",
            CommentPagingModel.hasNextPage(cursorLostPage, addedAny = true),
        )

        val lastPage = VideoComments(
            mutableListOf(comment("a", id = "c1")),
            hasMoreComments = false,
            nextCommentOffset = 200,
        )
        assertFalse(CommentPagingModel.hasNextPage(lastPage, addedAny = true))

        val duplicatedPage = VideoComments(
            mutableListOf(comment("a", id = "c1")),
            hasMoreComments = true,
            nextCommentOffset = 200,
        )
        assertFalse(CommentPagingModel.hasNextPage(duplicatedPage, addedAny = false))
    }

    @Test
    fun `cursorOf drops the cursor once the server says there is no more`() {
        assertEquals(
            Integer.valueOf(300),
            CommentPagingModel.cursorOf(
                VideoComments(
                    mutableListOf(comment("a", id = "c1")),
                    hasMoreComments = true,
                    nextCommentOffset = 300,
                ),
            ),
        )
        assertNull(
            CommentPagingModel.cursorOf(
                VideoComments(
                    mutableListOf(comment("a", id = "c1")),
                    hasMoreComments = false,
                    nextCommentOffset = 300,
                ),
            ),
        )
        assertNull(CommentPagingModel.cursorOf(null))
    }

    @Test
    fun `wrapPayload keeps server side fields and the accumulated order`() {
        val accumulated = listOf(comment("a", id = "c1"), comment("b", id = "c2"))
        val payload = CommentPagingModel.wrapPayload(
            accumulated,
            VideoComments(
                mutableListOf(comment("b", id = "c2")),
                currentUserId = "u1",
                csrfToken = "token",
                hasMoreComments = true,
                nextCommentOffset = 400,
            ),
        )

        assertEquals(listOf("c1", "c2"), payload.videoComment.map { it.id })
        assertEquals("u1", payload.currentUserId)
        assertEquals("token", payload.csrfToken)
        assertTrue(payload.hasMoreComments)
        assertEquals(Integer.valueOf(400), payload.nextCommentOffset)
    }

    @Test
    fun `insertNewFirst skips a comment that is already in the list`() {
        val existing = listOf(comment("same", id = null), comment("other", id = null))
        val duplicate = comment("same", id = null)

        val afterDuplicate = CommentPagingModel.insertNewFirst(
            existing, duplicate, key = CommentPagingModel::commentKey,
        )
        assertEquals(2, afterDuplicate.size)
        assertEquals(listOf("same", "other"), afterDuplicate.map { it.content })

        val fresh = comment("brand-new", id = null)
        val afterFresh = CommentPagingModel.insertNewFirst(
            existing, fresh, key = CommentPagingModel::commentKey,
        )
        assertEquals(3, afterFresh.size)
        assertSame(fresh, afterFresh.first())
    }

    @Test
    fun `canExpand shows the entry when replies are already known`() {
        assertTrue(ChildCommentExpansion.canExpand(comment("a", replyCount = 3)))
        assertTrue(
            ChildCommentExpansion.canExpand(comment("a", replyCount = null, hasMoreReplies = true)),
        )
        assertFalse(
            ChildCommentExpansion.canExpand(comment("a", replyCount = 0, hasMoreReplies = false)),
        )
    }

    @Test
    fun `withNewReply increments the counter and keeps other fields`() {
        val withoutCount = ChildCommentExpansion.withNewReply(comment("a", replyCount = null))
        assertEquals(Integer.valueOf(1), withoutCount.replyCount)
        assertTrue(withoutCount.hasMoreReplies)
        assertEquals("a", withoutCount.content)

        val withCount = ChildCommentExpansion.withNewReply(comment("b", replyCount = 4))
        assertEquals(Integer.valueOf(5), withCount.replyCount)
    }

    @Test
    fun `appendReply is idempotent for the same reply and keeps siblings apart`() {
        val first = reply("first reply")
        val sibling = reply("sibling reply")
        val existing = listOf(first, sibling)

        // 同一则回覆重复到达（重试 / 重复点击）不重复插入
        assertEquals(existing, ChildCommentExpansion.appendReply(existing, reply("first reply")))

        // 兄弟回覆的 replyTargetIdOrNull 相同，仍然必须各自保留
        assertEquals(listOf("first reply", "sibling reply"), existing.map { it.content })

        val appended = ChildCommentExpansion.appendReply(existing, reply("third reply"))
        assertEquals(listOf("first reply", "sibling reply", "third reply"), appended.map { it.content })

        assertEquals(1, ChildCommentExpansion.appendReply(emptyList(), first).size)
    }

    @Test
    fun `markParentAfterReply only bumps the matched parent`() {
        val parent = comment("parent", id = "10", replyCount = 2)
        val sibling = comment("sibling", id = "11", replyCount = 7)

        val updated = ChildCommentExpansion.markParentAfterReply(listOf(parent, sibling), "10")

        assertEquals(Integer.valueOf(3), updated[0].replyCount)
        assertTrue(updated[0].hasMoreReplies)
        assertEquals(Integer.valueOf(7), updated[1].replyCount)
        assertFalse(updated[1].hasMoreReplies)

        val untouched = ChildCommentExpansion.markParentAfterReply(listOf(parent, sibling), "99")
        assertEquals(listOf(parent, sibling), untouched)
    }

    @Test
    fun `child comments sharing parent foreignId keep distinct stableKeys and sequences`() {
        val first = reply("first reply")
        val sibling = reply("sibling reply")
        assertTrue(first.stableKey != sibling.stableKey)
        assertEquals(first.identityBase, ChildCommentExpansion.replyIdentity(first))

        // 同作者、同分钟、同内容的无 ID 子评论经 withStableSequences 后获得唯一序号后缀
        val duplicateReplies = listOf(reply("+1"), reply("+1"))
        val sequenced = ChildCommentExpansion.withStableSequences(duplicateReplies)
        assertEquals(2, sequenced.map { it.stableKey }.distinct().size)
        assertEquals(Integer.valueOf(0), sequenced[0].replySequence)
        assertEquals(Integer.valueOf(1), sequenced[1].replySequence)
    }
}
