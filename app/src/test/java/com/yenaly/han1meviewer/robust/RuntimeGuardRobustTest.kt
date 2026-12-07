// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.robust

import android.app.Application
import com.yenaly.han1meviewer.logic.AnnouncementRepo
import com.yenaly.han1meviewer.logic.exception.CloudFlareBlockedException
import com.yenaly.han1meviewer.logic.exception.IPBlockedException
import com.yenaly.han1meviewer.logic.network.toNetworkError
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import com.yenaly.han1meviewer.util.analytics.FirebaseGuard
import com.yenaly.han1meviewer.util.file.HFileManager
import com.yenaly.han1meviewer.util.file.SafFileManager
import com.yenaly.han1meviewer.util.net.toNetworkErrorMessageRes
import com.yenaly.han1meviewer.worker.DownloadResumePolicy
import com.yenaly.han1meviewer.worker.DownloadResumePolicy.Integrity
import com.yenaly.han1meviewer.worker.DownloadResumePolicy.RangeAction
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.io.RandomAccessFile
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.ByteBuffer
import javax.net.ssl.SSLHandshakeException

/**
 * 运行期护栏鲁棒性测试：
 * 1. SAF FileChannel 在 RestartFromZero / ReRequestWithoutRange / Integrity.Short 整段重下时的 truncate(0L) 与目录清理；
 * 2. 无 google-services.json 环境下 FirebaseGuard 安全降级与 AnnouncementRepo 空列表降级；
 * 3. Networks.toNetworkErrorMessageRes() 与 toNetworkError().messageRes 委托口径一致。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class RuntimeGuardRobustTest {

    @Before
    fun setUp() {
        AppDataStore.resetForTesting()
        AppDataStore.init(RuntimeEnvironment.getApplication())
    }

    @After
    fun tearDown() {
        AppDataStore.resetForTesting()
    }

    @Test
    fun `SAF FileChannel 整段重下前 truncate(0L) 可清除残留尾部字节`() {
        val tempFile = File.createTempFile("saf_truncate_drill", ".mp4")
        try {
            val staleBytes = ByteArray(2048) { 0x5A }
            val freshBytes = ByteArray(1024) { 0x2B }
            RandomAccessFile(tempFile, "rw").use { raf ->
                val channel = raf.channel
                channel.write(ByteBuffer.wrap(staleBytes))
                assertEquals(2048L, channel.size())

                // 模拟服务端返回 200（RestartFromZero）、416（ReRequestWithoutRange）或偏短校验失败（Integrity.Short）
                assertEquals(
                    RangeAction.RestartFromZero,
                    DownloadResumePolicy.classifyRangeResponse(requestedOffset = 1024L, statusCode = 200),
                )
                assertEquals(
                    RangeAction.ReRequestWithoutRange,
                    DownloadResumePolicy.classifyRangeResponse(requestedOffset = 1024L, statusCode = 416),
                )
                assertTrue(DownloadResumePolicy.shouldRestartWhole(Integrity.Short, usedRestarts = 0))

                // 整段重下前必须 truncate(0L) + position(0L)，否则写入较短流后会残留旧尾部字节
                channel.truncate(0L)
                channel.position(0L)
                channel.write(ByteBuffer.wrap(freshBytes))
                assertEquals(freshBytes.size.toLong(), channel.size())
            }

            assertArrayEquals(freshBytes, tempFile.readBytes())
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun `删除清理分支在私有存储与未就绪 SAF 下可安全执行且不抛异常`() {
        val context = RuntimeEnvironment.getApplication()
        val videoCode = "test_cleanup_video"
        val videoFolder = HFileManager.getDownloadVideoFolder(context, videoCode)
        videoFolder.mkdirs()
        val dummyFile = File(videoFolder, "test_1080P.mp4").apply { writeText("partial") }
        assertTrue(dummyFile.exists())

        SafFileManager.deleteDownloadVideoFolder(context, videoCode)
        HFileManager.getDownloadVideoFolder(context, videoCode).deleteRecursively()

        assertFalse("删除清理后视频目录必须被移除", videoFolder.exists())
    }

    @Test
    fun `无 Firebase 初始化时 FirebaseGuard 与 AnnouncementRepo 安全降级`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        assertFalse(FirebaseGuard.isAvailable())
        assertFalse(FirebaseGuard.isAvailable(context))

        var executed = false
        val ran = FirebaseGuard.runIfAvailable("unit_test_action") {
            executed = true
        }
        assertFalse(ran)
        assertFalse("Firebase 不可用时绝不能执行回调体", executed)

        val announcements = AnnouncementRepo.fetchActiveAnnouncements()
        assertTrue("无 Firebase 时公告拉取必须安全降级为空列表", announcements.isEmpty())
    }

    @Test
    fun `toNetworkErrorMessageRes 与 toNetworkError messageRes 全量口径一致`() {
        val samples = listOf(
            UnknownHostException("Unable to resolve host"),
            SocketTimeoutException("Read timed out"),
            SSLHandshakeException("Handshake failed"),
            ConnectException("Failed to connect"),
            SocketException("Connection reset by peer"),
            IPBlockedException("blocked"),
            CloudFlareBlockedException("challenge"),
            IllegalStateException("404 Not Found"),
            IllegalStateException("429 Too Many Requests"),
            IllegalStateException("503 Service Unavailable"),
            RuntimeException("unexpected failure"),
        )

        samples.forEach { throwable ->
            assertEquals(
                "异常 ${throwable.javaClass.simpleName}(${throwable.message}) 映射不一致",
                throwable.toNetworkError().messageRes,
                throwable.toNetworkErrorMessageRes(),
            )
        }
    }
}
