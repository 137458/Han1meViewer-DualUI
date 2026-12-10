// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.coui.component

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper
import com.yenaly.han1meviewer.screenshot.SkinHarness
import com.yenaly.han1meviewer.ui.coui.component.CouiErrorState
import com.yenaly.han1meviewer.ui.skin.UiSkin
import java.net.SocketTimeoutException
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * ColorOS 错误态文案口径：异常不再原样展示，统一映射为本地化文案。
 *
 * 断言的是渲染结果而不是内部实现：原始 message 必须从界面上消失，
 * 换成 [com.yenaly.han1meviewer.util.net.toNetworkErrorMessageRes] 指向的同一句文案。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class CouiErrorStateTextTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
    }

    @Test
    fun `timeout throwable renders localized text instead of raw message`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiErrorState(throwable = SocketTimeoutException("timeout"))
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.home_error_timeout)).assertIsDisplayed()
        composeRule.onNodeWithText("timeout", substring = true).assertDoesNotExist()
    }

    @Test
    fun `explicit message wins over throwable`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiErrorState(message = "自訂文案", throwable = SocketTimeoutException("timeout"))
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("自訂文案").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.home_error_timeout)).assertDoesNotExist()
    }

    @Test
    fun `null throwable falls back to generic load failed text`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiErrorState()
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.load_failed)).assertIsDisplayed()
    }
}
