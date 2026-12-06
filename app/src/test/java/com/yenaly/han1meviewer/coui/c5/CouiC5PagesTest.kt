// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.coui.c5

import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.logic.entity.download.VideoWithCategories
import com.yenaly.han1meviewer.logic.model.CreatorSort
import com.yenaly.han1meviewer.logic.model.CreatorTab
import com.yenaly.han1meviewer.logic.model.DownloadHeaderNode
import com.yenaly.han1meviewer.logic.model.DownloadItemNode
import com.yenaly.han1meviewer.logic.state.PageState
import com.yenaly.han1meviewer.ui.coui.page.account.couiProfileDisplayName
import com.yenaly.han1meviewer.ui.coui.page.creator.couiCreatorSortLabelRes
import com.yenaly.han1meviewer.ui.coui.page.creator.couiCreatorSortOf
import com.yenaly.han1meviewer.ui.coui.page.creator.couiCreatorTabIndex
import com.yenaly.han1meviewer.ui.coui.page.creator.couiCreatorTabOf
import com.yenaly.han1meviewer.ui.coui.page.download.couiDownloadNodes
import com.yenaly.han1meviewer.ui.coui.page.download.couiDownloadPageState
import com.yenaly.han1meviewer.ui.download.model.DownloadSort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** P4-C5 页面里纯映射逻辑的单测：状态分支、分组展开、搜索排序、Tab 与排序下标。 */
class CouiC5PagesTest {

    private fun video(
        code: String,
        title: String,
        addDate: Long,
        groupId: Int,
    ): VideoWithCategories = VideoWithCategories(
        video = HanimeDownloadEntity(
            groupId = groupId,
            coverUrl = "",
            coverUri = null,
            title = title,
            addDate = addDate,
            videoCode = code,
            videoUri = "/tmp/$code.mp4",
            quality = "1080P",
            videoUrl = "https://example.com/$code.mp4",
            length = 100L,
            downloadedLength = 100L,
        ),
        categories = emptyList(),
    )

    // ---- 三态判定 ----

    @Test
    fun `page state is loading until first db frame`() {
        assertTrue(couiDownloadPageState(itemsReady = false, currentPageEmpty = true) is PageState.Loading)
        assertTrue(couiDownloadPageState(itemsReady = false, currentPageEmpty = false) is PageState.Loading)
    }

    @Test
    fun `page state is empty when current tab has no item`() {
        assertTrue(couiDownloadPageState(itemsReady = true, currentPageEmpty = true) is PageState.Empty)
    }

    @Test
    fun `page state is success when current tab has items`() {
        val state = couiDownloadPageState(itemsReady = true, currentPageEmpty = false)
        assertTrue(state is PageState.Success)
        assertEquals(Unit, (state as PageState.Success<Unit>).info)
    }

    @Test
    fun `page state is error when an error is provided`() {
        val error = IllegalStateException("db")
        val state = couiDownloadPageState(itemsReady = true, currentPageEmpty = false, error = error)
        assertTrue(state is PageState.Error)
        assertEquals(error, (state as PageState.Error<Unit>).throwable)
    }

    // ---- 已下载分组 / 搜索 / 排序 ----

    @Test
    fun `nodes keep headers and expand children by default`() {
        val items = listOf(
            video("a", "Alpha", 2_000L, 1),
            video("b", "Beta", 1_000L, 2),
        )
        val nodes = couiDownloadNodes(
            items = items,
            groupNames = mapOf(1 to "组一", 2 to "组二"),
            collapseDownloadedGroup = false,
            expandedOverrides = emptyMap(),
            query = "",
            sort = DownloadSort.DATE_DESC,
        )
        assertEquals(4, nodes.size)
        val header = nodes[0] as DownloadHeaderNode
        assertEquals(1, header.groupId)
        assertEquals("组一", header.groupKey)
        assertTrue(header.isExpanded)
        assertEquals("a", (nodes[1] as DownloadItemNode).data.video.videoCode)
        assertEquals(2, (nodes[2] as DownloadHeaderNode).groupId)
        assertTrue((nodes[2] as DownloadHeaderNode).isExpanded)
    }

    @Test
    fun `collapsed groups drop children and can be expanded by override`() {
        val items = listOf(
            video("a", "Alpha", 2_000L, 1),
            video("b", "Beta", 1_000L, 2),
        )
        val collapsed = couiDownloadNodes(
            items = items,
            groupNames = mapOf(1 to "组一", 2 to "组二"),
            collapseDownloadedGroup = true,
            expandedOverrides = emptyMap(),
            query = "",
            sort = DownloadSort.DATE_DESC,
        )
        assertEquals(2, collapsed.size)
        assertTrue(collapsed.all { it is DownloadHeaderNode && !it.isExpanded })

        val expandedFirst = couiDownloadNodes(
            items = items,
            groupNames = mapOf(1 to "组一", 2 to "组二"),
            collapseDownloadedGroup = true,
            expandedOverrides = mapOf(1 to true),
            query = "",
            sort = DownloadSort.DATE_DESC,
        )
        assertEquals(3, expandedFirst.size)
        assertTrue((expandedFirst[0] as DownloadHeaderNode).isExpanded)
        assertEquals("a", (expandedFirst[1] as DownloadItemNode).data.video.videoCode)
        assertTrue(!(expandedFirst[2] as DownloadHeaderNode).isExpanded)
    }

    @Test
    fun `search flattens nodes and filters by title or code`() {
        val items = listOf(
            video("abc123", "Alpha", 2_000L, 1),
            video("xyz9", "Beta", 1_000L, 1),
        )
        val byTitle = couiDownloadNodes(
            items = items,
            groupNames = mapOf(1 to "组一"),
            collapseDownloadedGroup = false,
            expandedOverrides = emptyMap(),
            query = "alpha",
            sort = DownloadSort.DATE_DESC,
        )
        assertEquals(1, byTitle.size)
        assertTrue(byTitle.single() is DownloadItemNode)
        assertEquals("abc123", (byTitle.single() as DownloadItemNode).data.video.videoCode)

        val byCode = couiDownloadNodes(
            items = items,
            groupNames = mapOf(1 to "组一"),
            collapseDownloadedGroup = false,
            expandedOverrides = emptyMap(),
            query = "xyz9",
            sort = DownloadSort.DATE_DESC,
        )
        assertEquals(1, byCode.size)
        assertEquals("xyz9", (byCode.single() as DownloadItemNode).data.video.videoCode)

        val none = couiDownloadNodes(
            items = items,
            groupNames = mapOf(1 to "组一"),
            collapseDownloadedGroup = false,
            expandedOverrides = emptyMap(),
            query = "nope",
            sort = DownloadSort.DATE_DESC,
        )
        assertTrue(none.isEmpty())
    }

    @Test
    fun `sort applies ascending and descending date orders`() {
        val items = listOf(
            video("new", "New", 3_000L, 1),
            video("old", "Old", 1_000L, 1),
        )
        val desc = couiDownloadNodes(
            items, mapOf(1 to "组一"), false, emptyMap(), "", DownloadSort.DATE_DESC,
        )
        assertEquals("new", (desc[1] as DownloadItemNode).data.video.videoCode)
        val asc = couiDownloadNodes(
            items, mapOf(1 to "组一"), false, emptyMap(), "", DownloadSort.DATE_ASC,
        )
        assertEquals("old", (asc[1] as DownloadItemNode).data.video.videoCode)
    }

    @Test
    fun `empty input produces no nodes`() {
        assertTrue(
            couiDownloadNodes(
                emptyList(), emptyMap(), false, emptyMap(), "", DownloadSort.DATE_DESC,
            ).isEmpty(),
        )
    }

    // ---- 创作者中心 Tab / 排序 ----

    @Test
    fun `creator tab index round trips`() {
        assertEquals(0, couiCreatorTabIndex(CreatorTab.Uploaded))
        assertEquals(1, couiCreatorTabIndex(CreatorTab.Uploading))
        assertEquals(CreatorTab.Uploaded, couiCreatorTabOf(0))
        assertEquals(CreatorTab.Uploading, couiCreatorTabOf(1))
    }

    @Test
    fun `creator tab index falls back to uploaded on unknown index`() {
        assertEquals(CreatorTab.Uploaded, couiCreatorTabOf(2))
        assertEquals(CreatorTab.Uploaded, couiCreatorTabOf(-1))
    }

    @Test
    fun `creator sort labels cover every sort with distinct resources`() {
        val labels = CreatorSort.entries.map { couiCreatorSortLabelRes(it) }
        assertEquals(CreatorSort.entries.size, labels.size)
        assertEquals(labels.size, labels.distinct().size)
        assertTrue(labels.all { it != 0 })
    }

    @Test
    fun `creator sort index maps to sort and falls back to latest`() {
        assertEquals(CreatorSort.Latest, couiCreatorSortOf(0))
        assertEquals(CreatorSort.Popular, couiCreatorSortOf(1))
        assertEquals(CreatorSort.Oldest, couiCreatorSortOf(2))
        assertEquals(CreatorSort.Latest, couiCreatorSortOf(9))
    }

    // ---- 「我的」展示名 ----

    @Test
    fun `profile display name prefers username`() {
        assertEquals(
            "小明",
            couiProfileDisplayName("小明", true, "未登录", "登录"),
        )
        assertEquals(
            "小明",
            couiProfileDisplayName("小明", false, "未登录", "登录"),
        )
    }

    @Test
    fun `profile display name falls back by login state`() {
        assertEquals(
            "未登录",
            couiProfileDisplayName(null, true, "未登录", "登录"),
        )
        assertEquals(
            "未登录",
            couiProfileDisplayName("   ", true, "未登录", "登录"),
        )
        assertEquals(
            "登录",
            couiProfileDisplayName(null, false, "未登录", "登录"),
        )
        assertNotEquals(
            couiProfileDisplayName(null, true, "未登录", "登录"),
            couiProfileDisplayName(null, false, "未登录", "登录"),
        )
    }
}
