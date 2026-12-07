// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.worker

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 验证下载队列键（videoCode + quality 复合键）与动态并发槽位门控 [HanimeDownloadManager.DynamicPermitGate]。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HanimeDownloadQueueKeyAndGateTest {

    @Test
    fun `taskKey 区分同影片不同清晰度并保持空清晰度向后兼容`() {
        val hdKey = HanimeDownloadManager.taskKey("12345", "1080P")
        val sdKey = HanimeDownloadManager.taskKey("12345", "720P")
        assertNotEquals(hdKey, sdKey)
        assertEquals("12345_1080P", hdKey)
        assertEquals("12345_720P", sdKey)

        // 清晰度为空时退回 videoCode，保持按 videoCode 查/删的兼容性
        assertEquals("12345", HanimeDownloadManager.taskKey("12345", ""))
        assertEquals("12345", HanimeDownloadManager.taskKey("12345", null))
        assertEquals("12345", HanimeDownloadManager.taskKey("12345", "   "))
    }

    @Test
    fun `DynamicPermitGate 在运行期调大与调小并发上限时不发生旧信号量穿透`() = runTest {
        val gate = HanimeDownloadManager.DynamicPermitGate(initialLimit = 1)
        val started = mutableListOf<String>()
        val holdFirst = CompletableDeferred<Unit>()
        val holdSecond = CompletableDeferred<Unit>()
        val holdThird = CompletableDeferred<Unit>()

        val job1 = launch {
            gate.withPermit {
                started += "t1"
                holdFirst.await()
            }
        }
        val job2 = launch {
            gate.withPermit {
                started += "t2"
                holdSecond.await()
            }
        }
        val job3 = launch {
            gate.withPermit {
                started += "t3"
                holdThird.await()
            }
        }

        advanceUntilIdle()
        assertEquals(listOf("t1"), started)
        assertEquals(1, gate.activePermits)

        // 上限调大到 2：仅放行 t2，t3 继续等待
        gate.setLimit(2)
        advanceUntilIdle()
        assertEquals(listOf("t1", "t2"), started)
        assertEquals(2, gate.activePermits)

        // 运行期把上限调小到 1：在途 t1、t2 仍归属同一个 gate 计数（activePermits == 2），
        // 即使 t1 释放后 activePermits 仍为 1，因此 t3 不会越过新上限 1 提前启动
        gate.setLimit(1)
        holdFirst.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, gate.activePermits)
        assertEquals(listOf("t1", "t2"), started)

        // 当 t2 也释放后，activePermits 降为 0，t3 才能获得唯一的槽位
        holdSecond.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("t1", "t2", "t3"), started)
        assertEquals(1, gate.activePermits)

        holdThird.complete(Unit)
        advanceUntilIdle()
        assertEquals(0, gate.activePermits)
        assertTrue(job1.isCompleted && job2.isCompleted && job3.isCompleted)
    }
}
