package com.yenaly.han1meviewer.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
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

    /**
     * 动态取色（Monet）下的浅色输入：角色值取自 Material 基线色板，
     * 三个缺陷字段按库 `MonetMapping.kt` 的错误映射复现（primary / onSurface / onTertiaryContainer）。
     */
    private fun monetLightFixture(): Colors = lightColorScheme(
        primary = Color(0xFF6750A4),
        onPrimary = Color(0xFFFFFFFF),
        onBackground = Color(0xFF1C1B1F),
        background = Color(0xFFFFFBFE),
        onSurface = Color(0xFF1C1B1F),
        surface = Color(0xFFFFFBFE),
        surfaceVariant = Color(0xFFE7E0EC),
        onSurfaceVariantSummary = Color(0xFF49454F),
        onBackgroundVariant = Color(0xFF6750A4),
        disabledOnSurface = Color(0xFF1C1B1F),
        tertiaryContainer = Color(0xFFFFD8E4),
        onTertiaryContainer = Color(0xFF31111D),
        tertiaryContainerVariant = Color(0xFF31111D),
    )

    /** 动态取色（Monet）下的深色输入，缺陷字段同上。 */
    private fun monetDarkFixture(): Colors = darkColorScheme(
        primary = Color(0xFFD0BCFF),
        onPrimary = Color(0xFF381E72),
        onBackground = Color(0xFFE6E1E5),
        background = Color(0xFF1C1B1F),
        onSurface = Color(0xFFE6E1E5),
        surface = Color(0xFF1C1B1F),
        surfaceVariant = Color(0xFF49454F),
        onSurfaceVariantSummary = Color(0xFFCAC4D0),
        onBackgroundVariant = Color(0xFFD0BCFF),
        disabledOnSurface = Color(0xFFE6E1E5),
        tertiaryContainer = Color(0xFF633B48),
        onTertiaryContainer = Color(0xFFFFD8E4),
        tertiaryContainerVariant = Color(0xFFFFD8E4),
    )

    @Test
    fun `monet secondary text role stops reusing primary`() {
        listOf("light" to monetLightFixture(), "dark" to monetDarkFixture()).forEach { (label, monet) ->
            val colors = monet.correctMonetRoles()
            assertEquals(
                "${label} onBackgroundVariant 应取 MD3 onSurfaceVariant（onSurfaceVariantSummary）",
                colors.onSurfaceVariantSummary,
                colors.onBackgroundVariant,
            )
            assertNotEquals("${label} onBackgroundVariant 不应等于 primary", colors.primary, colors.onBackgroundVariant)
            assertContrast("${label} onBackgroundVariant / background", colors.onBackgroundVariant, colors.background)
            assertContrast("${label} onBackgroundVariant / surfaceContainer", colors.onBackgroundVariant, colors.surfaceContainer)
        }
    }

    @Test
    fun `monet disabled text role stops matching enabled text`() {
        listOf("light" to monetLightFixture(), "dark" to monetDarkFixture()).forEach { (label, monet) ->
            val colors = monet.correctMonetRoles()
            assertNotEquals("${label} disabledOnSurface 不应等于 onSurface", colors.onSurface, colors.disabledOnSurface)
            // 禁用态只要求与可用态可辨（WCAG 1.4.3 对禁用控件豁免），差值相近于其它 disabled 角色。
            val delta = contrastRatio(colors.onSurface, colors.disabledOnSurface)
            assertTrue(
                String.format(Locale.US, "%s 禁用态与可用态对比度 %.3f:1 分辨不足", label, delta),
                delta >= 1.8,
            )
        }
    }

    @Test
    fun `monet tertiary container variant stops reusing the on container text color`() {
        listOf("light" to monetLightFixture(), "dark" to monetDarkFixture()).forEach { (label, monet) ->
            val colors = monet.correctMonetRoles()
            assertEquals(
                "${label} tertiaryContainerVariant 应取容器角色 tertiaryContainer",
                colors.tertiaryContainer,
                colors.tertiaryContainerVariant,
            )
            assertNotEquals(
                "${label} tertiaryContainerVariant 不应是 onTertiaryContainer 文字色",
                colors.onTertiaryContainer,
                colors.tertiaryContainerVariant,
            )
        }
    }

    @Test
    fun `pure black fills the surface variant step and keeps container order`() {
        val pureBlack = libraryColors(dark = true).toPureBlackColors()
        assertEquals(
            "纯黑 surfaceVariant 应与 surfaceContainer 同阶，否则页面出现 #242424 灰块",
            pureBlack.surfaceContainer,
            pureBlack.surfaceVariant,
        )
        assertNotEquals(Color(0xFF242424), pureBlack.surfaceVariant)
        // 纯黑下必须仍保持 background < surfaceContainer < surfaceContainerHigh 的层级。
        assertTrue(pureBlack.background.luminance() < pureBlack.surfaceContainer.luminance())
        assertTrue(pureBlack.surfaceContainer.luminance() < pureBlack.surfaceContainerHigh.luminance())
    }

    private companion object {
        const val MIN_CONTRAST_RATIO = 4.5
    }
}
