// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.component.list.lazy

import org.junit.Assert.assertEquals
import org.junit.Test

class OccurrenceKeysTest {

    @Test
    fun `unique identities keep their own key`() {
        val urls = listOf("a.jpg", "b.jpg", "c.jpg")

        assertEquals(urls, urls.occurrenceKeys { it })
    }

    @Test
    fun `repeated identity gets occurrence suffix so keys stay unique`() {
        val urls = listOf("a.jpg", "a.jpg", "b.jpg", "a.jpg")

        val keys = urls.occurrenceKeys { it }

        assertEquals(listOf("a.jpg", "a.jpg#2", "b.jpg", "a.jpg#3"), keys)
        assertEquals(keys.size, keys.distinct().size)
    }

    @Test
    fun `same identity source yields same keys on every call`() {
        val urls = listOf("a.jpg", "a.jpg", "b.jpg")

        assertEquals(urls.occurrenceKeys { it }, urls.occurrenceKeys { it })
    }

    @Test
    fun `empty list yields no keys`() {
        assertEquals(emptyList<String>(), emptyList<String>().occurrenceKeys { it })
    }
}
