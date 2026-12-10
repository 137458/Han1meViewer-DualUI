package com.yenaly.han1meviewer.ui.subscription.model

import com.yenaly.han1meviewer.logic.model.MySubscriptions
import com.yenaly.han1meviewer.logic.model.SubscriptionItem
import com.yenaly.han1meviewer.logic.model.SubscriptionVideosItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 订阅翻页合并：作者与视频都按稳定键去重、保持既有顺序，且分页标记只看本页是否真有新增。
 */
class MySubscriptionsMergeTest {

    private fun artist(name: String) = SubscriptionItem(artistName = name, avatar = "avatar-$name")

    private fun video(code: String) = SubscriptionVideosItem(
        title = "title-$code",
        coverUrl = "cover-$code",
        videoCode = code,
    )

    private fun payload(
        artists: List<SubscriptionItem>,
        videos: List<SubscriptionVideosItem>,
        maxPage: Int = 3,
    ) = MySubscriptions(
        subscriptions = artists,
        subscriptionsVideos = videos,
        maxPage = maxPage,
    )

    // 常规：第一页已有 3 位作者 / 3 个视频，第二页在边界上重复了 1 位作者与 1 个视频
    @Test
    fun `merge keeps the page boundary duplicates out of authors and videos`() {
        val cached = payload(
            artists = listOf(artist("a1"), artist("a2"), artist("a3")),
            videos = listOf(video("v1"), video("v2"), video("v3")),
        )
        val incoming = payload(
            artists = listOf(artist("a3"), artist("a4")),
            videos = listOf(video("v3"), video("v4")),
        )

        val merged = mergeMySubscriptions(cached, incoming)

        assertEquals(
            listOf("a1", "a2", "a3", "a4"),
            merged.payload.subscriptions.map { it.artistName },
        )
        assertEquals(
            listOf("v1", "v2", "v3", "v4"),
            merged.payload.subscriptionsVideos.map { it.videoCode },
        )
        assertEquals(3, merged.totalPages)
        assertTrue(merged.hasMore)
    }

    // 边界一：首次加载（没有缓存）原样保留整页
    @Test
    fun `merge without cache keeps the incoming page as is`() {
        val incoming = payload(
            artists = listOf(artist("a1"), artist("a2")),
            videos = listOf(video("v1")),
            maxPage = 1,
        )

        val merged = mergeMySubscriptions(null, incoming)

        assertEquals(listOf("a1", "a2"), merged.payload.subscriptions.map { it.artistName })
        assertEquals(listOf("v1"), merged.payload.subscriptionsVideos.map { it.videoCode })
        assertEquals(1, merged.totalPages)
        assertTrue(merged.hasMore)
    }

    // 边界二：整页都是重复条目（服务端错位返回），作者与视频都不增、不再继续翻页
    @Test
    fun `merge of a fully duplicated page adds nothing and stops paging`() {
        val cached = payload(
            artists = listOf(artist("a1"), artist("a2")),
            videos = listOf(video("v1"), video("v2")),
        )
        val incoming = payload(
            artists = listOf(artist("a2"), artist("a1")),
            videos = listOf(video("v2"), video("v1")),
        )

        val merged = mergeMySubscriptions(cached, incoming)

        assertEquals(listOf("a1", "a2"), merged.payload.subscriptions.map { it.artistName })
        assertEquals(listOf("v1", "v2"), merged.payload.subscriptionsVideos.map { it.videoCode })
        assertFalse(merged.hasMore)
    }

    // 边界三：本页只有新作者、没有新视频时仍算有新增，不能提前停掉翻页
    @Test
    fun `merge keeps paging when only new authors arrive`() {
        val cached = payload(
            artists = listOf(artist("a1")),
            videos = listOf(video("v1")),
        )
        val incoming = payload(
            artists = listOf(artist("a2")),
            videos = listOf(video("v1")),
        )

        val merged = mergeMySubscriptions(cached, incoming)

        assertEquals(listOf("a1", "a2"), merged.payload.subscriptions.map { it.artistName })
        assertEquals(listOf("v1"), merged.payload.subscriptionsVideos.map { it.videoCode })
        assertTrue(merged.hasMore)
    }

    // 边界四：作者去重不限跨页，同一页里的重复也要去掉
    @Test
    fun `merge deduplicates repeated artists inside one incoming page`() {
        val cached = payload(artists = listOf(artist("a1")), videos = emptyList())
        val incoming = payload(
            artists = listOf(artist("a2"), artist("a2"), artist("a3")),
            videos = emptyList(),
        )

        val merged = mergeMySubscriptions(cached, incoming)

        assertEquals(
            listOf("a1", "a2", "a3"),
            merged.payload.subscriptions.map { it.artistName },
        )
        assertTrue(merged.hasMore)
    }
}
