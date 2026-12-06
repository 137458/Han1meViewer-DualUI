package com.yenaly.han1meviewer.screenshot

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper.captureComponent
import com.yenaly.han1meviewer.ui.component.dialog.GlobalDialogs
import com.yenaly.han1meviewer.ui.skin.UiSkin
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 组件截图的皮肤变体：同一份组件组合与假数据，换 [SkinHarness] 的皮肤与明暗。
 *
 * 默认基线（HYPEROS 亮色）由 [ComponentScreenshotTest] 产出；这里补
 * COLOROS 亮色 12 张（13~24）与 HYPEROS 暗色 4 张（25~28）。
 *
 * 用例内容取自 [componentScreenshotCases]，组件组合不会与默认基线漂移；
 * 根容器用 [SkinHarness]，并按 [PreviewScaffold] 内 ComponentPreview 的既有留白补 16dp
 * 内边距，使两张图只差皮肤令牌与明暗。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class ComponentDualSkinScreenshotTest {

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

    private fun captureSkinCase(
        caseName: String,
        baselineName: String,
        skin: UiSkin,
        dark: Boolean,
    ) {
        val case = componentScreenshotCase(caseName)
        case.prepare()
        composeRule.setContent {
            SkinHarness(skin = skin, dark = dark) {
                Box(modifier = Modifier.padding(16.dp)) {
                    case.content()
                }
            }
        }
        composeRule.captureComponent(baselineName, inDialog = case.inDialog)
    }

    // ---- COLOROS 亮色（13~24）：皮肤分支 / COUI 令牌在亮色下的回归 ----

    @Test
    fun capture_coloros_light_hanime_scaffold() {
        captureSkinCase("01_hanime_scaffold", "13_hanime_scaffold_coloros", UiSkin.COLOROS, dark = false)
    }

    @Test
    fun capture_coloros_light_hanime_top_app_bar() {
        captureSkinCase("02_hanime_top_app_bar", "14_hanime_top_app_bar_coloros", UiSkin.COLOROS, dark = false)
    }

    @Test
    fun capture_coloros_light_confirm_dialog() {
        captureSkinCase("03_confirm_dialog", "15_confirm_dialog_coloros", UiSkin.COLOROS, dark = false)
    }

    @Test
    fun capture_coloros_light_choice_dialog() {
        captureSkinCase("04_choice_dialog", "16_choice_dialog_coloros", UiSkin.COLOROS, dark = false)
    }

    @Test
    fun capture_coloros_light_page_content() {
        captureSkinCase("05_page_content", "17_page_content_coloros", UiSkin.COLOROS, dark = false)
    }

    @Test
    fun capture_coloros_light_empty_content() {
        captureSkinCase("06_empty_content", "18_empty_content_coloros", UiSkin.COLOROS, dark = false)
    }

    @Test
    fun capture_coloros_light_animated_lazy() {
        captureSkinCase("07_animated_lazy", "19_animated_lazy_coloros", UiSkin.COLOROS, dark = false)
    }

    @Test
    fun capture_coloros_light_setting_items() {
        captureSkinCase("08_setting_item", "20_setting_item_coloros", UiSkin.COLOROS, dark = false)
    }

    @Test
    fun capture_coloros_light_pull_to_refresh_box() {
        captureSkinCase(
            "09_pull_to_refresh_box",
            "21_pull_to_refresh_box_coloros",
            UiSkin.COLOROS,
            dark = false,
        )
    }

    @Test
    fun capture_coloros_light_video_card_item() {
        captureSkinCase("10_video_card_item", "22_video_card_item_coloros", UiSkin.COLOROS, dark = false)
    }

    @Test
    fun capture_coloros_light_tag_chip_group() {
        captureSkinCase("11_tag_chip_group", "23_tag_chip_group_coloros", UiSkin.COLOROS, dark = false)
    }

    @Test
    fun capture_coloros_light_global_dialog_host() {
        captureSkinCase(
            "12_global_dialog_host",
            "24_global_dialog_host_coloros",
            UiSkin.COLOROS,
            dark = false,
        )
    }

    // ---- HYPEROS 暗色（25~28）：Miuix 深色令牌在组件上的回归 ----

    @Test
    fun capture_hyperos_dark_hanime_scaffold() {
        captureSkinCase("01_hanime_scaffold", "25_hanime_scaffold_dark", UiSkin.HYPEROS, dark = true)
    }

    @Test
    fun capture_hyperos_dark_hanime_top_app_bar() {
        captureSkinCase("02_hanime_top_app_bar", "26_hanime_top_app_bar_dark", UiSkin.HYPEROS, dark = true)
    }

    @Test
    fun capture_hyperos_dark_video_card_item() {
        captureSkinCase("10_video_card_item", "27_video_card_item_dark", UiSkin.HYPEROS, dark = true)
    }

    @Test
    fun capture_hyperos_dark_tag_chip_group() {
        captureSkinCase("11_tag_chip_group", "28_tag_chip_group_dark", UiSkin.HYPEROS, dark = true)
    }
}
