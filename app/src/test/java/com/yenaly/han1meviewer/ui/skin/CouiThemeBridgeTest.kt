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

/** P1-04 & U-P1-02/U-P2-02：Miuix Colors → COUI 色板的逐项映射与对比度契约。 */
class CouiThemeBridgeTest {

    private val primary = Color(0xFF123456)
    private val onPrimary = Color(0xFFFFFFFF)
    private val surface = Color(0xFFFAFAFA)
    private val surfaceContainer = Color(0xFFEEEEEE)
    private val surfaceContainerHigh = Color(0xFFE0E0E0)
    private val onSurface = Color(0xFF101010)
    private val onBackgroundVariant = Color(0xFF777777)
    private val dividerLine = Color(0xFFCCCCCC)
    private val onPrimaryVariant = Color(0xFF002244)
    private val background = Color(0xFFF5F5F5)

    private val colors: Colors = lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryVariant = primary,
        onPrimaryVariant = onPrimaryVariant,
        surface = surface,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        onSurface = onSurface,
        onBackgroundVariant = onBackgroundVariant,
        dividerLine = dividerLine,
        background = background,
    )

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val fgLum = foreground.luminance().toDouble()
        val bgLum = background.luminance().toDouble()
        val lighter = maxOf(fgLum, bgLum)
        val darker = minOf(fgLum, bgLum)
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun `light mapping picks primary as accent and surfaceContainer as card`() {
        val scheme = couiColorSchemeOf(colors, isDark = false)
        assertEquals(primary, scheme.accent)
        assertEquals(onPrimary, scheme.onAccent)
        assertEquals(surface, scheme.surface)
        assertEquals(surfaceContainer, scheme.container)
        assertEquals(surfaceContainer, scheme.menuSurface)
        assertEquals(onSurface, scheme.onSurface)
        assertEquals(background, scheme.background)
        assertEquals(dividerLine, scheme.outlineVariant)
        assertEquals(onBackgroundVariant, scheme.onSurfaceVariant)
        assertEquals(primary, scheme.checkboxAccent)
        assertEquals(primary, scheme.accentOnSurface)
        assertEquals(primary, scheme.menuCheckboxAccent)
        assertEquals(surfaceContainer, scheme.card)
        assertNotEquals(scheme.background, scheme.card)
    }

    @Test
    fun `dark mapping keeps primary for accentOnSurface and high container for card`() {
        val scheme = couiColorSchemeOf(colors, isDark = true)
        assertEquals(primary, scheme.accentOnSurface)
        assertEquals(primary, scheme.menuCheckboxAccent)
        assertEquals(surfaceContainerHigh, scheme.card)
        assertEquals(primary, scheme.checkboxAccent)
    }

    @Test
    fun `dark mapping keeps shared role colors unchanged`() {
        val scheme = couiColorSchemeOf(colors, isDark = true)
        assertEquals(primary, scheme.accent)
        assertEquals(onPrimary, scheme.onAccent)
        assertEquals(surface, scheme.surface)
        assertEquals(surfaceContainer, scheme.container)
        assertEquals(surfaceContainer, scheme.menuSurface)
        assertEquals(onSurface, scheme.onSurface)
        assertEquals(onBackgroundVariant, scheme.onSurfaceVariant)
        assertEquals(dividerLine, scheme.outlineVariant)
        assertEquals(background, scheme.background)
    }

    @Test
    fun `card role diverges between light and dark on the same palette`() {
        val lightScheme = couiColorSchemeOf(colors, isDark = false)
        val darkScheme = couiColorSchemeOf(colors, isDark = true)
        assertEquals(surfaceContainer, lightScheme.card)
        assertEquals(surfaceContainerHigh, darkScheme.card)
        assertNotEquals(lightScheme.card, darkScheme.card)
        assertEquals(primary, lightScheme.accentOnSurface)
        assertEquals(primary, darkScheme.accentOnSurface)
    }

    @Test
    fun `checkbox accents stay primary in both skins`() {
        UiSkin.entries.forEach { skin ->
            val scheme = couiColorSchemeOf(colors, isDark = skin == UiSkin.COLOROS)
            assertEquals(primary, scheme.checkboxAccent)
            assertEquals(primary, scheme.accent)
        }
    }

    @Test
    fun `library default palette passes through without inventing tonal steps`() {
        val lightColors = libraryColors(dark = false)
        val lightScheme = couiColorSchemeOf(lightColors, isDark = false)
        // 组件库默认浅色色板自身 background / surfaceContainer 同为白色，桥接层保持原样，
        // 不再像手写色板那样人为制造卡片阶差。
        assertEquals(lightColors.surfaceContainer, lightScheme.card)
        assertTrue(
            "library light accentOnSurface/surface contrast >= 3.0",
            contrastRatio(lightScheme.accentOnSurface, lightScheme.surface) >= 3.0,
        )
        assertTrue(
            "library light menuCheckboxAccent/menuSurface contrast >= 3.0",
            contrastRatio(lightScheme.menuCheckboxAccent, lightScheme.menuSurface) >= 3.0,
        )

        val darkColors = libraryColors(dark = true)
        val darkScheme = couiColorSchemeOf(darkColors, isDark = true)
        assertEquals(darkColors.surfaceContainerHigh, darkScheme.card)
        assertTrue(
            "library dark accentOnSurface/surface contrast >= 3.0",
            contrastRatio(darkScheme.accentOnSurface, darkScheme.surface) >= 3.0,
        )
        assertTrue(
            "library dark accentOnSurface/card contrast >= 3.0",
            contrastRatio(darkScheme.accentOnSurface, darkScheme.card) >= 3.0,
        )
    }

    @Test
    fun `pure black keeps library foreground with black surfaces`() {
        val pureBlackColors = libraryColors(dark = true).toPureBlackColors()
        val scheme = couiColorSchemeOf(pureBlackColors, isDark = true)
        assertEquals(Color.Black, scheme.background)
        assertEquals(Color.Black, scheme.surface)
        assertEquals(Color(0xFF1B1B1B), scheme.card)
        assertEquals(Color(0xFF111111), scheme.container)
        assertTrue(
            "pureBlack accentOnSurface/surface contrast >= 3.0",
            contrastRatio(scheme.accentOnSurface, scheme.surface) >= 3.0,
        )
        assertTrue(
            "pureBlack menuCheckboxAccent/menuSurface contrast >= 3.0",
            contrastRatio(scheme.menuCheckboxAccent, scheme.menuSurface) >= 3.0,
        )
    }

    @Test
    fun `dynamic light palette separates card from background`() {
        val dynamicLightColors = lightColorScheme(
            primary = Color(0xFF0061A4),
            background = Color(0xFFFDFCFF),
            surface = Color(0xFFFDFCFF),
            surfaceContainer = Color(0xFFEFEFF5),
            surfaceContainerHigh = Color(0xFFE9E8EE),
        )
        val dynamicLight = couiColorSchemeOf(dynamicLightColors, isDark = false)
        assertNotEquals(dynamicLight.background, dynamicLight.card)
        assertTrue(
            "dynamic light accentOnSurface/surface contrast >= 4.5",
            contrastRatio(dynamicLight.accentOnSurface, dynamicLight.surface) >= 4.5,
        )
    }

    @Test
    fun `dynamic dark palette keeps contrast on both skins`() {
        val dynamicDarkColors = darkColorScheme(
            primary = Color(0xFFA5C8FF),
            background = Color(0xFF101319),
            surface = Color(0xFF101319),
            surfaceContainer = Color(0xFF1D2025),
            surfaceContainerHigh = Color(0xFF272A30),
        )
        val scheme = couiColorSchemeOf(dynamicDarkColors, isDark = true)
        assertTrue(
            "dynamic dark accentOnSurface/surface contrast >= 4.5",
            contrastRatio(scheme.accentOnSurface, scheme.surface) >= 4.5,
        )
    }
}
