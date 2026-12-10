package com.yenaly.han1meviewer.ui.component.dialog

import androidx.compose.ui.unit.Dp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * [dialogBodyMaxHeight] 的限高计算：对话框正文恒为窗口高度的一半，窗口尺寸未知时不下发限高。
 */
class DialogBodyHeightTest {

    @Test
    fun `body is limited to half of the window height`() {
        assertEquals(500f, dialogBodyMaxHeight(windowHeightPx = 2000, density = 2f).value, 0.01f)
        assertEquals(200f, dialogBodyMaxHeight(windowHeightPx = 1200, density = 3f).value, 0.01f)
        assertEquals(125f, dialogBodyMaxHeight(windowHeightPx = 1000, density = 4f).value, 0.01f)
    }

    @Test
    fun `limit scales with the window height, not a fixed dp`() {
        val portrait = dialogBodyMaxHeight(windowHeightPx = 2400, density = 3f).value
        val landscape = dialogBodyMaxHeight(windowHeightPx = 1200, density = 3f).value
        assertEquals(portrait / 2f, landscape, 0.01f)
        assertEquals(400f, portrait, 0.01f)
    }

    @Test
    fun `unlaid-out window or invalid density means no height limit`() {
        assertEquals(Dp.Infinity, dialogBodyMaxHeight(windowHeightPx = 0, density = 2f))
        assertEquals(Dp.Infinity, dialogBodyMaxHeight(windowHeightPx = -1, density = 2f))
        assertEquals(Dp.Infinity, dialogBodyMaxHeight(windowHeightPx = 2000, density = 0f))
        assertEquals(Dp.Infinity, dialogBodyMaxHeight(windowHeightPx = 2000, density = -3f))
    }
}
