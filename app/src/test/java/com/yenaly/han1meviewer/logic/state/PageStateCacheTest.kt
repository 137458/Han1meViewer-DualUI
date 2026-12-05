package com.yenaly.han1meviewer.logic.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * [PageStateCache] LRU 淘汰与常规读写测试。
 */
class PageStateCacheTest {

    @Test
    fun `evicts least recently used entry when exceeding maxSize`() {
        val cache = PageStateCache<String, Int>(maxSize = 2)
        cache.put("a", 1)
        cache.put("b", 2)
        // 访问 a 使之成为最近使用，b 变为最久未使用
        assertEquals(1, cache.get("a"))

        cache.put("c", 3)

        assertEquals(1, cache.get("a"))
        assertNull(cache.get("b"))
        assertEquals(3, cache.get("c"))
    }

    @Test
    fun `remove and clear drop targeted or all entries`() {
        val cache = PageStateCache<String, String>(maxSize = 4)
        cache.put("k1", "v1")
        cache.put("k2", "v2")

        cache.remove("k1")
        assertNull(cache.get("k1"))
        assertEquals("v2", cache.get("k2"))

        cache.clear()
        assertNull(cache.get("k2"))
    }
}
