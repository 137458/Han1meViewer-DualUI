package com.yenaly.han1meviewer.ui.skin

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.lightColorScheme

/** P1-04：Miuix Colors → COUI 色板的逐项映射。 */
class CouiThemeBridgeTest {

    private val primary = Color(0xFF123456)
    private val onPrimary = Color(0xFFFFFFFF)
    private val surface = Color(0xFFFAFAFA)
    private val surfaceContainer = Color(0xFFEEEEEE)
    private val surfaceContainerHigh = Color(0xFFE0E0E0)
    private val onSurface = Color(0xFF101010)
    private val onBackgroundVariant = Color(0xFF777777)
    private val dividerLine = Color(0xFFCCCCCC)
    private val onPrimaryVariant = Color(0xFFAABBCC)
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

    @Test
    fun `light mapping picks primary as accent and surface as card`() {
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
        assertEquals(surface, scheme.card)
    }

    @Test
    fun `dark mapping uses onPrimaryVariant for accent text and high container for card`() {
        val scheme = couiColorSchemeOf(colors, isDark = true)
        assertEquals(onPrimaryVariant, scheme.accentOnSurface)
        assertEquals(onPrimaryVariant, scheme.menuCheckboxAccent)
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
    fun `card role diverges between skins on the same palette`() {
        val lightScheme = couiColorSchemeOf(colors, isDark = false)
        val darkScheme = couiColorSchemeOf(colors, isDark = true)
        assertEquals(surface, lightScheme.card)
        assertEquals(surfaceContainerHigh, darkScheme.card)
        assertNotEquals(lightScheme.card, darkScheme.card)
        assertNotEquals(lightScheme.accentOnSurface, darkScheme.accentOnSurface)
    }

    @Test
    fun `checkbox accents stay primary in both skins`() {
        UiSkin.entries.forEach { skin ->
            val scheme = couiColorSchemeOf(colors, isDark = skin == UiSkin.COLOROS)
            assertEquals(primary, scheme.checkboxAccent)
            assertEquals(primary, scheme.accent)
        }
    }
}
