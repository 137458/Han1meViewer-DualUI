package com.yenaly.han1meviewer.ui.checkin

import com.yenaly.han1meviewer.ui.checkin.model.SideDishCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [SideDishCodec] 的编解码约定：条目之间改用不会出现在标题里的分隔符，
 * 历史逗号串仍要能读出，否则老记录会整条丢失。
 */
class SideDishCodecTest {

    @Test
    fun `titles containing commas survive a round trip`() {
        val items = listOf(
            SideDishCodec.item("第一章, 开端", "code-1"),
            SideDishCodec.item("第二章, 转折", "code-2"),
            SideDishCodec.item("自炒青菜"),
        )
        val decoded = SideDishCodec.decode(SideDishCodec.encode(items))
        assertEquals(3, decoded.size)
        assertEquals("第一章, 开端", SideDishCodec.titleOf(decoded[0]))
        assertEquals("code-1", SideDishCodec.videoCodeOf(decoded[0]))
        assertEquals("第二章, 转折", SideDishCodec.titleOf(decoded[1]))
        assertEquals("code-2", SideDishCodec.videoCodeOf(decoded[1]))
        // 自定义配菜没有视频号
        assertEquals("自炒青菜", SideDishCodec.titleOf(decoded[2]))
        assertEquals("", SideDishCodec.videoCodeOf(decoded[2]))
    }

    @Test
    fun `legacy comma separated records are still readable`() {
        val legacy = "标题甲" + SideDishCodec.TITLE_SEPARATOR + "code-a,标题乙"
        val decoded = SideDishCodec.decode(legacy)
        assertEquals(2, decoded.size)
        assertEquals("标题甲", SideDishCodec.titleOf(decoded[0]))
        assertEquals("code-a", SideDishCodec.videoCodeOf(decoded[0]))
        assertEquals("标题乙", SideDishCodec.titleOf(decoded[1]))
        assertEquals("", SideDishCodec.videoCodeOf(decoded[1]))
    }

    @Test
    fun `legacy pipe records keep their video code`() {
        val decoded = SideDishCodec.decode("标题丙|code-c")
        assertEquals(1, decoded.size)
        assertEquals("标题丙", SideDishCodec.titleOf(decoded[0]))
        assertEquals("code-c", SideDishCodec.videoCodeOf(decoded[0]))
    }

    @Test
    fun `empty and blank fields decode to nothing`() {
        assertTrue(SideDishCodec.decode("").isEmpty())
        assertTrue(SideDishCodec.decode("   ").isEmpty())
        // 连续分隔符产生的空条目不应变成伪配菜
        assertTrue(SideDishCodec.decode(SideDishCodec.encode(listOf("", ""))).isEmpty())
    }

    @Test
    fun `single item without separators is one dish`() {
        val decoded = SideDishCodec.decode("只有标题")
        assertEquals(1, decoded.size)
        assertEquals("只有标题", SideDishCodec.titleOf(decoded[0]))
        assertEquals("", SideDishCodec.videoCodeOf(decoded[0]))
    }
}
