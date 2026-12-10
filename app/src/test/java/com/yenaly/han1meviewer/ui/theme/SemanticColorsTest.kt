package com.yenaly.han1meviewer.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * 语义色（[semanticColors]）的对比度与明暗契约。
 *
 * - 容器角色与自带文字成对使用，对比度与页面明暗无关，明暗共用同一组值；
 * - 页面前景角色压在页面底色上，浅色页面按 #F7F7F7（最亮的一档页面底色）校验，
 *   深色页面按 #242424（最亮的一档深色容器）校验，纯黑页面更暗只会更宽松。
 */
class SemanticColorsTest {

    private val lightPage = Color(0xFFF7F7F7)
    private val darkPage = Color(0xFF242424)

    private fun relativeLuminance(color: Color): Double {
        fun channel(value: Float): Double {
            val c = value.toDouble()
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val fg = relativeLuminance(foreground)
        val bg = relativeLuminance(background)
        return (maxOf(fg, bg) + 0.05) / (minOf(fg, bg) + 0.05)
    }

    private fun assertContrast(label: String, foreground: Color, background: Color, min: Double = 4.5) {
        val ratio = contrastRatio(foreground, background)
        assertTrue(
            String.format(Locale.US, "%s 对比度 %.3f:1 低于 %.1f:1", label, ratio, min),
            ratio >= min,
        )
    }

    @Test
    fun `container roles reach WCAG AA with their own foreground`() {
        listOf("light" to semanticColors(dark = false), "dark" to semanticColors(dark = true))
            .forEach { (label, colors) ->
                assertContrast("$label info / onSemantic", colors.onSemantic, colors.info)
                assertContrast("$label success / onSemantic", colors.onSemantic, colors.success)
                assertContrast("$label warning / onSemantic", colors.onSemantic, colors.warning)
                assertContrast("$label danger / onDanger", colors.onDanger, colors.danger)
            }
    }

    @Test
    fun `container roles are identical in light and dark`() {
        val light = semanticColors(dark = false)
        val dark = semanticColors(dark = true)
        assertEquals("危险操作在两处消费点必须是同一红色语义", light.danger, dark.danger)
        assertEquals(light.danger, HanimeSemanticColors.Danger)
        assertEquals(light.onDanger, HanimeSemanticColors.OnDanger)
        assertEquals(light.info, HanimeSemanticColors.Info)
        assertEquals(light.success, HanimeSemanticColors.Success)
        assertEquals(light.warning, HanimeSemanticColors.Warning)
        assertEquals(light.onSemantic, HanimeSemanticColors.OnSemantic)
    }

    @Test
    fun `light page status colors reach WCAG AA on the brightest page background`() {
        val colors = semanticColors(dark = false)
        listOf(colors.latencyFast, colors.latencyMedium, colors.latencySlow, colors.latencyTimeout,
            colors.reviewUploaded, colors.reviewQueued, colors.reviewPending, colors.reviewTranscoding)
            .forEachIndexed { index, color ->
                assertContrast("浅色状态色 #$index / lightPage", color, lightPage)
                assertContrast("浅色状态色 #$index / white", color, Color.White)
            }
    }

    @Test
    fun `dark page status colors reach WCAG AA on the brightest dark container`() {
        val colors = semanticColors(dark = true)
        listOf(colors.latencyFast, colors.latencyMedium, colors.latencySlow, colors.latencyTimeout,
            colors.reviewUploaded, colors.reviewQueued, colors.reviewPending, colors.reviewTranscoding)
            .forEachIndexed { index, color ->
                assertContrast("深色状态色 #$index / darkPage", color, darkPage)
                assertContrast("深色状态色 #$index / black", color, Color.Black)
            }
    }

    @Test
    fun `page status colors follow the theme brightness`() {
        val light = semanticColors(dark = false)
        val dark = semanticColors(dark = true)
        assertNotEquals(light.latencyFast, dark.latencyFast)
        assertNotEquals(light.latencyMedium, dark.latencyMedium)
        assertNotEquals(light.latencySlow, dark.latencySlow)
        assertNotEquals(light.latencyTimeout, dark.latencyTimeout)
        assertNotEquals(light.reviewQueued, dark.reviewQueued)
        assertNotEquals(light.reviewTranscoding, dark.reviewTranscoding)
        assertNotEquals(light.contributionLevels, dark.contributionLevels)
        // 浅色页面压深一档、深色页面提亮一档，两套的方向必须相反。
        assertTrue(light.latencyFast.luminance() < dark.latencyFast.luminance())
        assertTrue(light.latencySlow.luminance() < dark.latencySlow.luminance())
        assertTrue(light.latencyTimeout.luminance() < dark.latencyTimeout.luminance())
    }

    /**
     * 延迟测试里「超时」与「慢节点」语义不同：一个是没有测出结果，一个是测出了但很慢。
     * 两者同色时用户无法从颜色区分，故要求取值不同；同时超时色不得回落到任一档已有色，
     * 否则等于把「未知」伪装成一档具体延迟。
     */
    @Test
    fun `timeout stays distinguishable from the slower latency steps`() {
        listOf("light" to semanticColors(dark = false), "dark" to semanticColors(dark = true))
            .forEach { (label, colors) ->
                assertNotEquals(
                    "$label 超时与慢节点必须不同色",
                    colors.latencySlow,
                    colors.latencyTimeout,
                )
                assertNotEquals("$label 超时不得与快节点同色", colors.latencyFast, colors.latencyTimeout)
                assertNotEquals("$label 超时不得与中节点同色", colors.latencyMedium, colors.latencyTimeout)
            }
    }

    @Test
    fun `timeout color reaches WCAG AA on both page backgrounds`() {
        val light = semanticColors(dark = false)
        val dark = semanticColors(dark = true)
        assertContrast("浅色超时 / lightPage", light.latencyTimeout, lightPage)
        assertContrast("浅色超时 / white", light.latencyTimeout, Color.White)
        assertContrast("深色超时 / darkPage", dark.latencyTimeout, darkPage)
        assertContrast("深色超时 / black", dark.latencyTimeout, Color.Black)
    }

    @Test
    fun `contribution levels stay monotonic in both modes`() {
        val lightLevels = semanticColors(dark = false).contributionLevels
        val darkLevels = semanticColors(dark = true).contributionLevels
        assertEquals(5, lightLevels.size)
        assertEquals(5, darkLevels.size)
        assertEquals("0 次必须透明，才能露出页面底色", Color.Transparent, lightLevels.first())
        assertEquals(Color.Transparent, darkLevels.first())
        // 0 级是透明（亮度的 rgb 部分为 0），不参与单调性比较，只要求 1 级可见。
        assertTrue("1 级必须可见，否则 1 次打卡与 0 次不可分", lightLevels[1].alpha > 0f && darkLevels[1].alpha > 0f)
        assertTrue("浅色热力图色阶必须逐级变深", (2..4).all { lightLevels[it].luminance() < lightLevels[it - 1].luminance() })
        assertTrue("深色热力图色阶必须逐级变亮", (2..4).all { darkLevels[it].luminance() > darkLevels[it - 1].luminance() })
    }
}
