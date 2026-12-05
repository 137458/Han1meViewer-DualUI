package com.yenaly.han1meviewer.ui.component.dialog

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * [GlobalDialogs] 串行队列入队与按 ID 移除行为测试。
 */
class GlobalDialogsTest {

    private fun clearQueue() {
        GlobalDialogs.queue.value.map { it.id }.forEach(GlobalDialogs::dismiss)
    }

    @Before
    fun setUp() {
        clearQueue()
    }

    @After
    fun tearDown() {
        clearQueue()
    }

    @Test
    fun `show enqueues requests in FIFO order and dismiss removes only target id`() {
        val firstId = GlobalDialogs.show(
            GlobalDialogs.ConfirmRequest(
                title = "First",
                confirmText = "OK",
                onConfirm = {},
            ),
        )
        val secondId = GlobalDialogs.show(
            GlobalDialogs.InputRequest(
                title = "Second",
                fields = listOf(TextInputField(label = "Name")),
                confirmText = "Save",
                dismissText = "Cancel",
                onConfirm = {},
            ),
        )

        assertTrue(secondId > firstId)
        assertEquals(listOf("First", "Second"), GlobalDialogs.queue.value.map { it.request.title })

        GlobalDialogs.dismiss(firstId)
        assertEquals(listOf(secondId), GlobalDialogs.queue.value.map { it.id })

        GlobalDialogs.dismiss(secondId)
        assertTrue(GlobalDialogs.queue.value.isEmpty())
    }
}
