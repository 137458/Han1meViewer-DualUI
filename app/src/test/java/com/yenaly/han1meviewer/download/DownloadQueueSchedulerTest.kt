// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.download

import com.yenaly.han1meviewer.logic.state.DownloadState
import com.yenaly.han1meviewer.worker.DownloadQueueScheduler
import com.yenaly.han1meviewer.worker.DownloadQueueScheduler.Decision
import com.yenaly.han1meviewer.worker.DownloadQueueScheduler.Priority
import com.yenaly.han1meviewer.worker.DownloadQueueScheduler.Ticket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 并发下载队列调度测试。
 *
 * 断言覆盖：并发上限、优先级插队、令牌防误删、暂停/恢复/取消语义、
 * 并发数上调后的即时推进、以及排队任务保留 redownload 标记。
 */
class DownloadQueueSchedulerTest {

    private fun scheduler(limit: Int) = DownloadQueueScheduler<String>({ it }, limit)

    private fun DownloadQueueScheduler<String>.admitStart(
        code: String,
        priority: Priority = Priority.Normal,
        redownload: Boolean = false,
        state: DownloadState = DownloadState.Unknown,
    ): Ticket<String> {
        val admission = admit(code, priority, redownload, state)
        assertEquals(Decision.Start, admission.decision)
        return requireNotNull(admission.ticket)
    }

    @Test
    fun `admit starts up to the limit then queues the rest in arrival order`() {
        val s = scheduler(2)

        val first = s.admitStart("A")
        val second = s.admitStart("B")
        val third = s.admit("C")

        assertEquals(2, s.activeCount)
        assertEquals(listOf("C"), s.waitingKeys)
        assertEquals(Decision.Wait, third.decision)
        assertNull(third.ticket)
        assertNotEquals(first.token, second.token)

        val promoted = s.finish("A", first.token)

        assertEquals(listOf("C"), promoted.map { it.task })
        assertEquals(listOf("B", "C"), s.activeKeys)
        assertEquals(0, s.waitingCount)
    }

    @Test
    fun `finish from a stale coroutine must not free another task slot`() {
        val s = scheduler(1)
        val staleToken = s.admitStart("A").token
        s.pause("A")
        val currentTicket = s.admitStart("A")

        val promoted = s.finish("A", staleToken)

        assertTrue(promoted.isEmpty())
        assertEquals(1, s.activeCount)
        assertEquals(currentTicket.token, s.tokenOf("A"))
    }

    @Test
    fun `high priority tasks jump ahead of queued normal tasks`() {
        val s = scheduler(1)
        s.admitStart("A")
        s.admit("B")
        s.admit("C", priority = Priority.High)

        assertEquals(listOf("C", "B"), s.waitingKeys)

        val promoted = s.finish("A", s.tokenOf("A")!!)

        assertEquals(listOf("C"), promoted.map { it.task })
        assertEquals(listOf("B"), s.waitingKeys)
    }

    @Test
    fun `paused finished and failed tasks are never scheduled`() {
        val s = scheduler(4)

        listOf(DownloadState.Paused, DownloadState.Finished, DownloadState.Failed).forEach { state ->
            assertEquals(Decision.Ignored, s.admit("code-" + state.name, state = state).decision)
        }
        assertEquals(0, s.activeCount)
        assertEquals(0, s.waitingCount)

        assertEquals(Decision.Start, s.admit("queued", state = DownloadState.Queued).decision)
        assertEquals(Decision.Start, s.admit("unknown", state = DownloadState.Unknown).decision)
        assertEquals(Decision.Start, s.admit("downloading", state = DownloadState.Downloading).decision)
    }

    @Test
    fun `duplicate keys are rejected while active or waiting`() {
        val s = scheduler(1)
        s.admitStart("A")
        s.admit("B")

        assertEquals(Decision.Duplicate, s.admit("A").decision)
        assertEquals(Decision.Duplicate, s.admit("B").decision)
        assertEquals(1, s.activeCount)
        assertEquals(1, s.waitingCount)
    }

    @Test
    fun `resume evicts the oldest active task into the waiting queue`() {
        val s = scheduler(1)
        val oldest = s.admitStart("A")
        s.admit("B")

        val outcome = s.resume("B")

        assertEquals(listOf(oldest.token), outcome.evicted.map { it.token })
        assertEquals("B", outcome.started?.task)
        assertEquals(listOf("A"), s.waitingKeys)
        assertEquals(1, s.activeCount)
    }

    @Test
    fun `resuming an active task changes nothing`() {
        val s = scheduler(1)
        val ticket = s.admitStart("A")

        val outcome = s.resume("A")

        assertTrue(outcome.evicted.isEmpty())
        assertNull(outcome.started)
        assertEquals(ticket.token, s.tokenOf("A"))
    }

    @Test
    fun `raising the limit promotes waiting tasks immediately and zero means unlimited`() {
        val s = scheduler(1)
        s.admitStart("A")
        s.admit("B")
        s.admit("C")

        val promoted = s.setLimit(3)

        assertEquals(listOf("B", "C"), promoted.map { it.task })
        assertEquals(3, s.activeCount)

        val unlimited = scheduler(0)
        assertEquals(Int.MAX_VALUE, unlimited.maxConcurrent)
        assertEquals(Decision.Start, unlimited.admit("X").decision)
        assertEquals(0, unlimited.setLimit(0).size)
    }

    @Test
    fun `cancel removes active and waiting tasks and reports promotions`() {
        val s = scheduler(2)
        s.admitStart("A")
        s.admitStart("B")
        s.admit("C")

        // 取消排队中的任务：不动活跃槽位
        val canceledWaiting = s.cancel("C")

        assertNull(canceledWaiting.removed)
        assertTrue(canceledWaiting.promoted.isEmpty())
        assertEquals(0, s.waitingCount)

        // 取消活跃任务：释放槽位
        val canceledActive = s.cancel("A")

        assertEquals("A", canceledActive.removed?.task)
        assertEquals(listOf("B"), s.activeKeys)
        assertTrue(canceledActive.promoted.isEmpty())
    }

    @Test
    fun `pausing a waiting task only drops it from the queue`() {
        val s = scheduler(1)
        s.admitStart("A")
        s.admit("B")

        val paused = s.pause("B")

        assertNull(paused.stopped)
        assertTrue(paused.wasWaiting)
        assertEquals(0, s.waitingCount)
        assertEquals(1, s.activeCount)
    }

    @Test
    fun `queued tickets keep their redownload flag when promoted`() {
        val s = scheduler(1)
        s.admitStart("A", redownload = true)
        s.admit("B", redownload = true)
        s.admit("C")

        val promoted = s.finish("A", s.tokenOf("A")!!)

        assertEquals(listOf("B"), promoted.map { it.task })
        assertEquals(listOf(true), promoted.map { it.redownload })

        val next = s.finish("B", s.tokenOf("B")!!)

        assertEquals(listOf("C"), next.map { it.task })
        assertEquals(listOf(false), next.map { it.redownload })
        assertTrue(s.contains("C"))
    }
}
