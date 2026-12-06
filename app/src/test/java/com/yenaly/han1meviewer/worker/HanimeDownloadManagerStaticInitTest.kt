/*
 * SPDX-License-Identifier: GPL-3.0-only
 */
package com.yenaly.han1meviewer.worker

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 回归守卫：R8 混淆后 [HanimeDownloadManager] 的 <clinit> 可能早于 Application.onCreate 执行。
 * 此时 lateinit 的 applicationContext 仍未赋值，静态初始化若访问 Context/WorkManager 会直接 FATAL
 * （P6H-1 真机实测：lateinit property applicationContext has not been initialized）。
 *
 * 用普通 [Application] 而不是 HanimeApplication，确保 applicationContext 保持未初始化。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class HanimeDownloadManagerStaticInitTest {

    @Test
    fun classInitialization_doesNotRequireApplicationContext() {
        val clazz = Class.forName("com.yenaly.han1meviewer.worker.HanimeDownloadManager")
        assertNotNull(clazz)
        // 默认值必须在未调用 init() 时可读，且不触发任何 Context 依赖
        assertEquals(0, HanimeDownloadManager.maxConcurrentDownloadCount)
    }
}
