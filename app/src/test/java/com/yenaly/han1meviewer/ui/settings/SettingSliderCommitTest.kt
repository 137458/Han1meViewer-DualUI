// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.ui.settings

import android.app.Application
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.yenaly.han1meviewer.screenshot.PreviewScaffold
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper
import com.yenaly.han1meviewer.screenshot.SkinHarness
import com.yenaly.han1meviewer.ui.component.settings.SettingSliderItem
import com.yenaly.han1meviewer.ui.coui.page.settings.component.CouiSettingSliderRow
import com.yenaly.han1meviewer.ui.skin.UiSkin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * T-e-57：拖动滑块期间实时更新预览摘要但不得每步落盘；抬手后仅提交一次最终值。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class SettingSliderCommitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
    }

    @Test
    fun `hyperos setting slider previews draft during drag and commits once on release`() {
        val committed = mutableListOf<Int>()
        composeRule.setContent {
            PreviewScaffold {
                SettingSliderItem(
                    title = "Cache",
                    summary = "60s",
                    summaryForValue = { "${it}s" },
                    value = 60,
                    valueRange = 10..300,
                    step = 10,
                    modifier = Modifier.testTag("slider_row"),
                    onValueChange = { committed += it },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("60s").assertIsDisplayed()

        val slider = composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
        slider.performTouchInput {
            down(Offset(left + width * 0.20f, centerY))
            moveTo(Offset(left + width * 0.55f, centerY))
            moveTo(Offset(left + width * 0.85f, centerY))
        }
        composeRule.waitForIdle()
        // 拖动已生效（草稿摘要不再是初始 60s），但尚未落盘
        composeRule.onNodeWithText("60s").assertDoesNotExist()
        assertEquals("dragging mid-flight must not persist every step", emptyList<Int>(), committed)

        slider.performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals("releasing drag must commit once", 1, committed.size)
        assertTrue("committed value must reflect dragged target", committed.single() > 60)
    }

    @Test
    fun `coui setting slider previews draft during drag and commits once on release`() {
        val committed = mutableListOf<Int>()
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiSettingSliderRow(
                    title = "Cache",
                    summary = "60s",
                    summaryForValue = { "${it}s" },
                    value = 60,
                    valueRange = 10..300,
                    step = 10,
                    modifier = Modifier.testTag("slider_row"),
                    onValueChange = { committed += it },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("60s").assertIsDisplayed()

        val slider = composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
        slider.performTouchInput {
            down(Offset(left + width * 0.20f, centerY))
            moveTo(Offset(left + width * 0.55f, centerY))
            moveTo(Offset(left + width * 0.85f, centerY))
        }
        composeRule.waitForIdle()
        // 拖动已生效（草稿摘要不再是初始 60s），但尚未落盘
        composeRule.onNodeWithText("60s").assertDoesNotExist()
        assertEquals("dragging mid-flight must not persist every step", emptyList<Int>(), committed)

        slider.performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals("releasing drag must commit once", 1, committed.size)
        assertTrue("committed value must reflect dragged target", committed.single() > 60)
    }
}
