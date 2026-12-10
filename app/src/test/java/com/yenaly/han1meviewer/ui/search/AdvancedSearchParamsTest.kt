// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 深链高级搜索参数解析测试（T-00-D2）。
 *
 * 断言覆盖：带 tags 的深链必须把标签还原成搜索选项集合（首页分类「更多」的回归点）、
 * 不带 tags 时不产生空标签噪音、键名大小写不敏感、非法 JSON 与空串返回 null。
 */
class AdvancedSearchParamsTest {

    @Test
    fun `parses tags into search options so home category filters survive`() {
        val params = parseAdvancedSearchParams("""{"genre":"action","sort":"popular","tags":"milf,big-breast"}""")
        assertNotNull(params)
        assertEquals("action", params!!.genre)
        assertEquals("popular", params.sort)
        assertEquals(setOf("milf", "big-breast"), params.tags.map { it.searchKey }.toSet())
    }

    @Test
    fun `keeps tags when the deep link also carries paging fields`() {
        val params = parseAdvancedSearchParams("""{"year":"2024","month":"7","tags":"milf"}""")
        assertNotNull(params)
        assertEquals(2024, params!!.year)
        assertEquals(7, params.month)
        assertEquals(setOf("milf"), params.tags.map { it.searchKey }.toSet())
    }

    @Test
    fun `deep link without tags yields an empty tag set`() {
        val params = parseAdvancedSearchParams("""{"genre":"action"}""")
        assertNotNull(params)
        assertTrue(params!!.tags.isEmpty())
    }

    @Test
    fun `matches keys case insensitively`() {
        val params = parseAdvancedSearchParams("""{"GENRE":"action","TAGS":"milf"}""")
        assertNotNull(params)
        assertEquals("action", params!!.genre)
        assertEquals(setOf("milf"), params.tags.map { it.searchKey }.toSet())
    }

    @Test
    fun `invalid or blank json yields null`() {
        assertNull(parseAdvancedSearchParams(null))
        assertNull(parseAdvancedSearchParams(""))
        assertNull(parseAdvancedSearchParams("not a json"))
    }

    @Test
    fun `parses brands into search options`() {
        val params = parseAdvancedSearchParams("""{"brands":"studio-a,studio-b"}""")
        assertNotNull(params)
        assertEquals(setOf("studio-a", "studio-b"), params!!.brands.map { it.searchKey }.toSet())
    }

    @Test
    fun `keeps tags and brands side by side`() {
        val params = parseAdvancedSearchParams("""{"tags":"milf","brands":"studio-a"}""")
        assertNotNull(params)
        assertEquals(setOf("milf"), params!!.tags.map { it.searchKey }.toSet())
        assertEquals(setOf("studio-a"), params.brands.map { it.searchKey }.toSet())
    }

    @Test
    fun `deep link without brands yields an empty brand set`() {
        val params = parseAdvancedSearchParams("""{"tags":"milf"}""")
        assertNotNull(params)
        assertTrue(params!!.brands.isEmpty())
    }
}
