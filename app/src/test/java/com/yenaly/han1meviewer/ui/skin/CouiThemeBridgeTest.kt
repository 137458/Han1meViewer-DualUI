package com.yenaly.han1meviewer.ui.skin

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.yenaly.han1meviewer.ui.theme.libraryColors
import com.yenaly.han1meviewer.ui.theme.toPureBlackColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * Miuix Colors → COUI 色板的角色映射与对比度契约。
 *
 * 两套库的页面底色角色名相反：COUI 用 `background` 作页面底色、`surface` 作浮层材质底色，
 * Miuix 用 `surface` 作页面底色、`background` 作弹窗/底部弹层内容底色，因此桥接层必须对调。
 */
class CouiThemeBridgeTest {

    private val primary = Color(0xFF123456)
    private val onPrimary = Color(0xFFFFFFFF)
    private val miuixSurface = Color(0xFFFAFAFA)
    private val surfaceContainer = Color(0xFFEEEEEE)
    private val surfaceContainerHigh = Color(0xFFE0E0E0)
    private val onSurface = Color(0xFF101010)
    private val onBackgroundVariant = Color(0xFF777777)
    private val dividerLine = Color(0xFFCCCCCC)
    private val miuixBackground = Color(0xFFF5F5F5)

    private val colors: Colors = lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        surface = miuixSurface,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        onSurface = onSurface,
        onBackgroundVariant = onBackgroundVariant,
        dividerLine = dividerLine,
        background = miuixBackground,
    )

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val fgLum = foreground.luminance().toDouble()
        val bgLum = background.luminance().toDouble()
        val lighter = maxOf(fgLum, bgLum)
        val darker = minOf(fgLum, bgLum)
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun `page background takes miuix surface and overlay surface takes miuix background`() {
        val scheme = couiColorSchemeOf(colors)
        // COUI 的 background 由 layout/Scaffold 当页面底色使用，取 Miuix 的 surface。
        assertEquals(miuixSurface, scheme.background)
        // COUI 的 surface 是菜单材质与弹窗按钮的表面底色，取 Miuix 的 background。
        assertEquals(miuixBackground, scheme.surface)
        assertNotEquals(scheme.background, scheme.surface)
    }

    @Test
    fun `dark palette keeps the same page and overlay role mapping`() {
        val darkColors = darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            surface = Color.Black,
            surfaceContainer = Color(0xFF242424),
            surfaceContainerHigh = Color(0xFF242424),
            background = Color(0xFF242424),
        )
        val scheme = couiColorSchemeOf(darkColors)
        assertEquals(Color.Black, scheme.background)
        assertEquals(Color(0xFF242424), scheme.surface)
        assertEquals(Color(0xFF242424), scheme.card)
        assertEquals(Color(0xFF242424), scheme.container)
        assertEquals(Color(0xFF242424), scheme.menuSurface)
    }

    @Test
    fun `light mapping keeps accent foreground roles on primary`() {
        val scheme = couiColorSchemeOf(colors)
        assertEquals(primary, scheme.accent)
        assertEquals(onPrimary, scheme.onAccent)
        assertEquals(onSurface, scheme.onSurface)
        assertEquals(dividerLine, scheme.outlineVariant)
        assertEquals(onBackgroundVariant, scheme.onSurfaceVariant)
        assertEquals(primary, scheme.checkboxAccent)
        assertEquals(primary, scheme.accentOnSurface)
        assertEquals(primary, scheme.menuCheckboxAccent)
    }

    @Test
    fun `container menu and card share surfaceContainer and never the high step`() {
        val darkColors = darkColorScheme(
            surfaceContainer = Color(0xFF242424),
            surfaceContainerHigh = Color(0xFF242424),
        )
        listOf(colors, darkColors).forEach { palette ->
            val scheme = couiColorSchemeOf(palette)
            assertEquals(palette.surfaceContainer, scheme.container)
            assertEquals(palette.surfaceContainer, scheme.menuSurface)
            assertEquals(palette.surfaceContainer, scheme.card)
        }
        // 裁定：卡片不取 surfaceContainerHigh —— 在两者取值不同的浅色色板上必须能分辨出来。
        assertEquals(surfaceContainer, couiColorSchemeOf(colors).card)
        assertNotEquals(surfaceContainerHigh, couiColorSchemeOf(colors).card)
    }

    @Test
    fun `library light palette separates page from card`() {
        val lightColors = libraryColors(dark = false)
        val scheme = couiColorSchemeOf(lightColors)
        assertEquals(lightColors.surface, scheme.background)
        assertEquals(lightColors.surfaceContainer, scheme.card)
        assertEquals(lightColors.surfaceContainer, scheme.container)
        assertEquals(lightColors.surfaceContainer, scheme.menuSurface)
        assertNotEquals(scheme.background, scheme.card)
        assertTrue(
            "library light accentOnSurface/page contrast >= 3.0",
            contrastRatio(scheme.accentOnSurface, scheme.background) >= 3.0,
        )
        assertTrue(
            "library light menuCheckboxAccent/menuSurface contrast >= 3.0",
            contrastRatio(scheme.menuCheckboxAccent, scheme.menuSurface) >= 3.0,
        )
    }

    @Test
    fun `library dark palette separates page from card on the container step`() {
        val darkColors = libraryColors(dark = true)
        val scheme = couiColorSchemeOf(darkColors)
        assertEquals(darkColors.surface, scheme.background)
        assertEquals(darkColors.surfaceContainer, scheme.card)
        // 深色下 surfaceContainerHigh 与 surfaceContainer 同为 #242424，卡片取两者之一外观相同；
        // 取 surfaceContainer 保证浅色侧不出现发闷的 #E8E8E8 卡片。
        assertEquals(darkColors.surfaceContainer, darkColors.surfaceContainerHigh)
        assertNotEquals(scheme.background, scheme.card)
        assertTrue(
            "library dark accentOnSurface/page contrast >= 3.0",
            contrastRatio(scheme.accentOnSurface, scheme.background) >= 3.0,
        )
        assertTrue(
            "library dark accentOnSurface/card contrast >= 3.0",
            contrastRatio(scheme.accentOnSurface, scheme.card) >= 3.0,
        )
    }

    @Test
    fun `pure black keeps black page with container card`() {
        val pureBlackColors = libraryColors(dark = true).toPureBlackColors()
        val scheme = couiColorSchemeOf(pureBlackColors)
        assertEquals(pureBlackColors.surface, scheme.background)
        assertEquals(Color.Black, scheme.background)
        assertEquals(pureBlackColors.surfaceContainer, scheme.card)
        assertEquals(pureBlackColors.surfaceContainer, scheme.container)
        assertNotEquals(scheme.background, scheme.card)
        assertTrue(
            "pureBlack accentOnSurface/page contrast >= 3.0",
            contrastRatio(scheme.accentOnSurface, scheme.background) >= 3.0,
        )
        assertTrue(
            "pureBlack menuCheckboxAccent/menuSurface contrast >= 3.0",
            contrastRatio(scheme.menuCheckboxAccent, scheme.menuSurface) >= 3.0,
        )
    }

    @Test
    fun `dynamic light palette separates page from card`() {
        val dynamicLightColors = lightColorScheme(
            primary = Color(0xFF0061A4),
            background = Color(0xFFFDFCFF),
            surface = Color(0xFFF3F3F9),
            surfaceContainer = Color(0xFFEFEFF5),
            surfaceContainerHigh = Color(0xFFE9E8EE),
        )
        val dynamicLight = couiColorSchemeOf(dynamicLightColors)
        assertEquals(dynamicLightColors.surface, dynamicLight.background)
        assertNotEquals(dynamicLight.background, dynamicLight.card)
        assertTrue(
            "dynamic light accentOnSurface/page contrast >= 4.5",
            contrastRatio(dynamicLight.accentOnSurface, dynamicLight.background) >= 4.5,
        )
    }

    @Test
    fun `dynamic dark palette keeps contrast against page and card`() {
        val dynamicDarkColors = darkColorScheme(
            primary = Color(0xFFA5C8FF),
            background = Color(0xFF101319),
            surface = Color(0xFF0B0E13),
            surfaceContainer = Color(0xFF1D2025),
            surfaceContainerHigh = Color(0xFF272A30),
        )
        val scheme = couiColorSchemeOf(dynamicDarkColors)
        assertEquals(dynamicDarkColors.surface, scheme.background)
        assertEquals(dynamicDarkColors.surfaceContainer, scheme.card)
        assertTrue(
            "dynamic dark accentOnSurface/page contrast >= 4.5",
            contrastRatio(scheme.accentOnSurface, scheme.background) >= 4.5,
        )
        assertTrue(
            "dynamic dark accentOnSurface/card contrast >= 4.5",
            contrastRatio(scheme.accentOnSurface, scheme.card) >= 4.5,
        )
    }
}
