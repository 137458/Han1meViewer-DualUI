package com.yenaly.han1meviewer.ui.component.list

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * [resolveJumpPage] 的解析约定：合法页码原样使用，越界夹到 1..totalPages，
 * 空输入 / 非数字视为未提交（保留输入框继续编辑）。
 */
class PaginationJumpPageTest {

    @Test
    fun `pages inside the range are taken as entered`() {
        assertEquals(7, resolveJumpPage("7", 20))
        assertEquals(1, resolveJumpPage("1", 20))
        assertEquals(20, resolveJumpPage("20", 20))
        // 前后空白来自输入框，不应影响解析
        assertEquals(12, resolveJumpPage(" 12 ", 20))
    }

    @Test
    fun `pages outside the range are clamped instead of dropped`() {
        assertEquals(1, resolveJumpPage("0", 20))
        assertEquals(20, resolveJumpPage("999", 20))
        assertEquals(1, resolveJumpPage("-5", 20))
        // 只有一页时任何数字都落在第 1 页
        assertEquals(1, resolveJumpPage("8", 1))
    }

    @Test
    fun `blank or non numeric input is not submitted`() {
        assertNull(resolveJumpPage("", 20))
        assertNull(resolveJumpPage("   ", 20))
        assertNull(resolveJumpPage("abc", 20))
        // 数字超出 Int 范围（toIntOrNull 返回 null）同样按未提交处理
        assertNull(resolveJumpPage("99999999999", 20))
        // 总页数非法时没有可跳转的目标
        assertNull(resolveJumpPage("3", 0))
    }
}
