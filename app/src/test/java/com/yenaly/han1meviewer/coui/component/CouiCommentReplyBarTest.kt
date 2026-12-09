package com.yenaly.han1meviewer.coui.component

import android.app.Application
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.input.TextFieldValue
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper
import com.yenaly.han1meviewer.screenshot.SkinHarness
import com.yenaly.han1meviewer.ui.coui.component.CouiCommentReplyBar
import com.yenaly.han1meviewer.ui.skin.UiSkin
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * ColorOS 回复条的焦点回归。
 *
 * 固定跑 API 33：API 34 的 COUI MessageInputBar 依赖 AGSL RuntimeShader，
 * Robolectric 无法编译；降级分支与应用层共用同一个 FocusRequester 焦点桥接。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class CouiCommentReplyBarTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
    }

    @Test
    fun `floating reply bar focuses its text field on appear`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiCommentReplyBar(
                    text = TextFieldValue(""),
                    onTextChange = {},
                    onSend = {},
                    placeholder = "回复",
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(hasSetTextAction()).assertIsFocused()
    }
}
