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

    @Test
    fun `打开界面风格开关后 uiSkin 落为 coloros`() {
        applyUiSkinPreference(true)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(
            "开关开启后 uiSkin 必须是 coloros",
            "coloros",
            AppDataStore.settings.snapshot.appearance.uiSkin,
        )
    }

    @Test
    fun `关闭界面风格开关后 uiSkin 回到 hyperos`() {
        applyUiSkinPreference(true)
        applyUiSkinPreference(false)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(
            "开关关闭后 uiSkin 必须回到 hyperos",
            "hyperos",
            AppDataStore.settings.snapshot.appearance.uiSkin,
        )
    }
}
