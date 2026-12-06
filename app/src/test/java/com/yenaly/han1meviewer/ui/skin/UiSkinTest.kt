// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.skin

import org.junit.Assert.assertEquals
import org.junit.Test

/** P1-07：双主题皮肤的持久化键映射。 */
class UiSkinTest {

    @Test
    fun `default skin is hyperos`() {
        assertEquals(UiSkin.HYPEROS, UiSkin.fromKey(null))
        assertEquals("hyperos", UiSkin.HYPEROS.key)
    }

    @Test
    fun `from key maps every documented key`() {
        assertEquals(2, UiSkin.entries.size)
        UiSkin.entries.forEach { skin ->
            assertEquals(skin, UiSkin.fromKey(skin.key))
        }
        assertEquals("coloros", UiSkin.COLOROS.key)
    }

    @Test
    fun `unknown key falls back to hyperos`() {
        assertEquals(UiSkin.HYPEROS, UiSkin.fromKey("cos"))
        assertEquals(UiSkin.HYPEROS, UiSkin.fromKey(""))
        assertEquals(UiSkin.HYPEROS, UiSkin.fromKey("HYPEROS"))
    }
}
