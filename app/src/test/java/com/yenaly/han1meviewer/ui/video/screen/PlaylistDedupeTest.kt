package com.yenaly.han1meviewer.ui.video.screen

import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * [dedupePlaylistVideos]：合集弹窗的去重结果（标题条数与列表 key 同源）。
 *
 * 数据分两组：常规（重复项夹在中间）与边界（空表、单条、全重复）。
 */
class PlaylistDedupeTest {

    private fun video(code: String, title: String = code) = HanimeInfo(
        title = title,
        coverUrl = "",
        videoCode = code,
        itemType = HanimeInfo.NORMAL,
    )

    @Test
    fun `duplicate video codes collapse keeping the first occurrence`() {
        val deduped = dedupePlaylistVideos(
            listOf(
                video("v1"),
                video("v2"),
                video("v1", title = "重複"),
                video("v3"),
                video("v2"),
            )
        )

        assertEquals(listOf("v1", "v2", "v3"), deduped.map { it.videoCode })
        assertEquals(3, deduped.size)
        // 首次出现的条目胜出，不被后来的重复项覆盖
        assertEquals("v1", deduped.first().title)
    }

    @Test
    fun `empty single and fully duplicated lists keep their count`() {
        assertEquals(0, dedupePlaylistVideos(emptyList()).size)
        assertEquals(1, dedupePlaylistVideos(listOf(video("only"))).size)
        assertEquals(1, dedupePlaylistVideos(List(12) { video("same") }).size)
    }
}
