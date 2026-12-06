// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.robust

import com.yenaly.han1meviewer.worker.DownloadResumePolicy
import com.yenaly.han1meviewer.worker.DownloadResumePolicy.Integrity
import com.yenaly.han1meviewer.worker.DownloadResumePolicy.RangeAction
import com.yenaly.han1meviewer.worker.DownloadResumePolicy.Start
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile

/**
 * 场景二：断点续传故障注入。
 *
 * 用真实临时文件造出「只写了 1024/4096 字节」的半成品，断言续传点、服务器忽略
 * Range 之后的三条回退路径、完整性三态，以及整段重下的次数预算——预算用尽即放弃，
 * 且半成品文件的字节内容自始至终不被删除或改写。
 */
class ResumeDownloadFaultTest {

    private companion object {
        const val TOTAL_BYTES = 4_096
        const val PARTIAL_BYTES = 1_024

        /** 铺满 8KB 的确定性字节序列，用来证明磁盘内容没有被静默改动。 */
        val PAYLOAD = ByteArray(8 * 1_024) { index -> (index % 251).toByte() }
    }

    /** 真实写盘：文件长度就等于实际写入量，不留空洞。 */
    private fun partialDownload(written: Int): File {
        val file = File.createTempFile("p5h1_resume", ".part")
        file.deleteOnExit()
        RandomAccessFile(file, "rw").use { raf ->
            raf.setLength(0)
            raf.write(PAYLOAD, 0, written)
        }
        assertEquals("半成品长度必须等于实际写入量", written.toLong(), file.length())
        return file
    }

    @Test
    fun `半成品文件从磁盘真实字节数续传且字节不被删除`() {
        val file = partialDownload(PARTIAL_BYTES)
        try {
            assertEquals(
                Start.FromOffset(1_024),
                DownloadResumePolicy.resolveStart(
                    expectedLength = TOTAL_BYTES.toLong(),
                    persistedLength = 512L,
                    actualFileLength = file.length(),
                ),
            )
            // 数据库进度落后于磁盘：以磁盘为准，不重下已经落盘的 1024 字节
            assertEquals(
                Start.FromOffset(1_024),
                DownloadResumePolicy.resolveStart(
                    expectedLength = TOTAL_BYTES.toLong(),
                    persistedLength = 900L,
                    actualFileLength = file.length(),
                ),
            )
            // 数据库进度甚至超前（检查点写库后又回退）：仍以磁盘为准
            assertEquals(
                Start.FromOffset(1_024),
                DownloadResumePolicy.resolveStart(
                    expectedLength = TOTAL_BYTES.toLong(),
                    persistedLength = TOTAL_BYTES.toLong(),
                    actualFileLength = file.length(),
                ),
            )

            assertTrue("半成品文件必须保留", file.exists())
            assertEquals(PARTIAL_BYTES.toLong(), file.length())
            assertArrayEquals(PAYLOAD.copyOfRange(0, PARTIAL_BYTES), file.readBytes())
        } finally {
            file.delete()
        }
    }

    @Test
    fun `磁盘超出目标长度整段重下、正好等长直接收尾`() {
        val file = partialDownload(TOTAL_BYTES + 1_024)
        try {
            // 目标变小/换片：已有前缀不可信，只能从头下载
            assertEquals(
                Start.FromStart,
                DownloadResumePolicy.resolveStart(TOTAL_BYTES.toLong(), 0L, file.length()),
            )

            RandomAccessFile(file, "rw").use { raf -> raf.setLength(TOTAL_BYTES.toLong()) }
            assertEquals(TOTAL_BYTES.toLong(), file.length())
            assertEquals(
                Start.AlreadyComplete,
                DownloadResumePolicy.resolveStart(TOTAL_BYTES.toLong(), 0L, file.length()),
            )
            assertEquals(
                Start.LengthUnknown,
                DownloadResumePolicy.resolveStart(0L, 0L, file.length()),
            )
        } finally {
            file.delete()
        }
    }

    @Test
    fun `provider 不报实际长度时回落到持久化进度`() {
        assertEquals(
            Start.FromOffset(PARTIAL_BYTES.toLong()),
            DownloadResumePolicy.resolveStart(TOTAL_BYTES.toLong(), 1_024L, null),
        )
        assertEquals(
            Start.FromStart,
            DownloadResumePolicy.resolveStart(TOTAL_BYTES.toLong(), 0L, null),
        )
        assertEquals(
            Start.AlreadyComplete,
            DownloadResumePolicy.resolveStart(TOTAL_BYTES.toLong(), TOTAL_BYTES.toLong(), null),
        )
    }

    @Test
    fun `服务器忽略 Range、断点不可用与 5xx 的三条回退路径`() {
        // RFC 9110 允许服务端忽略 Range 直接回 200：放弃断点，清空进度从头写
        assertEquals(RangeAction.RestartFromZero, DownloadResumePolicy.classifyRangeResponse(1_024L, 200))
        // 416 Range Not Satisfiable：本轮先清零，再重发不带 Range 的请求
        assertEquals(RangeAction.ReRequestWithoutRange, DownloadResumePolicy.classifyRangeResponse(1_024L, 416))
        // 5xx：不可续传的错误响应
        assertEquals(RangeAction.Fail, DownloadResumePolicy.classifyRangeResponse(1_024L, 500))
        // 正常续传响应
        assertEquals(RangeAction.Write, DownloadResumePolicy.classifyRangeResponse(1_024L, 206))

        // 从头请求（offset == 0）按普通 2xx 判定
        assertEquals(RangeAction.Write, DownloadResumePolicy.classifyRangeResponse(0L, 200))
        assertEquals(RangeAction.Fail, DownloadResumePolicy.classifyRangeResponse(0L, 416))
        assertEquals(RangeAction.Fail, DownloadResumePolicy.classifyRangeResponse(0L, 503))
    }

    @Test
    fun `完整性三态判定与整段重下预算用完即放弃`() {
        val file = partialDownload(PARTIAL_BYTES)
        try {
            assertEquals(
                Integrity.Ok,
                DownloadResumePolicy.checkIntegrity(TOTAL_BYTES.toLong(), TOTAL_BYTES.toLong()),
            )
            assertEquals(
                Integrity.Short,
                DownloadResumePolicy.checkIntegrity(TOTAL_BYTES.toLong(), file.length()),
            )
            assertEquals(
                Integrity.Over,
                DownloadResumePolicy.checkIntegrity(TOTAL_BYTES.toLong(), TOTAL_BYTES.toLong() + 1L),
            )
            assertEquals(
                Integrity.Unknown,
                DownloadResumePolicy.checkIntegrity(0L, file.length()),
            )

            assertEquals(1, DownloadResumePolicy.MAX_FULL_RESTARTS)
            assertFalse(DownloadResumePolicy.shouldRestartWhole(Integrity.Ok, 0))
            assertFalse(DownloadResumePolicy.shouldRestartWhole(Integrity.Unknown, 0))
            assertTrue(DownloadResumePolicy.shouldRestartWhole(Integrity.Short, 0))
            assertTrue(DownloadResumePolicy.shouldRestartWhole(Integrity.Over, 0))

            // 预算只有 1 次：循环必须立刻收敛，不能无限整段重下
            var usedRestarts = 0
            val restartRounds = mutableListOf<Int>()
            while (DownloadResumePolicy.shouldRestartWhole(Integrity.Short, usedRestarts)) {
                usedRestarts += 1
                restartRounds += usedRestarts
                assertTrue("整段重下次数不得超过预算", usedRestarts <= DownloadResumePolicy.MAX_FULL_RESTARTS)
            }
            assertEquals(listOf(1), restartRounds)
            assertFalse(
                DownloadResumePolicy.shouldRestartWhole(Integrity.Short, DownloadResumePolicy.MAX_FULL_RESTARTS),
            )

            // 放弃后仍保留半成品：失败不能演变成静默删文件
            assertTrue("预算用尽后不得删除半成品", file.exists())
            assertEquals(PARTIAL_BYTES.toLong(), file.length())
            assertArrayEquals(PAYLOAD.copyOfRange(0, PARTIAL_BYTES), file.readBytes())
        } finally {
            file.delete()
        }
    }
}
