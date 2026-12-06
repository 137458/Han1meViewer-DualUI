// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.coui.c4

import com.yenaly.han1meviewer.logic.model.VideoComments
import com.yenaly.han1meviewer.ui.comment.screen.CommentSortType
import com.yenaly.han1meviewer.ui.coui.page.comment.couiCanShiftMonth
import com.yenaly.han1meviewer.ui.coui.page.comment.couiSortComments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** P4-C4 预览页评论区的纯函数：月份切换守卫与评论排序。 */
class CouiPreviewCommentLogicTest {

    private fun comment(
        id: String,
        date: String,
        likes: Int? = null,
        replies: Int = 0,
    ) = VideoComments.VideoComment(
        avatar = "",
        username = "user" + id,
        date = date,
        content = "content" + id,
        thumbUp = likes,
        isChildComment = false,
        hasMoreReplies = false,
        replyCount = replies,
        id = id,
        post = VideoComments.VideoComment.POST(),
    )

    private fun ids(list: List<VideoComments.VideoComment>) = list.map { it.id }

    // ---------------- 月份切换 ----------------

    @Test
    fun canShiftToAPastMonth() {
        assertTrue(couiCanShiftMonth("202512", "202512", -1))
    }

    @Test
    fun cannotShiftBeyondTheCurrentMonth() {
        // 当前已是本月：下一月被拦截
        assertFalse(couiCanShiftMonth("202512", "202512", 1))
        // 上月可以回到本月，但不能再往后一格以上
        assertFalse(couiCanShiftMonth("202511", "202512", 2))
        assertTrue(couiCanShiftMonth("202511", "202512", 1))
    }

    @Test
    fun cannotShiftWhenTargetEqualsCurrent() {
        assertFalse(couiCanShiftMonth("202510", "202512", 0))
    }

    @Test
    fun canShiftAcrossTheYearBoundary() {
        assertTrue(couiCanShiftMonth("202601", "202601", -1))
        // 上月到本月正好一年之交：+1 落在本月（允许），+2 越过本月（拦截）
        assertTrue(couiCanShiftMonth("202512", "202601", 1))
        assertFalse(couiCanShiftMonth("202512", "202601", 2))
    }

    // ---------------- 评论排序 ----------------

    private val byTime = listOf(
        comment("old", "2個月前", likes = 1, replies = 0),
        comment("new", "5分鐘前", likes = 9, replies = 3),
        comment("mid", "1天前", likes = 5, replies = 1),
    )

    @Test
    fun latestSortsByNewestFirst() {
        assertEquals(listOf("new", "mid", "old"), ids(couiSortComments(byTime, CommentSortType.LATEST)))
    }

    @Test
    fun earliestSortsByOldestFirst() {
        assertEquals(listOf("old", "mid", "new"), ids(couiSortComments(byTime, CommentSortType.EARLIEST)))
    }

    @Test
    fun mostReplySortsByReplyCountDescending() {
        assertEquals(listOf("new", "mid", "old"), ids(couiSortComments(byTime, CommentSortType.MOST_REPLY)))
    }

    @Test
    fun mostLikesSortsByLikeCountDescending() {
        assertEquals(listOf("new", "mid", "old"), ids(couiSortComments(byTime, CommentSortType.MOST_LIKES)))
    }

    @Test
    fun mostDislikesSortsByLikeCountAscending() {
        assertEquals(listOf("old", "mid", "new"), ids(couiSortComments(byTime, CommentSortType.MOST_DISLIKES)))
    }

    @Test
    fun unknownLikeCountKeepsItsOwnOrderRule() {
        val list = listOf(
            comment("hidden", "1天前", likes = null),
            comment("low", "1天前", likes = 2),
            comment("high", "1天前", likes = 7),
        )
        // 登录前拿不到点赞数：升序时 null 在前，降序时 null 在后，不抛异常
        assertEquals(
            listOf("hidden", "low", "high"),
            ids(couiSortComments(list, CommentSortType.MOST_DISLIKES)),
        )
        assertEquals(
            listOf("high", "low", "hidden"),
            ids(couiSortComments(list, CommentSortType.MOST_LIKES)),
        )
    }
}
