package com.yenaly.han1meviewer.ui.component.dialog

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * [GlobalDialogs] 队列在压力下的契约表征测试。
 *
 * 覆盖：id 唯一与严格递增、入队顺序保持、按 id 精确移除、同内容请求互不去重、
 * ConfirmRequest / InputRequest 混合入队、重复 dismiss 幂等，以及「只渲染队首」依赖的
 * FIFO 队首语义。这些都是既有行为的表征（不是 TDD 红灯场景）：断言按契约写，
 * 不按当前实现倒推。
 */
class GlobalDialogsQueuePressureTest {

    private fun clearQueue() {
        GlobalDialogs.queue.value.map { it.id }.forEach(GlobalDialogs::dismiss)
    }

    /** 全局单例多次调用会累加 nextId，每个用例先清空，保证不依赖执行顺序。 */
    @Before
    fun setUp() {
        clearQueue()
    }

    @After
    fun tearDown() {
        clearQueue()
    }

    private fun confirmRequest(
        title: String,
        message: String? = null,
        confirmText: String = "OK",
        dismissText: String? = "Cancel",
    ) = GlobalDialogs.ConfirmRequest(
        title = title,
        message = message,
        confirmText = confirmText,
        dismissText = dismissText,
        onConfirm = {},
    )

    private fun inputRequest(
        title: String,
        confirmText: String = "Save",
        dismissText: String = "Cancel",
    ) = GlobalDialogs.InputRequest(
        title = title,
        fields = listOf(TextInputField(label = "Name")),
        confirmText = confirmText,
        dismissText = dismissText,
        onConfirm = {},
    )

    private val queueIds: List<Long>
        get() = GlobalDialogs.queue.value.map { it.id }

    private val queueTitles: List<String>
        get() = GlobalDialogs.queue.value.map { it.request.title }

    @Test
    fun `fifty enqueued confirm requests keep unique increasing ids and strict order`() {
        val ids = (1..50).map { index ->
            GlobalDialogs.show(confirmRequest(title = "Pressure $index", message = "message $index"))
        }

        assertEquals("50 次 show 必须返回 50 个 id", 50, ids.size)
        assertEquals("id 不得重复", 50, ids.toSet().size)
        assertTrue(
            "id 必须严格递增，实际：$ids",
            ids.zipWithNext().all { (previous, next) -> next > previous },
        )
        assertEquals(
            "队列顺序必须与入队顺序一致",
            (1..50).map { "Pressure $it" },
            queueTitles,
        )

        val target = ids[16] // 第 17 条
        GlobalDialogs.dismiss(target)

        assertEquals("只移除一条", 49, GlobalDialogs.queue.value.size)
        assertEquals(
            "除被移除的第 17 条外，其余 id 及其顺序必须原样保留",
            ids.filterNot { it == target },
            queueIds,
        )
        assertEquals(
            "被移除条目的标题不得残留在队列中",
            (1..50).filterNot { it == 17 }.map { "Pressure $it" },
            queueTitles,
        )
    }

    @Test
    fun `three requests with identical title and message stay independent`() {
        val sharedRequest = confirmRequest(
            title = "同一个标题",
            message = "同一段正文内容",
            confirmText = "确认",
            dismissText = "取消",
        )
        val ids = List(3) { GlobalDialogs.show(sharedRequest) }

        assertEquals("同内容请求也必须各自拿到独立 id", 3, ids.toSet().size)
        assertEquals("同内容请求不得被去重合并", 3, GlobalDialogs.queue.value.size)
        assertTrue(
            "三条请求的内容对象应保持同一引用语义",
            GlobalDialogs.queue.value.all { it.request == sharedRequest },
        )

        GlobalDialogs.dismiss(ids[1])

        assertEquals("移除中间一条后仍需剩两条", 2, GlobalDialogs.queue.value.size)
        assertEquals(
            "首尾两条必须仍在队且顺序不变",
            listOf(ids[0], ids[2]),
            queueIds,
        )

        GlobalDialogs.dismiss(ids[0])

        assertEquals("只剩最后一条", listOf(ids[2]), queueIds)
        assertTrue(
            "剩余请求的内容必须保持不变",
            GlobalDialogs.queue.value.single().request == sharedRequest,
        )

        GlobalDialogs.dismiss(ids[2])
        assertTrue("全部移除后队列必须为空", GlobalDialogs.queue.value.isEmpty())
    }

    @Test
    fun `mixed confirm and input requests keep type and order and repeated dismiss is idempotent`() {
        val enqueued = (0 until 20).map { index ->
            val request: GlobalDialogs.Request = if (index % 2 == 0) {
                confirmRequest(title = "Confirm $index", message = "confirm body $index")
            } else {
                inputRequest(title = "Input $index")
            }
            GlobalDialogs.show(request) to request
        }

        assertEquals("20 条请求全部入队", 20, GlobalDialogs.queue.value.size)
        assertEquals("入队顺序即队列顺序", enqueued.map { it.first }, queueIds)
        assertEquals(
            "request 实例与类型必须原样保留",
            enqueued.map { it.second },
            GlobalDialogs.queue.value.map { it.request },
        )
        enqueued.forEachIndexed { index, (_, request) ->
            if (index % 2 == 0) {
                assertTrue("偶数位必须是 ConfirmRequest，实际：$request", request is GlobalDialogs.ConfirmRequest)
            } else {
                assertTrue("奇数位必须是 InputRequest，实际：$request", request is GlobalDialogs.InputRequest)
            }
        }

        val repeatedId = enqueued[5].first
        GlobalDialogs.dismiss(repeatedId)
        val afterFirstDismiss = queueIds
        GlobalDialogs.dismiss(repeatedId)

        assertEquals("重复 dismiss 同一 id 不得移除其它条目", 19, GlobalDialogs.queue.value.size)
        assertEquals("重复 dismiss 必须幂等", afterFirstDismiss, queueIds)

        enqueued.filterNot { it.first == repeatedId }.forEach { (id, _) -> GlobalDialogs.dismiss(id) }
        assertTrue("逐条 dismiss 后队列必须为空", GlobalDialogs.queue.value.isEmpty())

        GlobalDialogs.dismiss(repeatedId)
        assertTrue("空队列上重复 dismiss 不得复活或污染队列", GlobalDialogs.queue.value.isEmpty())
    }

    @Test
    fun `queue head is always the oldest request and advances after removal`() {
        val ids = (1..6).map { index ->
            GlobalDialogs.show(confirmRequest(title = "Head $index"))
        }

        assertEquals("队首恒为最早入队者", "Head 1", GlobalDialogs.queue.value.first().request.title)

        val lateId = GlobalDialogs.show(confirmRequest(title = "Head late"))

        assertEquals("后入队者不得插队", ids.first(), GlobalDialogs.queue.value.first().id)
        assertEquals("后入队者必须排在队尾", lateId, GlobalDialogs.queue.value.last().id)

        ids.forEachIndexed { index, id ->
            assertEquals(
                "移除队首后，次早入队者应成为队首",
                "Head ${index + 1}",
                GlobalDialogs.queue.value.first().request.title,
            )
            GlobalDialogs.dismiss(id)
        }

        assertEquals("全部早期请求出队后，最后入队者成为队首", lateId, GlobalDialogs.queue.value.first().id)
        assertEquals("此时队列只剩一条", 1, GlobalDialogs.queue.value.size)
    }
}
