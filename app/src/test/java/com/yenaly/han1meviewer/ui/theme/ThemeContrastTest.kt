package com.yenaly.han1meviewer.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * 组件库默认色板（[libraryColors]）的 WCAG 2.1 AA 对比度下限。
 *
 * 覆盖对象是「前景角色 / 承载背景角色」配对，逐对断言对比度 >= 4.5:1。
 * 配对里的背景角色取自组件库色板本身（surfaceContainer 等），
 * 用于反映应用消费点实际所在的那一层容器。
 */
class ThemeContrastTest {

    private fun relativeLuminance(color: Color): Double {
        fun channel(value: Float): Double {
            val c = value.toDouble()
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(color.red) +
            0.7152 * channel(color.green) +
            0.0722 * channel(color.blue)
    }

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val fg = relativeLuminance(foreground)
        val bg = relativeLuminance(background)
        val lighter = maxOf(fg, bg)
        val darker = minOf(fg, bg)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun assertContrast(
        label: String,
        foreground: Color,
        background: Color,
    ) {
        val ratio = contrastRatio(foreground, background)
        assertTrue(
            String.format(Locale.US, "%s 对比度 %.3f:1 低于 WCAG AA 4.5:1", label, ratio),
            ratio >= MIN_CONTRAST_RATIO,
        )
    }

    @Test
    fun `light scheme foreground roles reach WCAG AA`() {
        val colors = libraryColors(dark = false)
        assertContrast("onSurfaceContainerHigh / surfaceContainerHigh", colors.onSurfaceContainerHigh, colors.surfaceContainerHigh)
        assertContrast("onSecondaryContainer / secondaryContainer", colors.onSecondaryContainer, colors.secondaryContainer)
        assertContrast("onSurfaceContainerVariant / surfaceContainer", colors.onSurfaceContainerVariant, colors.surfaceContainer)
        assertContrast("onBackgroundVariant / background", colors.onBackgroundVariant, colors.background)
        assertContrast("disabledOnSurface / surface", colors.disabledOnSurface, colors.surface)
        assertContrast("primary / background", colors.primary, colors.background)
    }

    @Test
    fun `dark scheme foreground roles reach WCAG AA`() {
        val colors = libraryColors(dark = true)
        assertContrast("onSurfaceContainerHigh / surfaceContainerHigh", colors.onSurfaceContainerHigh, colors.surfaceContainerHigh)
        assertContrast("onSecondaryContainer / secondaryContainer", colors.onSecondaryContainer, colors.secondaryContainer)
        assertContrast("onSurfaceContainerVariant / surfaceContainer", colors.onSurfaceContainerVariant, colors.surfaceContainer)
        assertContrast("onBackgroundVariant / background", colors.onBackgroundVariant, colors.background)
        assertContrast("disabledOnSurface / surface", colors.disabledOnSurface, colors.surface)
    }

    private companion object {
        const val MIN_CONTRAST_RATIO = 4.5
    }
}
