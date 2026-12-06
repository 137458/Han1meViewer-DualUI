// SPDX-License-Identifier: Apache-2.0

package com.yenaly.han1meviewer.coui.p4h3

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.WatchHistoryEntity
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper
import com.yenaly.han1meviewer.screenshot.SkinHarness
import com.yenaly.han1meviewer.ui.coui.component.CouiAlertDialog
import com.yenaly.han1meviewer.ui.coui.component.CouiBarItem
import com.yenaly.han1meviewer.ui.coui.component.CouiCard
import com.yenaly.han1meviewer.ui.coui.component.CouiChipRow
import com.yenaly.han1meviewer.ui.coui.component.CouiErrorState
import com.yenaly.han1meviewer.ui.coui.component.CouiFloatingBar
import com.yenaly.han1meviewer.ui.coui.component.CouiScaffold
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingGroup
import com.yenaly.han1meviewer.ui.coui.component.CouiSettingRow
import com.yenaly.han1meviewer.ui.coui.component.CouiTag
import com.yenaly.han1meviewer.ui.coui.page.library.CouiHistoryRow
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
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back

/**
 * P4H-3 无障碍抽样：可点击控件的真实触达区与 TalkBack 标签。
 *
 * 说明：
 * - 抽的是 ui/coui 下 C0 组件与真实页面里的行卡/图标按钮，逐条断言实测尺寸而不是"节点存在"。
 * - 固定跑 **API 33**：本工程的 COUI 组件在 API 34 起换用库自带玻璃材质组件
 *   （ChipTabRow / NavigationBar / TopAppBarButton），几何由库固定，项目无法改；
 *   API 31~33 走项目自有的平板/实心降级分支，是本轮能修、也必须回归的那一支。
 * - 尺寸取 getUnclippedBoundsInRoot() 的 dp 实测值，允许 0.5dp 的像素取整误差。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class CouiAccessibilityTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        ScreenshotTestHelper.initTestEnvironment()
    }

    /** 触达区断言：宽高都要够，失败消息里带实测值，便于直接定位控件。 */
    private fun SemanticsNodeInteraction.assertTouchTarget(case: String, minDp: Float = MIN_TOUCH_DP) {
        val bounds = getUnclippedBoundsInRoot()
        // DpRect 的 width/height 是 androidx.compose.ui.unit 里的顶层扩展，这里直接用端点相减，避免多引一层扩展。
        val width = (bounds.right - bounds.left).value
        val height = (bounds.bottom - bounds.top).value
        assertTrue(
            "$case 触达区不足 ${minDp}dp：实测 ${width}dp × ${height}dp",
            width + DP_TOLERANCE >= minDp && height + DP_TOLERANCE >= minDp,
        )
    }

    /** 合并语义后的可点节点：既能命中文本，又确实是点击目标。 */
    private fun clickableWithText(text: String): SemanticsNodeInteraction =
        composeRule.onNode(hasText(text) and hasClickAction())

    // ---- 设置行 ----

    @Test
    fun `coui setting row click area is at least 48dp`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiSettingGroup(title = "通用") {
                    CouiSettingRow(title = "外观设置", onClick = {})
                }
            }
        }
        clickableWithText("外观设置").assertTouchTarget("CouiSettingRow")
    }

    // ---- 标签与分类栏 ----

    @Test
    fun `coui tag click area is at least 48dp`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiTag(text = "标签", selected = false, onClick = {})
            }
        }
        clickableWithText("标签").assertTouchTarget("CouiTag")
    }

    @Test
    fun `coui tag exposes selected semantics`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiTag(text = "已选标签", selected = true, onClick = {})
            }
        }
        composeRule.onNodeWithText("已选标签")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
    }

    @Test
    fun `coui chip row single chip click area is at least 48dp`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiChipRow(items = listOf("全部"), selectedIndex = 0, onSelect = {})
            }
        }
        clickableWithText("全部").assertTouchTarget("CouiChipRow 单个 chip")
    }

    @Test
    fun `coui chip row selection semantics follows selected index`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiChipRow(items = listOf("已选", "未选"), selectedIndex = 0, onSelect = {})
            }
        }
        composeRule.onNodeWithText("已选")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
        composeRule.onNodeWithText("未选")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
    }

    // ---- 悬浮栏 ----

    @Test
    fun `coui floating bar item click area is at least 48dp`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiFloatingBar(
                    items = listOf(
                        CouiBarItem("home", "首页", MiuixIcons.Regular.Back),
                        CouiBarItem("mine", "我的", MiuixIcons.Regular.Back),
                    ),
                    selectedKey = "home",
                    onSelect = {},
                )
            }
        }
        clickableWithText("首页").assertTouchTarget("CouiFloatingBar 单个 item")
        clickableWithText("我的").assertTouchTarget("CouiFloatingBar 单个 item")
    }

    @Test
    fun `coui floating bar item exposes selected semantics and label`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiFloatingBar(
                    items = listOf(
                        CouiBarItem("home", "首页", MiuixIcons.Regular.Back),
                        CouiBarItem("mine", "我的", MiuixIcons.Regular.Back),
                    ),
                    selectedKey = "mine",
                    onSelect = {},
                )
            }
        }
        composeRule.onNodeWithText("我的")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
    }

    // ---- 顶栏返回按钮 ----

    // sdk 31：TopAppBar 在 API ≥ 33 走 COUI 渐变材质，Robolectric 的 SkSL 不支持 layout(color)，
    // 只能在 < 33 的实心分支上测量几何，这与 min.sdk=31 真机路径一致。
    @Test
    @Config(sdk = [31])
    fun `coui scaffold back button click area is at least 48dp`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiScaffold(title = "标题", onBack = {}) { inner ->
                    Box(Modifier.padding(inner).fillMaxSize())
                }
            }
        }
        composeRule.onNodeWithContentDescription("返回").assertTouchTarget("CouiScaffold 返回按钮")
    }

    @Test
    @Config(sdk = [31])
    fun `coui scaffold back button has non blank default description`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiScaffold(title = "标题", onBack = {}) { inner ->
                    Box(Modifier.padding(inner).fillMaxSize())
                }
            }
        }
        val descriptions = composeRule.onNodeWithContentDescription("返回")
            .fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription]
        assertTrue("返回按钮缺少 contentDescription", descriptions.isNotEmpty())
        assertTrue("返回按钮 contentDescription 为空白：$descriptions", descriptions.any { it.isNotBlank() })
    }

    @Test
    @Config(sdk = [31])
    fun `coui scaffold back button uses provided description`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiScaffold(
                    title = "搜索结果",
                    onBack = {},
                    backContentDescription = "退出搜索",
                ) { inner ->
                    Box(Modifier.padding(inner).fillMaxSize())
                }
            }
        }
        composeRule.onNodeWithContentDescription("退出搜索").assertTouchTarget("CouiScaffold 自定义标签的返回按钮")
    }

    // ---- 卡片 / 错误态 ----

    @Test
    fun `coui clickable card click area is at least 48dp`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiCard(onClick = {}) {
                    Text(text = "可点卡片", kind = CouiTextKind.ItemTitle)
                }
            }
        }
        clickableWithText("可点卡片").assertTouchTarget("CouiCard(onClick)")
    }

    @Test
    fun `coui error state retry button click area is at least 48dp`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiErrorState(message = "网络错误", onRetry = {})
            }
        }
        clickableWithText("重试").assertTouchTarget("CouiErrorState 重试按钮")
    }

    // ---- 真实页面里的行卡与图标按钮 ----

    @Test
    fun `coui watch history row click area is at least 48dp`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                Box(Modifier.fillMaxSize()) {
                    CouiHistoryRow(
                        history = historyEntity(),
                        onClick = {},
                        onDelete = {},
                    )
                }
            }
        }
        composeRule.onNode(hasText(HISTORY_TITLE) and hasClickAction())
            .assertTouchTarget("CouiHistoryRow 行卡")
    }

    @Test
    fun `coui watch history delete action click area is at least 48dp`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                Box(Modifier.fillMaxSize()) {
                    CouiHistoryRow(
                        history = historyEntity(),
                        onClick = {},
                        onDelete = {},
                    )
                }
            }
        }
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.onNodeWithContentDescription(context.getString(R.string.delete_history))
            .assertTouchTarget("历史行尾删除按钮")
    }

    // ---- 确认弹窗 ----

    /**
     * 弹窗按钮的几何由 COUI 库固定（CouiDialogDefaults.buttonHeight = 44dp、横向内边距 12dp），
     * 项目侧只能给文案与回调，无法把按钮撑到 48dp；这里断言库契约下限 44dp，
     * 48dp 差距作为降级点在 P4H 报告中登记。
     *
     * 固定 API 31：COUI 的弹窗材质（RuntimeShader）只在 API 33+ 启用，
     * 31 走无材质的降级实现，是本用例能在 Robolectric 里稳定渲染的那一支。
     */
    @Test
    @Config(sdk = [31])
    fun `coui alert dialog action buttons meet dialog min height`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiAlertDialog(
                    visible = true,
                    title = "确认操作",
                    message = "删除后不可恢复",
                    confirmText = "确定",
                    onConfirm = {},
                    dismissText = "取消",
                    onDismiss = {},
                )
            }
        }
        clickableWithText("确定").assertTouchTarget("CouiAlertDialog 确认按钮", minDp = DIALOG_BUTTON_MIN_DP)
        clickableWithText("取消").assertTouchTarget("CouiAlertDialog 取消按钮", minDp = DIALOG_BUTTON_MIN_DP)
    }

    @Test
    fun `dashboard style clickable row keeps title text for talkback`() {
        composeRule.setContent {
            SkinHarness(skin = UiSkin.COLOROS) {
                CouiSettingGroup(title = "通用") {
                    CouiSettingRow(title = "清理缓存", summary = "占用 12 MB", onClick = {})
                }
            }
        }
        val node = clickableWithText("清理缓存")
        node.assertTouchTarget("CouiSettingRow（带副标题）")
        // TalkBack 读的是合并语义里的标题文案，这里确认文案没有被 clearAndSetSemantics 抹掉。
        assertEquals(1, node.fetchSemanticsNode().config[SemanticsProperties.Text].count { it.text == "清理缓存" })
    }

    private fun historyEntity(): WatchHistoryEntity = WatchHistoryEntity(
        coverUrl = HISTORY_COVER_URL,
        title = HISTORY_TITLE,
        releaseDate = 0L,
        watchDate = 0L,
        videoCode = "P4H3",
    )

    private companion object {
        /** Android 无障碍最小触达尺寸。 */
        const val MIN_TOUCH_DP = 48f

        /** COUI 弹窗按钮高度（CouiDialogDefaults.buttonHeight）。 */
        const val DIALOG_BUTTON_MIN_DP = 44f

        /** dp 与像素取整带来的容许误差。 */
        const val DP_TOLERANCE = 0.5f

        const val HISTORY_TITLE = "示例历史标题"
        const val HISTORY_COVER_URL = "https://example.com/cover.jpg"
    }
}
