// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.coui

import com.yenaly.han1meviewer.ui.coui.component.couiBarSelectedIndex
import com.yenaly.han1meviewer.ui.coui.component.couiChipSelectedIndex
import org.junit.Assert.assertEquals
import org.junit.Test

/** 选中判定的纯函数：悬浮条 key → 下标，分类栏下标越界归一化。 */
class CouiSelectionTest {

    @Test
    fun `bar index resolves matching key`() {
        assertEquals(2, couiBarSelectedIndex(listOf("home", "search", "mine"), "mine"))
        assertEquals(0, couiBarSelectedIndex(listOf(1, 2, 3), 1))
    }

    @Test
    fun `bar index is minus one when key is absent`() {
        assertEquals(-1, couiBarSelectedIndex(listOf("home", "search"), "mine"))
    }

    @Test
    fun `bar index is minus one for null selection`() {
        assertEquals(-1, couiBarSelectedIndex(listOf("home", "search"), null))
    }

    @Test
    fun `bar index keeps the first duplicate key`() {
        assertEquals(1, couiBarSelectedIndex(listOf("home", "search", "search"), "search"))
    }

    @Test
    fun `chip index keeps an in range selection`() {
        assertEquals(0, couiChipSelectedIndex(3, 0))
        assertEquals(2, couiChipSelectedIndex(3, 2))
    }

    @Test
    fun `chip index falls back to the first item when out of range`() {
        assertEquals(0, couiChipSelectedIndex(3, 5))
        assertEquals(0, couiChipSelectedIndex(3, -1))
    }

    @Test
    fun `chip index is minus one for an empty list`() {
        assertEquals(-1, couiChipSelectedIndex(0, 0))
    }
}
