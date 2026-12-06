// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.download

import com.yenaly.han1meviewer.worker.DownloadResumePolicy
import com.yenaly.han1meviewer.worker.DownloadResumePolicy.Integrity
import com.yenaly.han1meviewer.worker.DownloadResumePolicy.RangeAction
import com.yenaly.han1meviewer.worker.DownloadResumePolicy.Start
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 断点续传决策测试。
 *
 * 断言覆盖：半成品文件保留并从真实字节数续传、记录与磁盘不一致时的取舍、
 * 服务器忽略 Range（200）与断点不可用（416）的回退、以及完整性校验后的整段重下。
 */
class DownloadResumePolicyTest {

    @Test
    fun `resume continues from the bytes already on disk`() {
        assertEquals(Start.FromOffset(300), DownloadResumePolicy.resolveStart(1_000, 300, 300))
        // 磁盘比数据库记录更靠前（检查点写库有延迟），以磁盘为准，避免重下已落盘的部分
        assertEquals(Start.FromOffset(900), DownloadResumePolicy.resolveStart(2_048, 700, 900))
        assertEquals(Start.FromOffset(1_000), DownloadResumePolicy.resolveStart(4_096, 0, 1_000))
    }

    @Test
    fun `truncated partial file resumes from its real length`() {
        assertEquals(Start.FromOffset(120), DownloadResumePolicy.resolveStart(1_000, 800, 120))
        assertEquals(Start.FromStart, DownloadResumePolicy.resolveStart(1_000, 800, 0))
    }

    @Test
    fun `over-length or already complete targets never resume`() {
        assertEquals(Start.FromStart, DownloadResumePolicy.resolveStart(1_000, 999, 1_200))
        assertEquals(Start.AlreadyComplete, DownloadResumePolicy.resolveStart(1_000, 300, 1_000))
        assertEquals(Start.AlreadyComplete, DownloadResumePolicy.resolveStart(1_000, 1_000, null))
    }

    @Test
    fun `unknown length or missing file information falls back to the record`() {
        assertEquals(Start.LengthUnknown, DownloadResumePolicy.resolveStart(0, 500, 0))
        assertEquals(Start.FromStart, DownloadResumePolicy.resolveStart(1_000, 0, null))
        assertEquals(Start.FromOffset(300), DownloadResumePolicy.resolveStart(1_000, 300, null))
    }

    @Test
    fun `range responses classify server side resume support`() {
        assertEquals(RangeAction.Write, DownloadResumePolicy.classifyRangeResponse(0, 200))
        assertEquals(RangeAction.Write, DownloadResumePolicy.classifyRangeResponse(0, 206))
        assertEquals(RangeAction.Write, DownloadResumePolicy.classifyRangeResponse(512, 206))
        // 服务器忽略 Range 时按 RFC 9110 返回 200 和完整内容，必须放弃断点从头写
        assertEquals(RangeAction.RestartFromZero, DownloadResumePolicy.classifyRangeResponse(512, 200))
        // 断点已不可满足（远端文件变化），先清零再重发不带 Range 的请求
        assertEquals(RangeAction.ReRequestWithoutRange, DownloadResumePolicy.classifyRangeResponse(512, 416))
        assertEquals(RangeAction.Fail, DownloadResumePolicy.classifyRangeResponse(512, 404))
        assertEquals(RangeAction.Fail, DownloadResumePolicy.classifyRangeResponse(0, 500))
    }

    @Test
    fun `integrity check reports short and over length results`() {
        assertEquals(Integrity.Ok, DownloadResumePolicy.checkIntegrity(1_000, 1_000))
        assertEquals(Integrity.Short, DownloadResumePolicy.checkIntegrity(1_000, 999))
        assertEquals(Integrity.Over, DownloadResumePolicy.checkIntegrity(1_000, 1_001))
        assertEquals(Integrity.Unknown, DownloadResumePolicy.checkIntegrity(0, 10))
    }

    @Test
    fun `a bounded number of whole restarts follows an integrity failure`() {
        assertTrue(DownloadResumePolicy.shouldRestartWhole(Integrity.Short, 0))
        assertFalse(
            DownloadResumePolicy.shouldRestartWhole(
                Integrity.Short, DownloadResumePolicy.MAX_FULL_RESTARTS
            )
        )
        assertFalse(DownloadResumePolicy.shouldRestartWhole(Integrity.Ok, 0))
        assertFalse(DownloadResumePolicy.shouldRestartWhole(Integrity.Unknown, 0))
    }
}
