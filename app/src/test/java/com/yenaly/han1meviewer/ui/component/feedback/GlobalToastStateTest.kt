package com.yenaly.han1meviewer.ui.component.feedback

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * [GlobalToasts] 的去重与渲染身份契约。
 *
 * 两个观察点：
 * - 去重键是「message + level」，命中后复用原 id 与图标，只刷新时长/位置；
 * - [GlobalToasts.Toast] 的身份不含图标槽：图标是每次 show 新建的 Composable lambda，
 *   若进入 equals，相同文案的重复 show 会让 toasts 列表判定为变化，
 *   使宿主（GlobalToastHost）的 LaunchedEffect / remember 重启（T-F-03）。
 */
class GlobalToastStateTest {

    @Before
    fun setUp() {
        GlobalToasts.dismissAll()
    }

    @After
    fun tearDown() {
        GlobalToasts.dismissAll()
    }

    @Test
    fun `reshowing the same message with another icon keeps the toast list identity`() {
        val calls = mutableListOf<String>()

        GlobalToasts.show("同一条提示", durationMillis = 0, icon = { calls.add("first") })
        val first = GlobalToasts.toasts.value

        GlobalToasts.show("同一条提示", durationMillis = 0, icon = { calls.add("second") })
        val second = GlobalToasts.toasts.value

        assertEquals(
            "换图标的重复 show 不得让 toasts 列表变成新身份（否则宿主会重启并重播入场动画）",
            first,
            second,
        )
        assertTrue("提示不应被重复插入", second.size == 1)
    }

    @Test
    fun `dedupe keeps the original id and only refreshes the duration`() {
        GlobalToasts.show("保存失败", durationMillis = 0)
        val first = GlobalToasts.toasts.value.single()

        GlobalToasts.show("保存失败", durationMillis = 60_000)
        val second = GlobalToasts.toasts.value.single()

        assertEquals("去重命中必须复用首次创建的 id", first.id, second.id)
        assertEquals("去重命中只留一条", 1, GlobalToasts.toasts.value.size)
        assertEquals("去重命中要刷新时长（重置倒计时）", 60_000L, second.durationMillis)
        assertEquals("去重命中不得改动文案", "保存失败", second.message)
    }

    @Test
    fun `dedupe key is message plus level`() {
        GlobalToasts.show("同文案", level = GlobalToasts.ToastLevel.INFO, durationMillis = 0)
        GlobalToasts.show("同文案", level = GlobalToasts.ToastLevel.WARNING, durationMillis = 0)

        assertEquals("同文案不同级别是两条独立提示", 2, GlobalToasts.toasts.value.size)
        assertEquals(
            "两条提示必须拿到不同 id",
            2,
            GlobalToasts.toasts.value.map { it.id }.toSet().size,
        )
    }

    @Test
    fun `first composition snapshot skips entrance animation while later toasts animate`() {
        GlobalToasts.show("重建时仍在显示", durationMillis = 0)
        val snapshot = GlobalToasts.toasts.value
        val policy = ToastEnterPolicy(snapshot)

        assertFalse(
            "首次组合快照内的 toast 必须以可见态出现，不得重播入场动画",
            policy.shouldAnimateEnter(snapshot.single().id),
        )

        GlobalToasts.show("快照之后新出现", durationMillis = 0)
        val fresh = GlobalToasts.toasts.value.last()
        assertTrue(
            "快照之后新 show 的 toast 必须播入场动画",
            policy.shouldAnimateEnter(fresh.id),
        )

        val emptyPolicy = ToastEnterPolicy(emptyList())
        assertTrue(
            "全新宿主（无历史快照）里所有 toast 都播入场动画",
            emptyPolicy.shouldAnimateEnter(snapshot.single().id),
        )
    }
}
