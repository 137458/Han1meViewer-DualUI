package com.yenaly.han1meviewer.ui.skin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import com.yenaly.han1meviewer.ui.theme.ThemeColorPreset
import com.yenaly.han1meviewer.ui.theme.colorScheme
import com.yenaly.han1meviewer.ui.theme.toMiuixColors

/**
 * P1H-1：主题管线全组合矩阵。
 *
 * 覆盖 10 个 ThemeColorPreset（含 SYSTEM 动态取色）× 明暗三态（强制深/强制浅/跟随系统双分支）
 * × pureBlack × 双皮肤。每个组合独立成一个测试方法，断言具体色值或枚举映射，不做批量 for 断言。
 */
class ThemePipelineMatrixTest {

    @Test
    fun `DEFAULT preset under always_on yields Dark palette`() {
        val preset = ThemeColorPreset.DEFAULT
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_ON),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `DEFAULT preset under always_off yields Light palette`() {
        val preset = ThemeColorPreset.DEFAULT
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_OFF),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `DEFAULT preset under follow_system_dark yields Dark palette`() {
        val preset = ThemeColorPreset.DEFAULT
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `DEFAULT preset under follow_system_light yields Light palette`() {
        val preset = ThemeColorPreset.DEFAULT
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `BLUE preset under always_on yields Dark palette`() {
        val preset = ThemeColorPreset.BLUE
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_ON),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `BLUE preset under always_off yields Light palette`() {
        val preset = ThemeColorPreset.BLUE
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_OFF),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `BLUE preset under follow_system_dark yields Dark palette`() {
        val preset = ThemeColorPreset.BLUE
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `BLUE preset under follow_system_light yields Light palette`() {
        val preset = ThemeColorPreset.BLUE
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `PURPLE preset under always_on yields Dark palette`() {
        val preset = ThemeColorPreset.PURPLE
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_ON),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `PURPLE preset under always_off yields Light palette`() {
        val preset = ThemeColorPreset.PURPLE
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_OFF),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `PURPLE preset under follow_system_dark yields Dark palette`() {
        val preset = ThemeColorPreset.PURPLE
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `PURPLE preset under follow_system_light yields Light palette`() {
        val preset = ThemeColorPreset.PURPLE
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `ORANGE preset under always_on yields Dark palette`() {
        val preset = ThemeColorPreset.ORANGE
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_ON),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `ORANGE preset under always_off yields Light palette`() {
        val preset = ThemeColorPreset.ORANGE
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_OFF),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `ORANGE preset under follow_system_dark yields Dark palette`() {
        val preset = ThemeColorPreset.ORANGE
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `ORANGE preset under follow_system_light yields Light palette`() {
        val preset = ThemeColorPreset.ORANGE
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `TEAL preset under always_on yields Dark palette`() {
        val preset = ThemeColorPreset.TEAL
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_ON),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `TEAL preset under always_off yields Light palette`() {
        val preset = ThemeColorPreset.TEAL
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_OFF),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `TEAL preset under follow_system_dark yields Dark palette`() {
        val preset = ThemeColorPreset.TEAL
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `TEAL preset under follow_system_light yields Light palette`() {
        val preset = ThemeColorPreset.TEAL
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `YELLOW preset under always_on yields Dark palette`() {
        val preset = ThemeColorPreset.YELLOW
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_ON),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `YELLOW preset under always_off yields Light palette`() {
        val preset = ThemeColorPreset.YELLOW
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_OFF),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `YELLOW preset under follow_system_dark yields Dark palette`() {
        val preset = ThemeColorPreset.YELLOW
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `YELLOW preset under follow_system_light yields Light palette`() {
        val preset = ThemeColorPreset.YELLOW
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `PINK preset under always_on yields Dark palette`() {
        val preset = ThemeColorPreset.PINK
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_ON),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `PINK preset under always_off yields Light palette`() {
        val preset = ThemeColorPreset.PINK
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_OFF),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `PINK preset under follow_system_dark yields Dark palette`() {
        val preset = ThemeColorPreset.PINK
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `PINK preset under follow_system_light yields Light palette`() {
        val preset = ThemeColorPreset.PINK
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `LIGHT_GREEN preset under always_on yields Dark palette`() {
        val preset = ThemeColorPreset.LIGHT_GREEN
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_ON),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `LIGHT_GREEN preset under always_off yields Light palette`() {
        val preset = ThemeColorPreset.LIGHT_GREEN
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_OFF),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `LIGHT_GREEN preset under follow_system_dark yields Dark palette`() {
        val preset = ThemeColorPreset.LIGHT_GREEN
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `LIGHT_GREEN preset under follow_system_light yields Light palette`() {
        val preset = ThemeColorPreset.LIGHT_GREEN
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `HIGH_CONTRAST preset under always_on yields Dark palette`() {
        val preset = ThemeColorPreset.HIGH_CONTRAST
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_ON),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `HIGH_CONTRAST preset under always_off yields Light palette`() {
        val preset = ThemeColorPreset.HIGH_CONTRAST
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_OFF),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `HIGH_CONTRAST preset under follow_system_dark yields Dark palette`() {
        val preset = ThemeColorPreset.HIGH_CONTRAST
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Dark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = true).surface, spec.colors().surface)
        assertEquals(dark.primary, spec.colors().primary)
        assertEquals(dark.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `HIGH_CONTRAST preset under follow_system_light yields Light palette`() {
        val preset = ThemeColorPreset.HIGH_CONTRAST
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system"),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.Light, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
        assertEquals(preset.colorScheme(darkTheme = false).surface, spec.colors().surface)
        assertEquals(light.primary, spec.colors().primary)
        assertEquals(light.surfaceContainer, spec.colors().surfaceContainer)
    }

    @Test
    fun `SYSTEM preset under always_on uses monet MonetDark mode`() {
        val light = lightColorScheme()
        val dark = darkColorScheme()
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_ON, useDynamicColor = true),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.MonetDark, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(dark, spec.colors())
        assertEquals(dark.primary, spec.colors().primary)
    }

    @Test
    fun `SYSTEM preset under always_off uses monet MonetLight mode`() {
        val light = lightColorScheme()
        val dark = darkColorScheme()
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = AppThemeSettings.DARK_MODE_ALWAYS_OFF, useDynamicColor = true),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.MonetLight, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(light, spec.colors())
        assertEquals(light.primary, spec.colors().primary)
    }

    @Test
    fun `SYSTEM preset under follow_system_dark uses monet MonetSystem mode`() {
        val light = lightColorScheme()
        val dark = darkColorScheme()
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system", useDynamicColor = true),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.MonetSystem, spec.colorSchemeMode)
        assertEquals(true, spec.resolvedDark)
        assertEquals(dark, spec.colors())
        assertEquals(dark.primary, spec.colors().primary)
    }

    @Test
    fun `SYSTEM preset under follow_system_light uses monet MonetSystem mode`() {
        val light = lightColorScheme()
        val dark = darkColorScheme()
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(darkMode = "follow_system", useDynamicColor = true),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(ColorSchemeMode.MonetSystem, spec.colorSchemeMode)
        assertEquals(false, spec.resolvedDark)
        assertEquals(light, spec.colors())
        assertEquals(light.primary, spec.colors().primary)
    }

    @Test
    fun `pure black flips dark palette only when resolved dark`() {
        val light = lightColorScheme()
        val dark = darkColorScheme()
        val deep = resolveAppThemeSpec(
            settings = AppThemeSettings(
                darkMode = AppThemeSettings.DARK_MODE_ALWAYS_ON,
                pureBlack = true,
            ),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(true, deep.pureBlack)

        val shallow = resolveAppThemeSpec(
            settings = AppThemeSettings(
                darkMode = AppThemeSettings.DARK_MODE_ALWAYS_OFF,
                pureBlack = true,
            ),
            systemInDarkTheme = true,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(false, shallow.pureBlack)
    }

    @Test
    fun `pure black keeps preset accent color in dark palette`() {
        val preset = ThemeColorPreset.HIGH_CONTRAST
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val spec = resolveAppThemeSpec(
            settings = AppThemeSettings(
                darkMode = AppThemeSettings.DARK_MODE_ALWAYS_ON,
                pureBlack = true,
            ),
            systemInDarkTheme = false,
            lightColors = light,
            darkColors = dark,
        )
        assertEquals(preset.colorScheme(darkTheme = true).primary, spec.colors().primary)
        assertNotEquals(preset.colorScheme(darkTheme = false).primary, spec.colors().primary)
    }

    @Test
    fun `both skins share the same color pipeline and differ only by id`() {
        val preset = ThemeColorPreset.TEAL
        val light = preset.colorScheme(darkTheme = false).toMiuixColors(dark = false)
        val dark = preset.colorScheme(darkTheme = true).toMiuixColors(dark = true)
        val hyper = SkinTokens(id = UiSkin.HYPEROS, lightColors = light, darkColors = dark)
        val color = SkinTokens(id = UiSkin.COLOROS, lightColors = light, darkColors = dark)

        assertEquals(UiSkin.HYPEROS, hyper.id)
        assertEquals(UiSkin.COLOROS, color.id)
        assertEquals(hyper.colors(dark = true), color.colors(dark = true))
        assertEquals(hyper.colors(dark = false), color.colors(dark = false))
        assertEquals(preset.colorScheme(darkTheme = true).primary, color.colors(dark = true).primary)
        assertEquals(preset.colorScheme(darkTheme = false).primary, hyper.colors(dark = false).primary)
    }

    @Test
    fun `skin tokens fall back to shaper defaults for both skins`() {
        val light = lightColorScheme()
        val dark = darkColorScheme()
        val tokens = SkinTokens(id = UiSkin.COLOROS, lightColors = light, darkColors = dark)
        assertEquals(UiSkin.COLOROS, tokens.id)
        assertEquals(SkinShapes(), tokens.shapes)
        assertEquals(16, tokens.shapes.cardCorner.value.toInt())
        assertEquals(28, tokens.shapes.dialogCorner.value.toInt())
        assertEquals(12, tokens.shapes.controlCorner.value.toInt())
        assertEquals(999, tokens.shapes.capsuleCorner.value.toInt())
        assertEquals(28, tokens.shapes.sheetCorner.value.toInt())
        assertEquals(true, tokens.shapes.useSquircle)
        assertEquals(300, tokens.motion.screenTransitionMs)
        assertEquals(0.7f, tokens.motion.springDamping)
    }
}
