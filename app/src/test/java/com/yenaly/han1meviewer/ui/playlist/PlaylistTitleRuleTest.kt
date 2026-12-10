package com.yenaly.han1meviewer.ui.playlist

import com.yenaly.han1meviewer.ui.playlist.screen.isPlaylistTitleSubmittable
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 播放列表标题校验：常规（有标题 / 无标题）与边界（纯空白、首尾空格、空列表）两组数据。
 */
class PlaylistTitleRuleTest {

    // 常规：对话框回传的字段顺序是 [标题, 描述]
    private val regularValues = listOf("我的清单", "随便写点描述")

    @Test
    fun `title filled in and description present is submittable`() {
        assertTrue(isPlaylistTitleSubmittable(regularValues))
    }

    @Test
    fun `empty title is rejected even when the description is filled`() {
        assertFalse(isPlaylistTitleSubmittable(listOf("", "随便写点描述")))
    }

    @Test
    fun `whitespace only title counts as empty`() {
        assertFalse(isPlaylistTitleSubmittable(listOf("   ", "随便写点描述")))
        assertFalse(isPlaylistTitleSubmittable(listOf("\n\t", "")))
    }

    @Test
    fun `title with surrounding spaces is still submittable`() {
        assertTrue(isPlaylistTitleSubmittable(listOf(" 我的清单 ", "")))
    }

    @Test
    fun `empty field list is rejected`() {
        // 对话框至少会回传 [标题]；空列表说明标题字段缺失，按不可提交处理
        assertFalse(isPlaylistTitleSubmittable(emptyList()))
    }
}
