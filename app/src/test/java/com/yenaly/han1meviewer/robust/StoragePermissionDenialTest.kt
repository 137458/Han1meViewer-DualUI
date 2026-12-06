// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.robust

import com.yenaly.han1meviewer.logic.state.DownloadState
import com.yenaly.han1meviewer.worker.DownloadQueueScheduler
import com.yenaly.han1meviewer.worker.DownloadQueueScheduler.Decision
import com.yenaly.han1meviewer.worker.DownloadQueueScheduler.Ticket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 场景三：存储权限被永久拒绝后的终态。
 *
 * 权限永久拒绝最终表现为任务落到 [DownloadState.Failed]：这类任务既不该占槽位，
 * 也不该进等待队列空转；同时验证 [DownloadQueueScheduler.finish] 的 token 语义——
 * 被取消的旧协程延迟回传旧 token，不能释放同 key 新任务的槽位。
 */
class StoragePermissionDenialTest {

    private fun scheduler(limit: Int): DownloadQueueScheduler<String> =
        DownloadQueueScheduler(keyOf = { key -> key }, initialLimit = limit)

    @Test
    fun `终态失败的任务被 admit 忽略且不进入等待队列`() {
        val scheduler = scheduler(limit = 1)
        // 反复触发（权限拒绝后宿主可能重试入队）也绝不能堆积排队项
        repeat(3) {
            val admission = scheduler.admit("video-a", state = DownloadState.Failed)
            assertEquals(Decision.Ignored, admission.decision)
            assertNull(admission.ticket)
            assertEquals(0, scheduler.activeCount)
            assertEquals(0, scheduler.waitingCount)
            assertFalse(scheduler.contains("video-a"))
            assertNull(scheduler.tokenOf("video-a"))
        }
        assertEquals(emptyList<String>(), scheduler.activeKeys)
        assertEquals(emptyList<String>(), scheduler.waitingKeys)
    }

    @Test
    fun `槽位已满时终态失败任务仍被忽略而不是排队`() {
        val scheduler = scheduler(limit = 1)
        val running = scheduler.admit("video-running", state = DownloadState.Downloading)
        assertEquals(Decision.Start, running.decision)
        assertNotNull(running.ticket)

        // 槽位已满：失败任务若被排进等待队列，就会在槽位释放时被误启动并再次失败
        val denied = scheduler.admit("video-denied", state = DownloadState.Failed)
        assertEquals(Decision.Ignored, denied.decision)
        assertNull(denied.ticket)
        assertEquals(1, scheduler.activeCount)
        assertEquals(0, scheduler.waitingCount)
        assertEquals(listOf("video-running"), scheduler.activeKeys)

        val promoted = scheduler.finish("video-running", running.ticket!!.token)
        assertEquals(emptyList<Ticket<String>>(), promoted)
        assertEquals(0, scheduler.activeCount)
        assertEquals(0, scheduler.waitingCount)
    }

    @Test
    fun `暂停、完成、失败三种终态都不占槽位`() {
        val scheduler = scheduler(limit = 2)
        val terminalStates = listOf(
            "terminal-paused" to DownloadState.Paused,
            "terminal-finished" to DownloadState.Finished,
            "terminal-failed" to DownloadState.Failed,
        )
        terminalStates.forEach { (key, state) ->
            val admission = scheduler.admit(key, state = state)
            assertEquals(Decision.Ignored, admission.decision)
            assertNull(admission.ticket)
        }
        assertEquals(0, scheduler.activeCount)
        assertEquals(0, scheduler.waitingCount)

        // 对照组：可调度状态照常占槽，证明上面的 Ignored 是状态判定而不是整体失灵
        assertEquals(
            Decision.Start,
            scheduler.admit("video-queued", state = DownloadState.Queued).decision,
        )
        assertEquals(
            Decision.Start,
            scheduler.admit("video-unknown", state = DownloadState.Unknown).decision,
        )
        assertEquals(2, scheduler.activeCount)
        assertEquals(0, scheduler.waitingCount)
        assertEquals(listOf("video-queued", "video-unknown"), scheduler.activeKeys)
    }

    @Test
    fun `finish 释放槽位后排队任务被推进`() {
        val scheduler = scheduler(limit = 1)
        val first = scheduler.admit("video-a", state = DownloadState.Downloading)
        val queued = scheduler.admit("video-b", state = DownloadState.Queued)
        assertEquals(Decision.Start, first.decision)
        assertEquals(Decision.Wait, queued.decision)
        assertNull(queued.ticket)
        assertEquals(1, scheduler.activeCount)
        assertEquals(1, scheduler.waitingCount)
        assertEquals(listOf("video-b"), scheduler.waitingKeys)

        val promoted = scheduler.finish("video-a", first.ticket!!.token)
        assertEquals(1, promoted.size)
        assertEquals("video-b", promoted[0].task)
        assertEquals(1, scheduler.activeCount)
        assertEquals(0, scheduler.waitingCount)
        assertEquals(listOf("video-b"), scheduler.activeKeys)
        assertFalse(scheduler.contains("video-a"))
        assertTrue(scheduler.contains("video-b"))
        assertNotNull(scheduler.tokenOf("video-b"))
    }

    @Test
    fun `旧 token 的 finish 不会误释放新任务的槽位`() {
        val scheduler = scheduler(limit = 1)
        val first = scheduler.admit("video-a", state = DownloadState.Downloading)
        val firstToken = first.ticket!!.token

        val cancelled = scheduler.cancel("video-a")
        assertEquals(firstToken, cancelled.removed!!.token)
        assertEquals(0, scheduler.activeCount)

        val restarted = scheduler.admit("video-a", state = DownloadState.Downloading)
        assertEquals(Decision.Start, restarted.decision)
        val newToken = restarted.ticket!!.token
        assertNotEquals(firstToken, newToken)

        // 旧协程的延迟 finally 带着旧 token 回来：必须什么都不做
        assertEquals(emptyList<Ticket<String>>(), scheduler.finish("video-a", firstToken))
        assertEquals(1, scheduler.activeCount)
        assertEquals(newToken, scheduler.tokenOf("video-a"))

        // 只有新 token 才能正常收尾
        assertEquals(emptyList<Ticket<String>>(), scheduler.finish("video-a", newToken))
        assertEquals(0, scheduler.activeCount)
        assertNull(scheduler.tokenOf("video-a"))
    }
}
