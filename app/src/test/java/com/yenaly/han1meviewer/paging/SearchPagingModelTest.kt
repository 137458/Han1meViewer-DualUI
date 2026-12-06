// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.paging

import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.model.HanimeSearchResult
import com.yenaly.han1meviewer.ui.search.model.SearchPagingModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 搜索结果分页的行为测试：跨页去重、载入更多的结束态、已观看标记。
 */
class SearchPagingModelTest {

    private fun video(code: String) = HanimeInfo(
        title = "title-$code",
        coverUrl = "cover-$code",
        videoCode = code,
        itemType = HanimeInfo.NORMAL,
    )

    @Test
    fun `mergePages drops the video repeated on the next page and keeps order`() {
        val merged = SearchPagingModel.mergePages(
            existing = listOf(video("a"), video("b")),
            incoming = listOf(video("b"), video("c")),
        )

        assertEquals(listOf("a", "b", "c"), merged.items.map { it.videoCode })
        assertEquals(1, merged.addedCount)
    }

    @Test
    fun `mergePages also dedupes duplicates inside one incoming page`() {
        val merged = SearchPagingModel.mergePages(
            existing = listOf(video("a")),
            incoming = listOf(video("c"), video("c")),
        )

        assertEquals(listOf("a", "c"), merged.items.map { it.videoCode })
        assertEquals(1, merged.addedCount)
    }

    @Test
    fun `mergeByKey keeps items whose key is null`() {
        val (items, added) = SearchPagingModel.mergeByKey(
            existing = listOf("keep", "dup"),
            incoming = listOf("dup", "keep"),
            key = { if (it == "keep") null else it },
        )

        assertEquals(listOf("keep", "dup", "keep"), items)
        assertEquals(1, added)
    }

    @Test
    fun `hasNextPage stops when the server reports a single page`() {
        assertTrue(SearchPagingModel.hasNextPage(totalPages = 3, addedAny = true))
        assertFalse(
            "总页数为 1 时不该再报还有下一页，否则会多打一次空请求",
            SearchPagingModel.hasNextPage(totalPages = 1, addedAny = true),
        )
        assertFalse(SearchPagingModel.hasNextPage(totalPages = 1, addedAny = false))
        assertTrue(
            "总页数未知（0）时按本页是否有新增判断",
            SearchPagingModel.hasNextPage(totalPages = 0, addedAny = true),
        )
    }

    @Test
    fun `wrapPayload keeps the accumulated list and the server page count`() {
        val accumulated = listOf(video("a"), video("b"))
        val payload = SearchPagingModel.wrapPayload(
            accumulated,
            HanimeSearchResult(listOf(video("b")), totalPages = 7),
        )

        assertEquals(listOf("a", "b"), payload.list.map { it.videoCode })
        assertEquals(7, payload.totalPages)
    }

    @Test
    fun `withWatchedFlags marks only watched videos`() {
        val marked = SearchPagingModel.withWatchedFlags(
            listOf(video("a"), video("b")),
            watchedCodes = setOf("a"),
        )

        assertEquals(listOf(true, false), marked.map { it.watched })

        val noneWatched = SearchPagingModel.withWatchedFlags(
            listOf(video("a"), video("b")),
            watchedCodes = emptySet(),
        )
        assertEquals(listOf(false, false), noneWatched.map { it.watched })
    }
}
