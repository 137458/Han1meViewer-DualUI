package com.yenaly.han1meviewer.ui.skin

import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset
import com.yenaly.han1meviewer.ui.theme.libraryColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * 主题管线矩阵：组件库默认色板 × 明暗三态 × pureBlack。
 *
 * 手写色板已移除，这里只验证“组件库颜色 → AppThemeSpec”这一段不再改写色值。
 */
class ThemePipelineMatrixTest {

    private val light = libraryColors(dark = false)
    private val dark = libraryColors(dark = true)

    private fun resolve(
        darkMode: String,
        systemDark: Boolean,
        pureBlack: Boolean = false,
    ) = resolveAppThemeSpec(
        settings = AppThemeSettings(
            darkMode = darkMode,
            pureBlack = pureBlack,
        ),
        systemInDarkTheme = systemDark,
        lightColors = light,
        darkColors = dark,
    )

    @Test
    fun `default preset under always_on yields library dark colors`() {
        val spec = resolve(AppThemeSettings.DARK_MODE_ALWAYS_ON, systemDark = false)
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertTrue(spec.resolvedDark)
        assertEquals(dark, spec.colors())
        val libraryDark = darkColorScheme()
        assertEquals(libraryDark.primary, spec.colors().primary)
        assertEquals(libraryDark.background, spec.colors().background)
        assertEquals(libraryDark.surface, spec.colors().surface)
    }

    @Test
    fun `default preset under always_off yields library light colors`() {
        val spec = resolve(AppThemeSettings.DARK_MODE_ALWAYS_OFF, systemDark = true)
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertFalse(spec.resolvedDark)
        assertEquals(light, spec.colors())
        val libraryLight = lightColorScheme()
        assertEquals(libraryLight.primary, spec.colors().primary)
        assertEquals(libraryLight.background, spec.colors().background)
        assertEquals(libraryLight.surface, spec.colors().surface)
    }

    @Test
    fun `default preset under follow_system follows both directions`() {
        val darkSpec = resolve("follow_system", systemDark = true)
        assertEquals(ColorSchemeMode.Dark, darkSpec.colorSchemeMode)
        assertEquals(dark, darkSpec.colors())

        val lightSpec = resolve("follow_system", systemDark = false)
        assertEquals(ColorSchemeMode.Light, lightSpec.colorSchemeMode)
        assertEquals(light, lightSpec.colors())
    }

    @Test
    fun `pure black only counts when resolved dark`() {
        assertTrue(resolve(AppThemeSettings.DARK_MODE_ALWAYS_ON, false, pureBlack = true).pureBlack)
        assertFalse(resolve(AppThemeSettings.DARK_MODE_ALWAYS_OFF, true, pureBlack = true).pureBlack)
    }

    @Test
    fun `legacy hand written preset keys fall back to library default`() {
        listOf("blue", "purple", "orange", "teal", "yellow", "pink", "light_green", "high_contrast")
            .forEach { legacyKey ->
                assertEquals(ThemeColorPreset.DEFAULT, ThemeColorPreset.fromKey(legacyKey))
            }
        assertEquals(ThemeColorPreset.SYSTEM, ThemeColorPreset.fromKey("system"))
        assertEquals(ThemeColorPreset.DEFAULT, ThemeColorPreset.fromKey(null))
    }
}
