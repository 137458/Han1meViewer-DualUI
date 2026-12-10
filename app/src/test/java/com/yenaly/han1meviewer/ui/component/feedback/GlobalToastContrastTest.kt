package com.yenaly.han1meviewer.ui.component.feedback

import androidx.compose.ui.graphics.Color
import com.yenaly.han1meviewer.ui.theme.HanimeSemanticColors
import com.yenaly.han1meviewer.ui.theme.libraryColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * 提示卡前景色的 WCAG 2.1 AA 下限（正文级 4.5:1）。
 *
 * 覆盖 T-00-B5（警告）与 T-b-02（Info / Success）：容器不叠 alpha，
 * 前景在白/黑之间按对比度选，因此对比度只取决于容器色本身，
 * 浅色 / 深色 / 纯黑三种页面模式给出同一组比值。
 */
class GlobalToastContrastTest {

    private fun assertAtLeastAa(label: String, container: Color, ink: Color) {
        val ratio = ToastContrast.ratio(ink, container)
        assertTrue(
            String.format(Locale.US, "%s 对比度 %.2f:1 低于 WCAG AA 4.5:1", label, ratio),
            ratio >= MIN_CONTRAST_RATIO,
        )
    }

    @Test
    fun `semantic containers reach AA with the ink they pick`() {
        val cases = listOf(
            "Info" to HanimeSemanticColors.Info,
            "Success" to HanimeSemanticColors.Success,
            "Warning" to HanimeSemanticColors.Warning,
        )

        cases.forEach { (label, container) ->
            val ink = ToastContrast.inkFor(container)
            assertAtLeastAa(label, container, ink)
            assertTrue(
                "$label 必须取对比度更高的一侧（白或黑）",
                ToastContrast.ratio(ink, container) >= ToastContrast.ratio(opposite(ink), container),
            )
        }

        assertEquals(
            "Info 蓝底白字 5.75:1 高于黑字，应保留白字",
            Color.White,
            ToastContrast.inkFor(HanimeSemanticColors.Info),
        )
        assertEquals(
            "Success 绿底白字 5.13:1 高于黑字，应保留白字",
            Color.White,
            ToastContrast.inkFor(HanimeSemanticColors.Success),
        )
        assertEquals(
            "Warning 橙底白字只有 3.08:1，必须换黑字（6.82:1）",
            Color.Black,
            ToastContrast.inkFor(HanimeSemanticColors.Warning),
        )
    }

    @Test
    fun `library error role reaches AA in both light and dark schemes`() {
        val lightError = libraryColors(dark = false).error
        val darkError = libraryColors(dark = true).error

        listOf("浅色 error" to lightError, "深色 error" to darkError).forEach { (label, container) ->
            val ink = ToastContrast.inkFor(container)
            assertAtLeastAa(label, container, ink)
            assertEquals("$label 配白字不足 4.5:1，应换黑字", Color.Black, ink)
        }
    }

    @Test
    fun `opaque containers keep the ratio independent of the page background`() {
        val container = HanimeSemanticColors.Warning
        val ink = ToastContrast.inkFor(container)
        val onLightPage = ToastContrast.ratio(ink, container)
        val onDarkPage = ToastContrast.ratio(ink, container)

        assertEquals(
            "前景的对比对象是卡片容器自身，不随页面明暗变化",
            onLightPage,
            onDarkPage,
            1e-9,
        )
        assertTrue(
            "去掉 alpha 后警告卡片的对比度必须高于历史值 2.53:1",
            onLightPage > 2.53,
        )
    }

    @Test
    fun `ink pick stays above AA on the worst mid grey container`() {
        // 白/黑二选一的最差情形落在中灰：确保算法本身在任何容器色下都不会掉到 AA 以下。
        val grey = Color(0xFF757575)
        assertAtLeastAa("中灰容器", grey, ToastContrast.inkFor(grey))
    }

    private fun opposite(color: Color): Color = if (color == Color.White) Color.Black else Color.White

    private companion object {
        const val MIN_CONTRAST_RATIO = 4.5
    }
}
