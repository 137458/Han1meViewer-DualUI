package com.yenaly.han1meviewer.ui.skin

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset
import com.yenaly.han1meviewer.ui.theme.colorScheme
import com.yenaly.han1meviewer.ui.theme.toMiuixColors
import com.yenaly.han1meviewer.ui.theme.toPureBlackPalette
import com.yenaly.han1meviewer.ui.theme.toThemePalette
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
    fun `all static presets meet WCAG contrast and separate light card from background`() {
        val staticPresets = ThemeColorPreset.entries.filter { it != ThemeColorPreset.SYSTEM }
        assertEquals(9, staticPresets.size)

        staticPresets.forEach { preset ->
            val lightScheme = couiColorSchemeOf(
                preset.colorScheme(darkTheme = false).toMiuixColors(dark = false),
                isDark = false,
            )
            assertNotEquals("${preset.name} light card must differ from background", lightScheme.background, lightScheme.card)
            assertNotEquals("${preset.name} light card must differ from surface", lightScheme.surface, lightScheme.card)
            assertTrue(
                "${preset.name} light accentOnSurface/surface contrast >= 4.5",
                contrastRatio(lightScheme.accentOnSurface, lightScheme.surface) >= 4.5,
            )
            assertTrue(
                "${preset.name} light accentOnSurface/card contrast >= 4.5",
                contrastRatio(lightScheme.accentOnSurface, lightScheme.card) >= 4.5,
            )
            assertTrue(
                "${preset.name} light menuCheckboxAccent/menuSurface contrast >= 4.5",
                contrastRatio(lightScheme.menuCheckboxAccent, lightScheme.menuSurface) >= 4.5,
            )

            val darkPalette = preset.colorScheme(darkTheme = true)
            listOf(
                "dark" to darkPalette.toMiuixColors(dark = true),
                "pureBlack" to darkPalette.toPureBlackPalette().toMiuixColors(dark = true),
            ).forEach { (modeLabel, darkColors) ->
                val darkScheme = couiColorSchemeOf(darkColors, isDark = true)
                assertTrue(
                    "${preset.name} $modeLabel accentOnSurface/surface contrast >= 4.5",
                    contrastRatio(darkScheme.accentOnSurface, darkScheme.surface) >= 4.5,
                )
                assertTrue(
                    "${preset.name} $modeLabel accentOnSurface/card contrast >= 4.5",
                    contrastRatio(darkScheme.accentOnSurface, darkScheme.card) >= 4.5,
                )
                assertTrue(
                    "${preset.name} $modeLabel menuCheckboxAccent/menuSurface contrast >= 4.5",
                    contrastRatio(darkScheme.menuCheckboxAccent, darkScheme.menuSurface) >= 4.5,
                )
            }
        }
    }

    @Test
    fun `system fallback palette meets contrast threshold and pure black surface separation`() {
        val defaultLightColors = lightColorScheme()
        val systemLight = couiColorSchemeOf(defaultLightColors, isDark = false)
        // Miuix 零参 lightColorScheme() 自身将 background 与 surfaceContainer 均设为纯白，桥接层保持原样透传
        assertEquals(defaultLightColors.surfaceContainer, systemLight.card)
        assertTrue(
            "SYSTEM fallback light accentOnSurface/surface contrast >= 3.0",
            contrastRatio(systemLight.accentOnSurface, systemLight.surface) >= 3.0,
        )
        assertTrue(
            "SYSTEM fallback light menuCheckboxAccent/menuSurface contrast >= 3.0",
            contrastRatio(systemLight.menuCheckboxAccent, systemLight.menuSurface) >= 3.0,
        )

        // Android 12+ 动态取色在浅色下会给出独立的 surfaceContainer 阶差，验证 card 与 background 拉开区分
        val dynamicLightColors = lightColorScheme(
            primary = Color(0xFF0061A4),
            background = Color(0xFFFDFCFF),
            surface = Color(0xFFFDFCFF),
            surfaceContainer = Color(0xFFEFEFF5),
            surfaceContainerHigh = Color(0xFFE9E8EE),
        ).toThemePalette().toMiuixColors(dark = false)
        val dynamicLight = couiColorSchemeOf(dynamicLightColors, isDark = false)
        assertNotEquals(dynamicLight.background, dynamicLight.card)
        assertTrue(
            "SYSTEM dynamic light accentOnSurface/surface contrast >= 4.5",
            contrastRatio(dynamicLight.accentOnSurface, dynamicLight.surface) >= 4.5,
        )

        val systemDarkColors = darkColorScheme()
        val systemDark = couiColorSchemeOf(systemDarkColors, isDark = true)
        assertTrue(
            "SYSTEM fallback dark accentOnSurface/surface contrast >= 3.0",
            contrastRatio(systemDark.accentOnSurface, systemDark.surface) >= 3.0,
        )
        assertTrue(
            "SYSTEM fallback dark accentOnSurface/card contrast >= 3.0",
            contrastRatio(systemDark.accentOnSurface, systemDark.card) >= 3.0,
        )

        val systemPureBlack = couiColorSchemeOf(
            systemDarkColors.toThemePalette().toPureBlackPalette().toMiuixColors(dark = true),
            isDark = true,
        )
        assertEquals(Color.Black, systemPureBlack.background)
        assertEquals(Color.Black, systemPureBlack.surface)
        assertEquals(Color(0xFF1B1B1B), systemPureBlack.card)
        assertEquals(Color(0xFF111111), systemPureBlack.container)
        assertTrue(
            "SYSTEM fallback pureBlack accentOnSurface/surface contrast >= 3.0",
            contrastRatio(systemPureBlack.accentOnSurface, systemPureBlack.surface) >= 3.0,
        )
        assertTrue(
            "SYSTEM fallback pureBlack menuCheckboxAccent/menuSurface contrast >= 3.0",
            contrastRatio(systemPureBlack.menuCheckboxAccent, systemPureBlack.menuSurface) >= 3.0,
        )
    }
}
