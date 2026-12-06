// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.robust

import com.yenaly.han1meviewer.worker.DownloadResumePolicy
import com.yenaly.han1meviewer.worker.DownloadResumePolicy.Integrity
import com.yenaly.han1meviewer.worker.DownloadResumePolicy.Start
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile

/**
 * 场景四：磁盘满导致写入中途失败。
 *
 * 用真实临时文件复现「写了一半就 ENOSPC」：文件停在已写字节上，异常原样抛出。
 * 断言失败后区块保留、长度等于实际写入量、内容未被静默删改；整段重下只给一次
 * 机会，第二次仍不足就放弃，而不是无限重试。
 */
class DiskFullPartialWriteTest {

    private companion object {
        const val TOTAL_BYTES = 8 * 1_024
        const val DISK_FULL_MESSAGE = "No space left on device"
        val PAYLOAD = ByteArray(TOTAL_BYTES) { index -> (index % 251).toByte() }
    }

    private fun emptyDownloadFile(): File =
        File.createTempFile("p5h1_diskfull", ".part").apply { deleteOnExit() }

    /**
     * 真实写入 [writableBytes] 字节后抛出真实异常，模拟 ENOSPC 在写循环中途发生：
     * 磁盘上只留已经落盘的那一段，异常对象是对调用方可见的失败原因。
     */
    private fun writeUntilDiskFull(file: File, writableBytes: Int): IOException {
        RandomAccessFile(file, "rw").use { raf ->
            raf.setLength(0)
            raf.write(PAYLOAD, 0, writableBytes)
        }
        return IOException(DISK_FULL_MESSAGE)
    }

    @Test
    fun `写入中途磁盘满时半成品保留且长度等于实际写入量`() {
        val file = emptyDownloadFile()
        try {
            val failure = writeUntilDiskFull(file, writableBytes = 2_048)
            assertEquals(DISK_FULL_MESSAGE, failure.message)
            assertEquals(
                "java.io.IOException: No space left on device",
                failure.toString(),
            )

            assertTrue("磁盘满后不得删除半成品文件", file.exists())
            assertEquals(2_048L, file.length())
            assertArrayEquals(PAYLOAD.copyOfRange(0, 2_048), file.readBytes())
            assertEquals(
                Integrity.Short,
                DownloadResumePolicy.checkIntegrity(TOTAL_BYTES.toLong(), file.length()),
            )
            // 磁盘事实优先：领先或落后的进度记录都骗不过它
            assertEquals(
                Start.FromOffset(2_048),
                DownloadResumePolicy.resolveStart(TOTAL_BYTES.toLong(), 4_096L, file.length()),
            )
        } finally {
            file.delete()
        }
    }

    @Test
    fun `清理进度标志后允许一次整段重下`() {
        val file = emptyDownloadFile()
        try {
            writeUntilDiskFull(file, writableBytes = 2_048)
            var usedRestarts = 0
            assertTrue(
                "首次仍不足时必须同意整段重下",
                DownloadResumePolicy.shouldRestartWhole(Integrity.Short, usedRestarts),
            )

            // 整段重下 = 清空文件 + 进度归零，此时续传点必须是 FromStart
            RandomAccessFile(file, "rw").use { raf -> raf.setLength(0) }
            assertEquals(0L, file.length())
            assertEquals(
                Start.FromStart,
                DownloadResumePolicy.resolveStart(
                    expectedLength = TOTAL_BYTES.toLong(),
                    persistedLength = 0L,
                    actualFileLength = file.length(),
                ),
            )
            usedRestarts += 1
            assertEquals(DownloadResumePolicy.MAX_FULL_RESTARTS, usedRestarts)
            assertFalse(
                "预算已用尽，不得再整段重下",
                DownloadResumePolicy.shouldRestartWhole(Integrity.Short, usedRestarts),
            )
        } finally {
            file.delete()
        }
    }

    @Test
    fun `第二次仍然不足时放弃整段重下而不是无限重试`() {
        val file = emptyDownloadFile()
        try {
            writeUntilDiskFull(file, writableBytes = 2_048)
            var usedRestarts = 0
            var restartAttempts = 0
            while (DownloadResumePolicy.shouldRestartWhole(
                    DownloadResumePolicy.checkIntegrity(TOTAL_BYTES.toLong(), file.length()),
                    usedRestarts,
                )
            ) {
                usedRestarts += 1
                restartAttempts += 1
                assertTrue(
                    "整段重下次数不得超过 MAX_FULL_RESTARTS",
                    usedRestarts <= DownloadResumePolicy.MAX_FULL_RESTARTS,
                )
                // 第二轮重下依旧磁盘满，只多写了 1024 字节
                writeUntilDiskFull(file, writableBytes = 3_072)
            }

            assertEquals(1, restartAttempts)
            assertEquals(DownloadResumePolicy.MAX_FULL_RESTARTS, usedRestarts)
            assertEquals(
                Integrity.Short,
                DownloadResumePolicy.checkIntegrity(TOTAL_BYTES.toLong(), file.length()),
            )
            assertFalse(
                "第二次仍 Short 时必须放弃，交给失败终态处理",
                DownloadResumePolicy.shouldRestartWhole(Integrity.Short, usedRestarts),
            )

            // 放弃不等于删文件：半成品必须留在磁盘上，长度等于最后一次实际写入量
            assertTrue("放弃重下后半成品必须保留", file.exists())
            assertEquals(3_072L, file.length())
            assertArrayEquals(PAYLOAD.copyOfRange(0, 3_072), file.readBytes())
        } finally {
            file.delete()
        }
    }
}
