// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.skin

import org.junit.Assert.assertEquals
import org.junit.Test

/** P1-07：双主题皮肤的持久化键与序号映射。 */
class UiSkinTest {

    @Test
    fun `default skin is hyperos with documented key and index`() {
        assertEquals(UiSkin.HYPEROS, UiSkin.fromKey(null))
        assertEquals(UiSkin.HYPEROS, UiSkin.fromStorageIndex(null))
        assertEquals("hyperos", UiSkin.HYPEROS.key)
        assertEquals(0, UiSkin.HYPEROS.storageIndex)
    }

    @Test
    fun `coloros key and storage index are stable`() {
        assertEquals("coloros", UiSkin.COLOROS.key)
        assertEquals(1, UiSkin.COLOROS.storageIndex)
    }

    @Test
    fun `from key maps every documented key`() {
        assertEquals(UiSkin.HYPEROS, UiSkin.fromKey("hyperos"))
        assertEquals(UiSkin.COLOROS, UiSkin.fromKey("coloros"))
    }

    @Test
    fun `unknown key falls back to hyperos`() {
        assertEquals(UiSkin.HYPEROS, UiSkin.fromKey("cos"))
        assertEquals(UiSkin.HYPEROS, UiSkin.fromKey(""))
        assertEquals(UiSkin.HYPEROS, UiSkin.fromKey("HYPEROS"))
    }

    @Test
    fun `from storage index maps every persisted int`() {
        assertEquals(UiSkin.HYPEROS, UiSkin.fromStorageIndex(0))
        assertEquals(UiSkin.COLOROS, UiSkin.fromStorageIndex(1))
        assertEquals(UiSkin.HYPEROS, UiSkin.fromStorageIndex(9))
        assertEquals(UiSkin.HYPEROS, UiSkin.fromStorageIndex(-1))
    }

    @Test
    fun `key and index round trip for every entry`() {
        UiSkin.entries.forEach { skin ->
            assertEquals(skin, UiSkin.fromKey(skin.key))
            assertEquals(skin, UiSkin.fromStorageIndex(skin.storageIndex))
        }
        assertEquals(2, UiSkin.entries.size)
    }
}
