package com.yenaly.han1meviewer.ui.skin

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/** P1-04：主题解析管线的纯函数行为。 */
class AppThemeSpecTest {

    private val light: Colors = lightColorScheme()
    private val dark: Colors = darkColorScheme()

    private fun resolve(
        darkMode: String,
        systemDark: Boolean,
        useDynamicColor: Boolean = false,
        pureBlack: Boolean = false,
    ) = resolveAppThemeSpec(
        settings = AppThemeSettings(
            darkMode = darkMode,
            pureBlack = pureBlack,
            useDynamicColor = useDynamicColor,
        ),
        systemInDarkTheme = systemDark,
        lightColors = light,
        darkColors = dark,
    )

    @Test
    fun `always_on forces dark regardless of system`() {
        val spec = resolve(AppThemeSettings.DARK_MODE_ALWAYS_ON, systemDark = false)
        assertTrue(spec.resolvedDark)
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(dark, spec.colors())
    }

    @Test
    fun `always_off forces light regardless of system`() {
        val spec = resolve(AppThemeSettings.DARK_MODE_ALWAYS_OFF, systemDark = true)
        assertFalse(spec.resolvedDark)
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(light, spec.colors())
    }

    @Test
    fun `follow system resolves both directions`() {
        val darkSpec = resolve("follow_system", systemDark = true)
        assertTrue(darkSpec.resolvedDark)
        assertEquals(ColorSchemeMode.Dark, darkSpec.colorSchemeMode)

        val lightSpec = resolve("follow_system", systemDark = false)
        assertFalse(lightSpec.resolvedDark)
        assertEquals(ColorSchemeMode.Light, lightSpec.colorSchemeMode)
    }

    @Test
    fun `dynamic color uses monet modes in all three states`() {
        // 跟随系统 → MonetSystem（明暗交给 ThemeController 自己判）；
        // 强制明暗 → MonetDark / MonetLight（对齐参考实现 resolveAppThemeSpec 的语义）。
        assertEquals(
            ColorSchemeMode.MonetSystem,
            resolve("follow_system", systemDark = true, useDynamicColor = true).colorSchemeMode,
        )
        assertEquals(
            ColorSchemeMode.MonetSystem,
            resolve("follow_system", systemDark = false, useDynamicColor = true).colorSchemeMode,
        )
        assertEquals(
            ColorSchemeMode.MonetDark,
            resolve(AppThemeSettings.DARK_MODE_ALWAYS_ON, systemDark = false, useDynamicColor = true)
                .colorSchemeMode,
        )
        assertEquals(
            ColorSchemeMode.MonetLight,
            resolve(AppThemeSettings.DARK_MODE_ALWAYS_OFF, systemDark = true, useDynamicColor = true)
                .colorSchemeMode,
        )
    }

    @Test
    fun `pure black only counts when resolved dark`() {
        assertTrue(resolve(AppThemeSettings.DARK_MODE_ALWAYS_ON, false, pureBlack = true).pureBlack)
        assertFalse(resolve(AppThemeSettings.DARK_MODE_ALWAYS_OFF, true, pureBlack = true).pureBlack)
    }

    @Test
    fun `theme controller mirrors spec fields`() {
        val keyColor = Color(0xFF00FF00)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(
                darkMode = AppThemeSettings.DARK_MODE_ALWAYS_OFF,
                paletteStyle = ThemePaletteStyle.Vibrant,
                colorSpec = ThemeColorSpec.Spec2025,
                keyColor = keyColor,
            ),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )

        val controller = spec.toThemeController()
        assertEquals(ColorSchemeMode.Light, controller.colorSchemeMode)
        assertEquals(ThemePaletteStyle.Vibrant, controller.paletteStyle)
        assertEquals(ThemeColorSpec.Spec2025, controller.colorSpec)
        assertEquals(keyColor, controller.keyColor)
        assertEquals(false, controller.isDark)
        assertEquals(light, controller.lightColors)
        assertEquals(dark, controller.darkColors)
    }

    @Test
    fun `default settings resolve light tonal spot 2021 without key color`() {
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(ThemePaletteStyle.TonalSpot, spec.paletteStyle)
        assertEquals(ThemeColorSpec.Spec2021, spec.colorSpec)
        assertEquals(null, spec.keyColor)
        assertFalse(spec.pureBlack)
        assertFalse(spec.resolvedDark)
    }

    @Test
    fun `monet modes still report resolved dark matching forced direction`() {
        val darkSpec = resolve(AppThemeSettings.DARK_MODE_ALWAYS_ON, systemDark = false, useDynamicColor = true)
        assertEquals(ColorSchemeMode.MonetDark, darkSpec.colorSchemeMode)
        assertTrue(darkSpec.resolvedDark)
        assertEquals(dark, darkSpec.colors())

        val lightSpec = resolve(AppThemeSettings.DARK_MODE_ALWAYS_OFF, systemDark = true, useDynamicColor = true)
        assertEquals(ColorSchemeMode.MonetLight, lightSpec.colorSchemeMode)
        assertFalse(lightSpec.resolvedDark)
        assertEquals(light, lightSpec.colors())

        val systemSpec = resolve("follow_system", systemDark = true, useDynamicColor = true)
        assertEquals(ColorSchemeMode.MonetSystem, systemSpec.colorSchemeMode)
        assertTrue(systemSpec.resolvedDark)
    }

    @Test
    fun `theme controller mirrors always_on dark`() {
        val spec = resolve(AppThemeSettings.DARK_MODE_ALWAYS_ON, systemDark = false)
        val controller = spec.toThemeController()
        assertEquals(ColorSchemeMode.Dark, controller.colorSchemeMode)
        assertEquals(true, controller.isDark)
        assertEquals(light, controller.lightColors)
        assertEquals(dark, controller.darkColors)
    }

    @Test
    fun `pure black flag passes through controller when dark`() {
        val spec = resolve(AppThemeSettings.DARK_MODE_ALWAYS_ON, systemDark = false, pureBlack = true)
        val controller = spec.toThemeController()
        assertEquals(true, controller.isDark)
        assertEquals(true, spec.pureBlack)
        assertEquals(dark, spec.colors())
    }
}
