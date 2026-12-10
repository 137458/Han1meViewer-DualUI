package com.yenaly.han1meviewer.ui.home

import com.yenaly.han1meviewer.ui.home.model.HomeCategory
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * [HomePageUtils] 搜索参数映射与时间戳格式化测试。
 */
class HomePageUtilsTest {

    @Test
    fun `toAdvancedSearchParams includes only non-null filter fields`() {
        val full = HomeCategory(
            key = "k1",
            titleRes = 0,
            genre = "3D",
            sort = "latest",
            tags = "tagA",
            videos = persistentListOf(),
        )
        assertEquals(
            mapOf("genre" to "3D", "sort" to "latest", "tags" to "tagA"),
            full.toAdvancedSearchParams(),
        )

        val partial = HomeCategory(
            key = "k2",
            titleRes = 0,
            genre = null,
            sort = "popular",
            tags = null,
            videos = persistentListOf(),
        )
        assertEquals(mapOf("sort" to "popular"), partial.toAdvancedSearchParams())

        val empty = HomeCategory(key = "k3", titleRes = 0, videos = persistentListOf())
        assertTrue(empty.toAdvancedSearchParams().isEmpty())
    }

    @Test
    fun `formatTimestamp formats unix epoch seconds in default timezone`() {
        val ts = 1_700_000_000L
        val expected = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochSecond(ts))
        assertEquals(expected, formatTimestamp(ts))
    }
}
