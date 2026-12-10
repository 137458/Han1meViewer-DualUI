package com.yenaly.han1meviewer.ui.component.list

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 分页跳转输入框的持久化契约：保存的是文本，恢复后的内容与保存前一致。
 *
 * 对应「进程被回收后重建，跳转输入态与已输入内容保留」。
 */
class PaginationJumpStatePersistenceTest {

    @Test
    fun `edited page number survives the save and restore round trip`() {
        val state = jumpTextFieldState("")
        state.edit { replace(0, 0, "12") }

        assertEquals("12", state.toJumpText())
        assertEquals("12", jumpTextFieldState(state.toJumpText()).toJumpText())
    }

    @Test
    fun `cleared input restores as blank instead of the previous digits`() {
        val state = jumpTextFieldState("")
        state.edit { replace(0, 0, "9") }
        state.edit { replace(0, 1, "") }

        assertEquals("", state.toJumpText())
        assertEquals("", jumpTextFieldState(state.toJumpText()).toJumpText())
    }
}
