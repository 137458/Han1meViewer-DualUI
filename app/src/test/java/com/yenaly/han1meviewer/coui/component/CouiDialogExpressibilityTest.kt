// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.coui.component

import com.yenaly.han1meviewer.ui.coui.component.CouiChoiceOption
import com.yenaly.han1meviewer.ui.coui.component.CouiDialogButton
import com.yenaly.han1meviewer.ui.coui.component.isCouiDialogExpressible
import com.yenaly.han1meviewer.ui.coui.component.isCouiSingleChoiceExpressible
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 共享弹层分派前的可表达性判定：库对动作行数与单选项有硬约束，
 * 判定为不可表达时调用方才会回落到 HyperOS 实现。
 */
class CouiDialogExpressibilityTest {

    private fun buttons(count: Int, text: String = "ok") =
        List(count) { CouiDialogButton(text = text, onClick = {}) }

    @Test
    fun `one to four buttons are expressible`() {
        for (count in 1..4) {
            assertTrue("count=$count", isCouiDialogExpressible(buttons(count)))
        }
    }

    @Test
    fun `no buttons is not expressible`() {
        assertFalse(isCouiDialogExpressible(emptyList()))
    }

    @Test
    fun `five buttons exceed the row limit`() {
        assertFalse(isCouiDialogExpressible(buttons(5)))
    }

    @Test
    fun `blank button text is not expressible`() {
        assertFalse(isCouiDialogExpressible(buttons(2, text = "  ")))
    }

    @Test
    fun `distinct choice options are expressible`() {
        val options = listOf(
            CouiChoiceOption(label = "ExoPlayer", value = "exo"),
            CouiChoiceOption(label = "MPV", value = "mpv"),
        )

        assertTrue(isCouiSingleChoiceExpressible(options))
    }

    @Test
    fun `duplicate choice values are refused by the library`() {
        val options = listOf(
            CouiChoiceOption(label = "A", value = "same"),
            CouiChoiceOption(label = "B", value = "same"),
        )

        assertFalse(isCouiSingleChoiceExpressible(options))
    }

    @Test
    fun `empty or blank-labelled choice options are refused`() {
        assertFalse(isCouiSingleChoiceExpressible(emptyList()))
        assertFalse(isCouiSingleChoiceExpressible(listOf(CouiChoiceOption(label = " ", value = "x"))))
    }
}
