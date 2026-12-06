package com.yenaly.han1meviewer.screenshot

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.screenshot.ScreenshotTestHelper.captureComponent
import com.yenaly.han1meviewer.ui.component.content.EmptyContent
import com.yenaly.han1meviewer.ui.component.content.ErrorContent
import com.yenaly.han1meviewer.ui.component.dialog.ChoiceDialog
import com.yenaly.han1meviewer.ui.component.dialog.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.dialog.GlobalDialogs
import com.yenaly.han1meviewer.ui.component.list.PageContent
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 三态内容与弹窗的边界视觉基线：超长中文文案、含 URL 的正文、放大字体缩放、多选项列表。
 *
 * 这些用例只负责把边界状态忠实渲染出来，不做断言——真正要暴露的是「文字被裁切 / 重叠 /
 * 溢出容器」这类只有看图才知道的问题。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi", application = Application::class)
class EdgeCaseScreenshotTest {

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

    /** 与 [ComponentScreenshotTest] 相同的 380x560 组件画布，便于与既有基线对照。 */
    private fun render(content: @Composable () -> Unit) {
        composeRule.setContent {
            PreviewScaffold {
                Box(modifier = Modifier.size(width = 380.dp, height = 560.dp)) {
                    content()
                }
            }
        }
    }

    /**
     * 只放大字体缩放（等价于系统「字体大小」调到最大），density 沿用宿主，
     * 因此 dp 尺寸不变、只有 sp 文本被放大。
     */
    private fun renderWithFontScale(fontScale: Float, content: @Composable () -> Unit) {
        composeRule.setContent {
            PreviewScaffold {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(base.density, fontScale),
                ) {
                    Box(modifier = Modifier.size(width = 380.dp, height = 560.dp)) {
                        content()
                    }
                }
            }
        }
    }

    @Test
    fun capture_page_content_long_text_font200() {
        renderWithFontScale(2.0f) {
            PageContent(
                isLoading = false,
                isError = false,
                isEmpty = true,
                loadingMessage = "",
                emptyHint = LONG_EMPTY_HINT,
            ) {}
        }
        composeRule.captureComponent("40_page_content_long_text_font200")
    }

    @Test
    fun capture_error_content_long_text() {
        render {
            ErrorContent(
                title = "加载失败（线路不可用）",
                message = LONG_ERROR_MESSAGE,
                onRetry = {},
                retryText = "重试一次（会重新建立连接并清空本地缓存）",
            )
        }
        composeRule.captureComponent("41_error_content_long_text")
    }

    @Test
    fun capture_empty_content_font300() {
        renderWithFontScale(3.0f) {
            EmptyContent(
                hint = "这里还没有任何收藏",
                subHint = "去首页逛逛，看到喜欢的就收进来吧",
            )
        }
        composeRule.captureComponent("42_empty_content_font300")
    }

    @Test
    fun capture_confirm_dialog_long_text() {
        composeRule.setContent {
            PreviewScaffold {
                ConfirmDialog(
                    visible = true,
                    title = LONG_CONFIRM_TITLE,
                    message = LONG_CONFIRM_MESSAGE,
                    confirmText = "确认删除（不可撤销）",
                    dismissText = "我再想想，先不要删",
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.captureComponent("43_confirm_dialog_long_text", inDialog = true)
    }

    @Test
    fun capture_choice_dialog_many_options() {
        composeRule.setContent {
            PreviewScaffold {
                ChoiceDialog(
                    title = "选择播放线路",
                    options = LONG_CHOICES,
                    selectedValue = "line3",
                    onDismiss = {},
                    onSelect = {},
                    visible = true,
                )
            }
        }
        composeRule.captureComponent("44_choice_dialog_many_options", inDialog = true)
    }

    private companion object {

        /** 251 字，含一个带查询串的真实结构 URL，用于观察空态长文案的高度溢出。 */
        const val LONG_EMPTY_HINT: String =
            "这里空空如也。可能是网络抖了一下，也可能是服务器正在维护；你可以先下拉刷新一次，" +
                "或者去设置里换一条线路再试。如果刷新之后还是什么都没有，请把下面这个链接复制到浏览器里打开，" +
                "看看能不能拿到完整响应：https://han1me.vip/api/v1/playlists?page=1&illust_no=0" +
                "&sort=latest_update&time=1686840000000 若浏览器同样打不开，说明问题出在网络层而不是客户端解析；" +
                "若浏览器能打开而这里仍然空白，请把这条提示连同调试信息一起反馈。"

        /** 多行异常信息，包含堆栈片段与 URL，用于观察错误正文与长按钮文案的纵向挤压。 */
        const val LONG_ERROR_MESSAGE: String =
            "java.net.SocketTimeoutException: Failed to connect to api.han1me.vip/104.21.32.11:443 " +
                "after 30000ms\n" +
                "    at okhttp3.internal.platform.Platform.connectSocket(Platform.kt:129)\n" +
                "    at okhttp3.internal.connection.RealConnection.connectSocket(RealConnection.kt:297)\n" +
                "HTTP 503 Service Unavailable — 上游线路全部超时，请检查 https://han1me.vip/status " +
                "或切换备用线路 https://han1me.vip/mirror?region=asia&retry=3 后重试。"

        const val LONG_CONFIRM_TITLE: String = "确认删除这条观看记录及其全部关联数据？"

        const val LONG_CONFIRM_MESSAGE: String =
            "这条记录一旦删除就无法恢复，包含观看进度、收藏时间、自定义标签和本地缓存索引。" +
                "如果只是想暂时隐藏它，建议改用「加入黑名单」或「仅从当前列表移除」，" +
                "这两项操作都可以在设置 - 观看记录 - 回收站里撤销。" +
                "确认删除请输入你的理解并继续：此操作不可撤销。"

        /** 8 条长选项，用于观察选项列表在 420dp 高度上限内的滚动与文字折行。 */
        val LONG_CHOICES: List<Pair<String, String>> = listOf(
            "线路一 · 亚洲加速节点（东京 · 低延迟 · 仅支持 IPv4）" to "line1",
            "线路二 · 亚洲加速节点（新加坡 · 中等延迟 · 支持 IPv6）" to "line2",
            "线路三 · 北美节点（洛杉矶 · 高延迟 · 需要本地代理）" to "line3",
            "线路四 · 欧洲节点（法兰克福 · 高延迟 · 支持 IPv6）" to "line4",
            "线路五 · 自动选择（按当前网络质量实时测速）" to "line5",
            "线路六 · 直连（不走代理，速度取决于本地网络）" to "line6",
            "线路七 · 备用镜像（仅在主线路全部失效时使用）" to "line7",
            "线路八 · 本地缓存回放（离线可用，内容可能不是最新）" to "line8",
        )
    }
}
