package com.yenaly.han1meviewer.screenshot

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper.captureComponent
import com.yenaly.han1meviewer.ui.component.dialog.GlobalDialogs
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * P0 12 个最高频组件的 Roborazzi 视觉基线测试。
 *
 * 用例内容来自 [componentScreenshotCases]，与 [ComponentDualSkinScreenshotTest] 共用同一份
 * 组件组合与假数据；这里只负责默认皮肤（HYPEROS 亮色）的根容器装配与抓图。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class ComponentScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
        composeRule.mainClock.autoAdvance = false
        clearGlobalDialogs()
    }

    @After
    fun tearDown() {
        clearGlobalDialogs()
    }

    private fun clearGlobalDialogs() {
        GlobalDialogs.queue.value.map { it.id }.forEach(GlobalDialogs::dismiss)
    }

    private fun captureCase(case: ComponentScreenshotCase) {
        case.prepare()
        composeRule.setContent {
            PreviewScaffold {
                case.content()
            }
        }
        composeRule.captureComponent(case.name, inDialog = case.inDialog)
    }

    @Test
    fun capture_hanime_scaffold() {
        captureCase(componentScreenshotCase("01_hanime_scaffold"))
    }

    @Test
    fun capture_hanime_top_app_bar() {
        captureCase(componentScreenshotCase("02_hanime_top_app_bar"))
    }

    @Test
    fun capture_confirm_dialog() {
        captureCase(componentScreenshotCase("03_confirm_dialog"))
    }

    @Test
    fun capture_choice_dialog() {
        captureCase(componentScreenshotCase("04_choice_dialog"))
    }

    @Test
    fun capture_page_content() {
        captureCase(componentScreenshotCase("05_page_content"))
    }

    @Test
    fun capture_empty_content() {
        captureCase(componentScreenshotCase("06_empty_content"))
    }

    @Test
    fun capture_animated_lazy() {
        captureCase(componentScreenshotCase("07_animated_lazy"))
    }

    @Test
    fun capture_setting_items() {
        captureCase(componentScreenshotCase("08_setting_item"))
    }

    @Test
    fun capture_pull_to_refresh_box() {
        captureCase(componentScreenshotCase("09_pull_to_refresh_box"))
    }

    @Test
    fun capture_video_card_item() {
        captureCase(componentScreenshotCase("10_video_card_item"))
    }

    @Test
    fun capture_tag_chip_group() {
        captureCase(componentScreenshotCase("11_tag_chip_group"))
    }

    @Test
    fun capture_global_dialog_host() {
        captureCase(componentScreenshotCase("12_global_dialog_host"))
    }
}
