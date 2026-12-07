// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.logic.network

import android.app.Application
import com.yenaly.han1meviewer.logic.DatabaseRepo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 回归守卫：验证网络层与数据库仓库的类初始化（<clinit>）不依赖提前赋值的 applicationContext。
 *
 * 使用普通 [Application] 而非 HanimeApplication，确保 lateinit 的 applicationContext
 * 未被初始化，借此模拟 R8 混淆后静态初始化提前执行的场景。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class StaticInitClinitTest {

    @Test
    fun `ServiceCreator 和 HanimeNetwork 类加载不触发 UninitializedPropertyAccessException`() {
        val serviceCreatorClass = Class.forName("com.yenaly.han1meviewer.logic.network.ServiceCreator")
        val hanimeNetworkClass = Class.forName("com.yenaly.han1meviewer.logic.network.HanimeNetwork")

        assertNotNull(serviceCreatorClass)
        assertNotNull(hanimeNetworkClass)
        // 调用 rebuildOkHttpClient / rebuildNetwork 的清缓存操作也不应触碰未初始化的 Context
        ServiceCreator.rebuildOkHttpClient()
    }

    @Test
    fun `DatabaseRepo 及其子 object 类加载不触发 UninitializedPropertyAccessException`() {
        val repoClasses = listOf(
            "com.yenaly.han1meviewer.logic.DatabaseRepo",
            "com.yenaly.han1meviewer.logic.DatabaseRepo\$HKeyframe",
            "com.yenaly.han1meviewer.logic.DatabaseRepo\$SearchHistory",
            "com.yenaly.han1meviewer.logic.DatabaseRepo\$HanimeAdvancedSearchRepo",
            "com.yenaly.han1meviewer.logic.DatabaseRepo\$WatchHistory",
            "com.yenaly.han1meviewer.logic.DatabaseRepo\$CheckInRecord",
            "com.yenaly.han1meviewer.logic.DatabaseRepo\$HanimeDownload",
        )
        repoClasses.forEach { className ->
            assertNotNull("类加载不应失败: $className", Class.forName(className))
        }

        assertNull(DatabaseRepo.lastMigrationFailure.value)
        assertTrue(DatabaseRepo.ALL_DATABASE_NAMES.isNotEmpty())
        assertFalse(DatabaseRepo.isMigrationOrCorruptionError(IllegalArgumentException("plain arg error")))
    }
}
