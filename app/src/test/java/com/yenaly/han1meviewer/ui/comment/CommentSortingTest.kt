package com.yenaly.han1meviewer.ui.comment

import com.yenaly.han1meviewer.logic.model.VideoComments
import com.yenaly.han1meviewer.ui.comment.screen.CommentSortType
import com.yenaly.han1meviewer.ui.comment.screen.sortComments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 评论排序键与面板文案的一致性（T-e-06）。
 *
 * MOST_DISLIKES 实际按赞数升序排列，面板文案因此是「最少赞」；数据分两类：
 * 常规（赞数/回复数/日期各不相同）与边界（赞数缺失、全为 0、空列表）。
 */
class CommentSortingTest {

    private fun comment(
        content: String,
        thumbUp: Int? = null,
        replyCount: Int? = 0,
        date: String = "1天前",
    ) = VideoComments.VideoComment(
        avatar = "avatar",
        username = "someone",
        date = date,
        content = content,
        thumbUp = thumbUp,
        isChildComment = false,
        replyCount = replyCount,
        post = VideoComments.VideoComment.POST(),
    )

    private fun contents(list: List<VideoComments.VideoComment>) = list.map { it.content }

    // 常规：三条评论的赞数/回复数/时间各不相同
    @Test
    fun `sort keys follow the sheet labels`() {
        val list = listOf(
            comment("likes-3", thumbUp = 3, replyCount = 5, date = "3小時前"),
            comment("likes-10", thumbUp = 10, replyCount = 1, date = "1分鐘前"),
            comment("likes-7", thumbUp = 7, replyCount = 2, date = "2天前"),
        )

        assertEquals(listOf("likes-10", "likes-7", "likes-3"), contents(sortComments(list, CommentSortType.MOST_LIKES)))
        // 「最少赞」= 赞数升序，与「最多赞」正好相反
        assertEquals(listOf("likes-3", "likes-7", "likes-10"), contents(sortComments(list, CommentSortType.MOST_DISLIKES)))
        assertEquals(listOf("likes-3", "likes-7", "likes-10"), contents(sortComments(list, CommentSortType.MOST_REPLY)))
        assertEquals(listOf("likes-10", "likes-3", "likes-7"), contents(sortComments(list, CommentSortType.LATEST)))
        assertEquals(listOf("likes-7", "likes-3", "likes-10"), contents(sortComments(list, CommentSortType.EARLIEST)))
    }

    // 边界：赞数缺失（未登录拿不到 thumbUp）按 0 处理，稳定排序保留原序
    @Test
    fun `missing like counts sort as zero and keep the original order`() {
        val list = listOf(
            comment("null-a", thumbUp = null),
            comment("null-b", thumbUp = null),
            comment("one", thumbUp = 1),
        )

        assertEquals(listOf("null-a", "null-b", "one"), contents(sortComments(list, CommentSortType.MOST_DISLIKES)))
        assertEquals(listOf("one", "null-a", "null-b"), contents(sortComments(list, CommentSortType.MOST_LIKES)))
    }

    // 边界：空列表对任何排序方式都不应抛错，结果仍是空
    @Test
    fun `empty list survives every sort type`() {
        CommentSortType.entries.forEach { type ->
            assertTrue(sortComments(emptyList(), type).isEmpty())
        }
    }
}
