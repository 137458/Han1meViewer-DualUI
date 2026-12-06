package com.yenaly.han1meviewer.ui.settings

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.yenaly.han1meviewer.logic.prefs.AppDataStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * P1-06：外观设置「界面风格」开关的写入契约。
 *
 * 断言目标是 AppDataStore 里的真实值变化（业务输出），不是"点击回调是否被调用"。
 * 用例先等首读快照就绪（与 HInitializer 预加载时序一致），避免首读结果回写覆盖本次写入。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class UiSkinPreferenceTest {

    @Before
    fun setUp() {
        AppDataStore.init(ApplicationProvider.getApplicationContext<Application>())
        runBlocking { AppDataStore.awaitReady() }
        shadowOf(Looper.getMainLooper()).idle()
    }

    /**
     * DataStore 写入经 Main.immediate + IO 多次派发，单次 idle() 不足以排空。
     * 这里逐次 idle 主线程并等待内存快照落到期望值，最多 5 秒。
     */
    private fun awaitUiSkin(expected: String) {
        val deadline = System.currentTimeMillis() + 5_000
        while (AppDataStore.settings.snapshot.appearance.uiSkin != expected) {
            check(System.currentTimeMillis() < deadline) {
                "等待 uiSkin 变为 $expected 超时，当前值 ${AppDataStore.settings.snapshot.appearance.uiSkin}"
            }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
    }

    @Test
    fun `打开界面风格开关后 uiSkin 落为 coloros`() {
        applyUiSkinPreference(true)
        awaitUiSkin("coloros")

        assertEquals(
            "开关开启后 uiSkin 必须是 coloros",
            "coloros",
            AppDataStore.settings.snapshot.appearance.uiSkin,
        )
    }

    @Test
    fun `关闭界面风格开关后 uiSkin 回到 hyperos`() {
        applyUiSkinPreference(true)
        awaitUiSkin("coloros")
        applyUiSkinPreference(false)
        awaitUiSkin("hyperos")

        assertEquals(
            "开关关闭后 uiSkin 必须回到 hyperos",
            "hyperos",
            AppDataStore.settings.snapshot.appearance.uiSkin,
        )
    }
}